package com.graduation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.dto.SelectionDTO;
import com.graduation.dto.SelectionDTO.VolunteerDTO;
import com.graduation.entity.MentorAssignment;
import com.graduation.vo.StudentSelectionVO;
import com.graduation.entity.OperationLog;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.StudentSelection;
import com.graduation.entity.SysUser;
import com.graduation.mapper.MentorAssignmentMapper;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.ProjectTopicMapper;
import com.graduation.mapper.StudentSelectionMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.service.StudentSelectionService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class StudentSelectionServiceImpl extends ServiceImpl<StudentSelectionMapper, StudentSelection> implements StudentSelectionService {

    private final OperationLogMapper operationLogMapper;
    private final MentorAssignmentMapper assignmentMapper;
    private final SysUserMapper sysUserMapper;
    private final ProjectTopicMapper projectTopicMapper;
    private final TimeNodeService timeNodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitSelection(Long studentId, SelectionDTO dto) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            throw new RuntimeException("学生用户不存在");
        }

        // 自动判定学生当前阶段，不允许学生手动指定
        String currentPhase = getCurrentPhase(studentId);
        dto.setSelectionPhase(currentPhase);

        // 第四阶段不允许学生选题
        if ("PHASE4".equals(currentPhase)) {
            throw new RuntimeException("您已进入第四阶段（手动分配阶段），请联系系管理员进行分配");
        }

        List<VolunteerDTO> volunteers = dto.getVolunteers();
        if (volunteers == null || volunteers.isEmpty()) {
            throw new RuntimeException("至少选择一个志愿课题");
        }

        // 去重并排序
        List<VolunteerDTO> sortedVolunteers = new ArrayList<>(volunteers);
        Collections.sort(sortedVolunteers, (a, b) -> a.getOrder() - b.getOrder());

        List<StudentSelection> selections = new ArrayList<>();
        for (VolunteerDTO vol : sortedVolunteers) {
            ProjectTopic topic = projectTopicMapper.selectById(vol.getTopicId());
            if (topic == null) {
                throw new RuntimeException("课题不存在: id=" + vol.getTopicId());
            }
            if (topic.getStatus() != 1) {
                throw new RuntimeException("课题未审核通过，无法选择: " + topic.getTopicName());
            }

            StudentSelection selection = new StudentSelection();
            selection.setStudentId(studentId);
            selection.setStudentName(student.getRealName());
            selection.setStudentNo(student.getUsername());
            selection.setGrade(student.getGrade());
            selection.setMajorId(topic.getMajorId());
            selection.setMajorName(topic.getMajorName());
            selection.setTopicId(vol.getTopicId());
            selection.setTopicName(topic.getTopicName());
            selection.setTeacherId(topic.getTeacherId());
            selection.setTeacherName(topic.getTeacherName());
            selection.setVolunteerOrder(vol.getOrder());
            selection.setSelectionPhase(currentPhase);
            selection.setStatus(0); // 待确认
            selections.add(selection);
        }

        saveBatch(selections);

        log.info("学生提交志愿选择, studentId={}, phase={}, count={}", studentId, currentPhase, selections.size());
        saveOperationLog(studentId, student.getRealName(), "志愿选择", "提交" + selections.size() + "个志愿选择(阶段:" + currentPhase + ")", "STUDENT_SELECTION", studentId);
    }

    @Override
    public List<StudentSelection> getByStudentId(Long studentId) {
        return baseMapper.selectByStudentId(studentId);
    }

    @Override
    public List<StudentSelection> getByTeacherId(Long teacherId) {
        return baseMapper.selectByTeacherId(teacherId);
    }

    @Override
    public List<StudentSelection> getByTopicId(Long topicId) {
        return baseMapper.selectByTopicId(topicId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmStudent(Long studentSelectionId, Long teacherId) {
        StudentSelection selection = getById(studentSelectionId);
        if (selection == null) {
            throw new RuntimeException("选题记录不存在");
        }
        if (!selection.getTeacherId().equals(teacherId)) {
            throw new RuntimeException("无权操作此记录");
        }
        if (selection.getStatus() != 0) {
            throw new RuntimeException("该学生已处理，无需重复确认");
        }

        int currentCount = baseMapper.countByTeacherId(teacherId);
        if (currentCount >= 8) {
            throw new RuntimeException("该教师已达到最大指导学生数量上限(8人)");
        }

        selection.setStatus(1);
        updateById(selection);

        MentorAssignment assignment = new MentorAssignment();
        assignment.setStudentId(selection.getStudentId());
        assignment.setStudentName(selection.getStudentName());
        assignment.setStudentNo(selection.getStudentNo());
        assignment.setGrade(selection.getGrade());
        assignment.setTopicId(selection.getTopicId());
        assignment.setTopicName(selection.getTopicName());
        assignment.setTeacherId(selection.getTeacherId());
        assignment.setTeacherName(selection.getTeacherName());
        assignment.setAssignmentPhase(selection.getSelectionPhase());
        assignment.setAssignMethod("CONFIRM");
        assignment.setStatus(1);
        assignment.setIsPublicized(0);
        assignmentMapper.insert(assignment);

        log.info("教师确认录取学生, studentId={}, teacherId={}, topicId={}", selection.getStudentId(), teacherId, selection.getTopicId());
        saveOperationLog(teacherId, "教师", "确认录取", "确认录取学生: " + selection.getStudentName(), "STUDENT_SELECTION", selection.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectStudent(Long studentSelectionId, Long teacherId) {
        StudentSelection selection = getById(studentSelectionId);
        if (selection == null) {
            throw new RuntimeException("选题记录不存在");
        }
        if (!selection.getTeacherId().equals(teacherId)) {
            throw new RuntimeException("无权操作此记录");
        }
        if (selection.getStatus() != 0) {
            throw new RuntimeException("该学生已处理，无需重复操作");
        }

        selection.setStatus(2);
        updateById(selection);

        log.info("教师拒绝学生, studentId={}, teacherId={}", selection.getStudentId(), teacherId);
        saveOperationLog(teacherId, "教师", "拒绝录取", "拒绝学生: " + selection.getStudentName(), "STUDENT_SELECTION", selection.getId());
    }

    @Override
    public List<StudentSelectionVO> getCandidatesByTeacherId(Long teacherId) {
        return baseMapper.selectByTeacherIdVO(teacherId);
    }

    /**
     * 获取学生当前应处的阶段
     * 规则：
     *   PHASE1: 符合当前阶段时间窗口且(双创学生 OR 已分配过导师)
     *   PHASE2: 符合当前阶段时间窗口且未在第一阶段参与过
     *   PHASE3: 符合当前阶段时间窗口且前两阶段未成功分配
     *   PHASE4: 仍未解决，进入手动分配阶段
     */
    @Override
    public String getCurrentPhase(Long studentId) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            return "PHASE4";
        }

        String grade = student.getGrade();
        boolean isDoubleInnovation = student.getIsDoubleInnovation() != null && student.getIsDoubleInnovation() == 1;
        boolean hasAdvisor = student.getAdvisorId() != null;

        // 检查是否已提交过志愿
        LambdaQueryWrapper<StudentSelection> selCheck = new LambdaQueryWrapper<>();
        selCheck.eq(StudentSelection::getStudentId, studentId);
        long selectionCount = count(selCheck);

        System.out.println("========== getCurrentPhase DEBUG ==========");
        System.out.println("studentId=" + studentId + ", grade=" + grade);
        System.out.println("isDoubleInnovation=" + isDoubleInnovation + ", hasAdvisor=" + hasAdvisor + ", selectionCount=" + selectionCount);

        // PHASE1: 双创学生 OR 有本科导师的学生
        boolean p1Open = isPhaseWindowOpen("PHASE1_START", "PHASE1_END", grade);
        System.out.println("PHASE1 window open: " + p1Open);
        if (isDoubleInnovation || hasAdvisor) {
            if (p1Open) {
                System.out.println("Returning PHASE1 (double innovation or has advisor)");
                return "PHASE1";
            }
        }

        // PHASE2: 普通学生第一轮选题（未提交过志愿）
        boolean p2Open = isPhaseWindowOpen("PHASE2_START", "PHASE2_END", grade);
        if (selectionCount == 0) {
            if (p2Open) {
                System.out.println("Returning PHASE2 (no selection yet)");
                return "PHASE2";
            }
        }

        // PHASE3: 提交过志愿但未被录取的学生补选
        boolean p3Open = isPhaseWindowOpen("PHASE3_START", "PHASE3_END", grade);
        if (selectionCount > 0) {
            // 检查是否所有志愿都没有被录取（status != 1）
            LambdaQueryWrapper<StudentSelection> checkW = new LambdaQueryWrapper<>();
            checkW.eq(StudentSelection::getStudentId, studentId).eq(StudentSelection::getStatus, 1);
            long confirmedCount = count(checkW);
            System.out.println("PHASE3 selectionCount=" + selectionCount + ", confirmedCount=" + confirmedCount + ", window open: " + p3Open);
            if (confirmedCount == 0 && p3Open) {
                System.out.println("Returning PHASE3 (submitted but not confirmed)");
                return "PHASE3";
            }
        }

        // PHASE4: 手动分配阶段
        boolean p4Open = isPhaseWindowOpen("PHASE4_START", "PHASE4_END", grade);
        System.out.println("PHASE4 window open: " + p4Open);
        if (p4Open) {
            System.out.println("Returning PHASE4");
            return "PHASE4";
        }

        // 默认：如果没有开放的时间窗口，返回最早可用的阶段
        System.out.println("All windows closed, falling through...");
        if (p1Open) return "PHASE1";
        if (p2Open) return "PHASE2";
        if (p3Open) return "PHASE3";
        System.out.println("Default returning PHASE4");
        return "PHASE4";
    }

    /**
     * 检查某个阶段的时间窗口是否开放
     */
    private boolean isPhaseWindowOpen(String startCode, String endCode, String grade) {
        // 使用isNodeOpen检查：status=1 AND 时间在时间范围内
        return timeNodeService.isNodeOpen(startCode, grade) || timeNodeService.isNodeOpen(endCode, grade);
    }

    /**
     * 检查学生是否可以选题
     */
    @Override
    public boolean canSelect(Long studentId) {
        String phase = getCurrentPhase(studentId);
        return !"PHASE4".equals(phase);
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
}
