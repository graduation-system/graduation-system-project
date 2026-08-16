package com.graduation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.entity.MentorAssignment;
import com.graduation.entity.OperationLog;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.StudentSelection;
import com.graduation.entity.SysUser;
import com.graduation.entity.TimeNode;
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
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Slf4j
@RequiredArgsConstructor
@Service
public class MentorAssignmentServiceImpl extends ServiceImpl<MentorAssignmentMapper, MentorAssignment> implements MentorAssignmentService {

    private static final int MAX_STUDENTS_PER_TEACHER = 8;

    public MentorAssignmentMapper getMapper() {
        return baseMapper;
    }

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;
    private final ProjectTopicMapper projectTopicMapper;
    private final StudentSelectionMapper studentSelectionMapper;
    private final TimeNodeService timeNodeService;
    private final CacheHelper cacheHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void autoAssign() {
        LambdaQueryWrapper<StudentSelection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentSelection::getStatus, 0);
        List<StudentSelection> pendingSelections = studentSelectionMapper.selectList(wrapper);

        if (pendingSelections.isEmpty()) {
            log.info("没有待分配的志愿选择");
            return;
        }

        pendingSelections.sort(Comparator.comparingInt(StudentSelection::getVolunteerOrder)
                .thenComparingLong(s -> s.getStudentId()));

        int assignedCount = 0;
        for (StudentSelection selection : pendingSelections) {
            SysUser student = sysUserMapper.selectById(selection.getStudentId());
            String grade = student != null ? student.getGrade() : null;
            String nodeCode = buildNodeCode("SELECTION_P4", grade);
            if (!timeNodeService.isNodeOpen(nodeCode, grade)) {
                log.warn("学生 {} ({}) 的年级 {} 对应的第四阶段节点未开放，跳过",
                        selection.getStudentName(), selection.getStudentId(), grade);
                continue;
            }
            int currentCount = baseMapper.countByTeacherId(selection.getTeacherId());
            if (currentCount >= MAX_STUDENTS_PER_TEACHER) {
                log.warn("教师已满，跳过: teacherId={}, currentCount={}", selection.getTeacherId(), currentCount);
                continue;
            }

            selection.setStatus(1);
            studentSelectionMapper.updateById(selection);

            MentorAssignment assignment = getOne(new LambdaQueryWrapper<MentorAssignment>()
                    .eq(MentorAssignment::getStudentId, selection.getStudentId()));

            if (assignment == null) {
                assignment = new MentorAssignment();
            }
            assignment.setStudentId(selection.getStudentId());
            assignment.setStudentName(selection.getStudentName());
            assignment.setStudentNo(selection.getStudentNo());
            assignment.setGrade(grade);
            assignment.setTopicId(selection.getTopicId());
            assignment.setTopicName(selection.getTopicName());
            assignment.setTeacherId(selection.getTeacherId());
            assignment.setTeacherName(selection.getTeacherName());
            assignment.setAssignmentPhase("PHASE4");
            assignment.setAssignMethod("MANUAL");
            assignment.setStatus(1);
            assignment.setIsPublicized(0);
            saveOrUpdate(assignment);
            assignedCount++;

            // 只清该学生的缓存（事务提交后执行）
            Long sid = selection.getStudentId();
            cacheHelper.evictAfterCommit("mySelections", String.valueOf(sid));
            cacheHelper.evictAfterCommit("myPhase", "current_" + sid);
            cacheHelper.evictAfterCommit("myPhase", "can_" + sid);
            cacheHelper.bumpStudentDashboardVersionAfterCommit(sid);
            // 清除对应教师的候选人缓存
            if (selection.getTeacherId() != null) {
                cacheHelper.evictAfterCommit("candidates", String.valueOf(selection.getTeacherId()));
            }
        }

        // 自动分配后清除可用课题列表缓存（已选人数发生变化）
        cacheHelper.clearAfterCommit("availableTopics");
        // 分配结果列表是按查询条件共享的，任意一条分配记录变化都会影响所有相关键。
        cacheHelper.clearAfterCommit("assignmentStudentPage");

        log.info("自动分配完成, 共分配{}条记录", assignedCount);
        saveOperationLog(0L, "系统", "自动分配", "自动分配完成，共分配" + assignedCount + "名学生", "MENTOR_ASSIGNMENT", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void manualAssign(Long studentId, Long oldTopicId, Long topicId, Long teacherId, String phase) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            throw new RuntimeException("学生用户不存在");
        }

        // 与教师确认录取使用同一把学生志愿行锁，避免手动分配和录取确认并发产生两个导师。
        List<StudentSelection> lockedSelections =
                studentSelectionMapper.selectByStudentIdForUpdate(studentId);
        List<MentorAssignment> existingAssignments =
                baseMapper.selectByStudentIdForUpdate(studentId);

        String grade = student.getGrade();
        String nodeCode = buildNodeCode("SELECTION_P4", grade);
        if (!timeNodeService.isNodeOpen(nodeCode, grade)) {
            throw new RuntimeException("手动分配阶段尚未开放，无法执行分配");
        }

        ProjectTopic topic = projectTopicMapper.selectById(topicId);
        if (topic == null) {
            throw new RuntimeException("课题不存在");
        }
        if (topic.getStatus() != 1) {
            throw new RuntimeException("课题未审核通过，无法分配");
        }
        if (!Objects.equals(topic.getTeacherId(), teacherId)) {
            throw new RuntimeException("指定教师不是该课题的负责人");
        }

        // 优先更新前端传来的旧课题记录，否则更新当前最新分配记录，始终只保留一条当前分配。
        MentorAssignment assignment = existingAssignments.stream()
                .filter(item -> oldTopicId != null && Objects.equals(item.getTopicId(), oldTopicId))
                .findFirst()
                .orElseGet(() -> existingAssignments.stream().findFirst().orElse(null));

        int currentCount = baseMapper.countByTeacherId(teacherId);
        if (assignment != null
                && assignment.getStatus() != null
                && assignment.getStatus() >= 1
                && assignment.getStatus() <= 3
                && Objects.equals(assignment.getTeacherId(), teacherId)) {
            // 同一学生在同一教师下修改课题时，不应重复占用该教师名额。
            currentCount--;
        }
        if (currentCount >= MAX_STUDENTS_PER_TEACHER) {
            throw new RuntimeException("该教师已达到最大指导学生数量上限(" + MAX_STUDENTS_PER_TEACHER + "人)");
        }

        // 如果手动分配对应了学生的某个志愿，确保该志愿成为唯一已录取记录。
        StudentSelection matchedSelection = lockedSelections.stream()
                .filter(item -> Objects.equals(item.getTopicId(), topicId)
                        && Objects.equals(item.getTeacherId(), teacherId))
                .findFirst()
                .orElse(null);
        boolean hasAcceptedSelection = lockedSelections.stream()
                .anyMatch(item -> Objects.equals(item.getStatus(), 1));
        if (hasAcceptedSelection && matchedSelection == null) {
            throw new RuntimeException("该学生已有其他已录取志愿，手动分配时请先选择当前录取课题");
        }

        if (matchedSelection != null) {
            for (StudentSelection item : lockedSelections) {
                if (Objects.equals(item.getId(), matchedSelection.getId())) {
                    if (!Objects.equals(item.getStatus(), 1)) {
                        item.setStatus(1);
                        studentSelectionMapper.updateById(item);
                    }
                } else if (Objects.equals(item.getStatus(), 0) || Objects.equals(item.getStatus(), 1)) {
                    item.setStatus(2);
                    studentSelectionMapper.updateById(item);
                }
            }
        } else {
            // 第四阶段可以分配未提交该课题的学生，但其他待确认志愿不能继续保留。
            studentSelectionMapper.rejectOtherPendingByStudentId(studentId, -1L);
        }

        if (assignment == null) {
            assignment = new MentorAssignment();
            assignment.setStudentId(studentId);
            assignment.setStudentName(student.getRealName());
            assignment.setStudentNo(student.getUsername());
            assignment.setGrade(grade);
        }
        assignment.setTopicId(topicId);
        assignment.setTopicName(topic.getTopicName());
        assignment.setTeacherId(teacherId);
        assignment.setTeacherName(topic.getTeacherName());
        assignment.setAssignmentPhase(phase != null ? phase : "PHASE4");
        assignment.setAssignMethod("MANUAL");
        assignment.setStatus(1);
        assignment.setIsPublicized(0);

        if (assignment.getId() == null) {
            save(assignment);
        } else {
            updateById(assignment);
        }

        // mentor_assignment 没有历史失效状态，删除同一学生的旧分配记录，只保留当前这一条。
        for (MentorAssignment oldAssignment : existingAssignments) {
            if (!Objects.equals(oldAssignment.getId(), assignment.getId())) {
                baseMapper.deleteById(oldAssignment.getId());
            }
        }

        Set<Long> affectedTeacherIds = collectTeacherIds(lockedSelections);
        for (MentorAssignment oldAssignment : existingAssignments) {
            if (oldAssignment.getTeacherId() != null) {
                affectedTeacherIds.add(oldAssignment.getTeacherId());
            }
        }
        if (teacherId != null) {
            affectedTeacherIds.add(teacherId);
        }
        cacheHelper.evictStudentSelectionCachesAfterCommit(studentId, affectedTeacherIds, true);

        log.info("手动分配导师, studentId={}, teacherId={}, topicId={}, singleAssignment=true",
                studentId, teacherId, topicId);
        saveOperationLog(studentId, student.getRealName(), "手动分配",
                "手动分配导师: 学生->教师: " + topic.getTeacherName(),
                "MENTOR_ASSIGNMENT", assignment.getId());
    }

    private Set<Long> collectTeacherIds(List<StudentSelection> selections) {
        Set<Long> teacherIds = new HashSet<>();
        for (StudentSelection selection : selections) {
            if (selection.getTeacherId() != null) {
                teacherIds.add(selection.getTeacherId());
            }
        }
        return teacherIds;
    }

    private String buildNodeCode(String baseCode, String grade) {
        if (grade == null || grade.trim().isEmpty()) {
            return baseCode;
        }
        String codedWithGrade = baseCode + "_" + grade;
        TimeNode node = timeNodeService.getByCodeAndGrade(codedWithGrade, grade);
        if (node != null) {
            return codedWithGrade;
        }
        return baseCode;
    }

    @Override
    public List<MentorAssignment> getByTeacherId(Long teacherId) {
        return baseMapper.selectByTeacherId(teacherId);
    }

    @Override
    public List<MentorAssignment> getByStudentId(Long studentId) {
        return baseMapper.selectByStudentId(studentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean publicizeBatch(List<MentorAssignment> list) {
        updateBatchById(list);
        // 公示后清除所有涉及学生和教师的缓存（事务提交后执行）
        for (MentorAssignment a : list) {
            if (a.getStudentId() != null) {
                Long sid = a.getStudentId();
                cacheHelper.evictAfterCommit("mySelections", String.valueOf(sid));
                cacheHelper.evictAfterCommit("myPhase", "current_" + sid);
                cacheHelper.evictAfterCommit("myPhase", "can_" + sid);
                cacheHelper.bumpStudentDashboardVersionAfterCommit(sid);
            }
            if (a.getTeacherId() != null) {
                cacheHelper.evictAfterCommit("candidates", String.valueOf(a.getTeacherId()));
            }
        }
        cacheHelper.clearAfterCommit("assignmentStudentPage");
        return true;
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
