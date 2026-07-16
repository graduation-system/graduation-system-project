package com.graduation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.entity.MentorAssignment;
import com.graduation.entity.OperationLog;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.StudentSelection;
import com.graduation.entity.SysUser;
import com.graduation.mapper.MentorAssignmentMapper;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.ProjectTopicMapper;
import com.graduation.mapper.StudentSelectionMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.service.MentorAssignmentService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class MentorAssignmentServiceImpl extends ServiceImpl<MentorAssignmentMapper, MentorAssignment> implements MentorAssignmentService {

    private static final int MAX_STUDENTS_PER_TEACHER = 8;

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;
    private final ProjectTopicMapper projectTopicMapper;
    private final StudentSelectionMapper studentSelectionMapper;
    private final TimeNodeService timeNodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void autoAssign() {
        if (!timeNodeService.isNodeOpen("PHASE4_START", null)) {
            throw new RuntimeException("手动分配阶段尚未开放，无法执行自动分配");
        }
        if (!timeNodeService.isNodeOpen("PHASE4_END", null)) {
            LocalDateTime endTime = getEndTime("PHASE4_END", null);
            if (endTime != null && LocalDateTime.now().isAfter(endTime)) {
                throw new RuntimeException("手动分配阶段已截止");
            }
        }
        // 获取所有待确认的志愿选择
        LambdaQueryWrapper<StudentSelection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentSelection::getStatus, 0);
        List<StudentSelection> pendingSelections = studentSelectionMapper.selectList(wrapper);

        if (pendingSelections.isEmpty()) {
            log.info("没有待分配的志愿选择");
            return;
        }

        // 按志愿顺序和学生ID分组处理
        pendingSelections.sort(Comparator.comparingInt(StudentSelection::getVolunteerOrder)
                .thenComparingLong(s -> s.getStudentId()));

        int assignedCount = 0;
        for (StudentSelection selection : pendingSelections) {
            // 检查教师已确认的学生数（来自分配表）
            int currentCount = baseMapper.countByTeacherId(selection.getTeacherId());
            if (currentCount >= MAX_STUDENTS_PER_TEACHER) {
                log.warn("教师已满，跳过: teacherId={}, currentCount={}", selection.getTeacherId(), currentCount);
                continue;
            }

            // 检查该学生是否已被分配
            LambdaQueryWrapper<MentorAssignment> assignWrapper = new LambdaQueryWrapper<>();
            assignWrapper.eq(MentorAssignment::getStudentId, selection.getStudentId());
            long studentAssigned = count(assignWrapper);
            if (studentAssigned > 0) {
                log.info("学生已被分配，跳过: studentId={}", selection.getStudentId());
                continue;
            }

            // 更新选题状态为已确认
            selection.setStatus(1);
            studentSelectionMapper.updateById(selection);

            // 创建分配记录
            MentorAssignment assignment = new MentorAssignment();
            assignment.setStudentId(selection.getStudentId());
            assignment.setStudentName(selection.getStudentName());
            assignment.setStudentNo(selection.getStudentNo());
            assignment.setGrade(selection.getGrade());
            assignment.setTopicId(selection.getTopicId());
            assignment.setTopicName(selection.getTopicName());
            assignment.setTeacherId(selection.getTeacherId());
            assignment.setTeacherName(selection.getTeacherName());
            assignment.setAssignmentPhase("auto");
            assignment.setAssignMethod("AUTO");
            assignment.setStatus(1); // 已确认
            assignment.setIsPublicized(0);
            save(assignment);
            assignedCount++;

            log.info("自动分配成功, studentId={}, teacherId={}, topicId={}",
                    selection.getStudentId(), selection.getTeacherId(), selection.getTopicId());
        }

        log.info("自动分配完成, 共分配{}条记录", assignedCount);
        saveOperationLog(0L, "系统", "自动分配", "自动分配完成，共分配" + assignedCount + "名学生", "MENTOR_ASSIGNMENT", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void manualAssign(Long studentId, Long topicId, Long teacherId, String phase) {
        // 手动分配阶段的时间校验
        if (!timeNodeService.isNodeOpen("PHASE4_START", null)) {
            throw new RuntimeException("手动分配阶段尚未开放，无法执行分配");
        }
        if (!timeNodeService.isNodeOpen("PHASE4_END", null)) {
            LocalDateTime endTime = getEndTime("PHASE4_END", null);
            if (endTime != null && LocalDateTime.now().isAfter(endTime)) {
                throw new RuntimeException("手动分配阶段已截止");
            }
        }

        // 检查教师名额
        int currentCount = baseMapper.countByTeacherId(teacherId);
        if (currentCount >= MAX_STUDENTS_PER_TEACHER) {
            throw new RuntimeException("该教师已达到最大指导学生数量上限(" + MAX_STUDENTS_PER_TEACHER + "人)");
        }

        // 验证课题存在且已审核通过
        ProjectTopic topic = projectTopicMapper.selectById(topicId);
        if (topic == null) {
            throw new RuntimeException("课题不存在");
        }
        if (topic.getStatus() != 1) {
            throw new RuntimeException("课题未审核通过，无法分配");
        }
        if (!topic.getTeacherId().equals(teacherId)) {
            throw new RuntimeException("指定教师不是该课题的负责人");
        }

        // 验证学生存在
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            throw new RuntimeException("学生用户不存在");
        }

        // 检查该学生是否已被分配
        LambdaQueryWrapper<MentorAssignment> checkWrapper = new LambdaQueryWrapper<>();
        checkWrapper.eq(MentorAssignment::getStudentId, studentId);
        if (count(checkWrapper) > 0) {
            throw new RuntimeException("该学生已被分配，无法重复分配");
        }

        MentorAssignment assignment = new MentorAssignment();
        assignment.setStudentId(studentId);
        assignment.setStudentName(student.getRealName());
        assignment.setStudentNo(student.getUsername());
        assignment.setGrade(student.getGrade());
        assignment.setTopicId(topicId);
        assignment.setTopicName(topic.getTopicName());
        assignment.setTeacherId(teacherId);
        assignment.setTeacherName(topic.getTeacherName());
        assignment.setAssignmentPhase(phase != null ? phase : "PHASE4");
        assignment.setAssignMethod("MANUAL");
        assignment.setStatus(1);
        assignment.setIsPublicized(0);
        save(assignment);

        log.info("手动分配导师, studentId={}, teacherId={}, topicId={}", studentId, teacherId, topicId);
        saveOperationLog(studentId, student.getRealName(), "手动分配", "手动分配导师: 学生->教师: " + topic.getTeacherName(), "MENTOR_ASSIGNMENT", assignment.getId());
    }

    @Override
    public List<MentorAssignment> getByTeacherId(Long teacherId) {
        return baseMapper.selectByTeacherId(teacherId);
    }

    @Override
    public List<MentorAssignment> getByStudentId(Long studentId) {
        return baseMapper.selectByStudentId(studentId);
    }

    private void saveOperationLog(Long userId, String userName, String type, String desc, String targetType, Long targetId) {
        OperationLog logEntry = new OperationLog();
        logEntry.setUserId(userId);
        logEntry.setUserName(userName);
        logEntry.setOperationType(type);
        logEntry.setOperationDesc(desc);
        logEntry.setTargetType(targetType);
        logEntry.setTargetId(targetId);
        logEntry.setCreateTime(LocalDateTime.now());
        operationLogMapper.insert(logEntry);
    }

    private LocalDateTime getEndTime(String nodeCode, String grade) {
        var node = timeNodeService.getByCodeAndGrade(nodeCode, grade);
        return node != null ? node.getEndTime() : null;
    }
}
