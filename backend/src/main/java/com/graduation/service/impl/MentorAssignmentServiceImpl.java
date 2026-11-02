package com.graduation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.entity.MentorAssignment;
import com.graduation.entity.OperationLog;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.ProjectTopicMajorReview;
import com.graduation.entity.Organization;
import com.graduation.entity.StudentSelection;
import com.graduation.entity.SysUser;
import com.graduation.entity.TimeNode;
import com.graduation.mapper.MentorAssignmentMapper;
import com.graduation.mapper.OrganizationMapper;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.ProjectTopicMapper;
import com.graduation.mapper.ProjectTopicMajorReviewMapper;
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
import java.util.TreeSet;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class MentorAssignmentServiceImpl extends ServiceImpl<MentorAssignmentMapper, MentorAssignment> implements MentorAssignmentService {

    private static final int MAX_STUDENTS_PER_TEACHER = 8;
    private static final int SELECTION_PENDING = 0;
    private static final int SELECTION_ACCEPTED = 1;
    private static final int SELECTION_REJECTED = 2;
    private static final int SELECTION_ADJUSTED = 3;

    public MentorAssignmentMapper getMapper() {
        return baseMapper;
    }

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;
    private final OrganizationMapper organizationMapper;
    private final ProjectTopicMapper projectTopicMapper;
    private final ProjectTopicMajorReviewMapper topicMajorReviewMapper;
    private final StudentSelectionMapper studentSelectionMapper;
    private final TimeNodeService timeNodeService;
    private final CacheHelper cacheHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void manualAssign(Long studentId, Long oldTopicId, Long topicId, Long teacherId, String phase,
                             String adjustReason, Long operatorId, String operatorName) {
        if (!"PHASE4".equals(phase)) {
            throw new RuntimeException("Manual assignment is only allowed in phase 4");
        }
        if (adjustReason == null || adjustReason.isBlank()) {
            throw new RuntimeException("请填写调整原因");
        }
        // 统一锁顺序：学生主表 -> 该学生志愿 -> 导师分配 -> 教师主表 -> 课题。
        // 学生主表锁同时覆盖“该学生还没有志愿/分配记录”的情况。
        SysUser student = sysUserMapper.selectByIdForUpdate(studentId);
        if (student == null) {
            throw new RuntimeException("学生用户不存在");
        }

        if (!hasRole(student, "STUDENT") || !Integer.valueOf(1).equals(student.getStatus())) {
            throw new RuntimeException("Student account is disabled or does not have the student role");
        }
        if (student.getGrade() == null || student.getGrade().isBlank()) {
            throw new RuntimeException("Student grade is incomplete");
        }

        SysUser operator = sysUserMapper.selectById(operatorId);
        if (operator == null || !Integer.valueOf(1).equals(operator.getStatus())
                || (!hasRole(operator, "DEPT_ADMIN") && !hasRole(operator, "COLLEGE_ADMIN"))) {
            throw new RuntimeException("Invalid assignment operator");
        }
        if (!hasRole(operator, "COLLEGE_ADMIN")) {
            Organization studentMajor = organizationMapper.selectById(student.getOrgId());
            if (studentMajor == null || !Objects.equals(studentMajor.getParentId(), operator.getOrgId())) {
                throw new RuntimeException("Operator cannot assign students outside their department");
            }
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

        // 与教师确认使用同一把教师行锁，保证导师指导人数上限的“统计 + 写入”是原子的。
        SysUser lockedTeacher = sysUserMapper.selectByIdForUpdate(teacherId);
        if (lockedTeacher == null) {
            throw new RuntimeException("教师用户不存在");
        }
        if (!hasRole(lockedTeacher, "TEACHER") || !Integer.valueOf(1).equals(lockedTeacher.getStatus())) {
            throw new RuntimeException("教师用户未启用或不具备教师角色");
        }
        if (!hasRole(operator, "COLLEGE_ADMIN")) {
            Organization teacherOrg = organizationMapper.selectById(lockedTeacher.getOrgId());
            if (operator.getOrgId() == null || teacherOrg == null
                    || !(Objects.equals(operator.getOrgId(), lockedTeacher.getOrgId())
                    || Objects.equals(operator.getOrgId(), teacherOrg.getParentId()))) {
                throw new RuntimeException("系管理员只能分配本系教师");
            }
        }

        // 锁定课题行，保证管理员手动分配也遵守“一课题一学生”。
        Set<Long> affectedTopicIdSet = new TreeSet<>();
        affectedTopicIdSet.add(topicId);
        if (oldTopicId != null) {
            affectedTopicIdSet.add(oldTopicId);
        }
        for (MentorAssignment oldAssignment : existingAssignments) {
            if (oldAssignment.getTopicId() != null) {
                affectedTopicIdSet.add(oldAssignment.getTopicId());
            }
        }
        for (StudentSelection selection : lockedSelections) {
            if (Objects.equals(selection.getStatus(), SELECTION_ACCEPTED)
                    && selection.getTopicId() != null) {
                affectedTopicIdSet.add(selection.getTopicId());
            }
        }
        List<Long> affectedTopicIds = new java.util.ArrayList<>(affectedTopicIdSet);
        List<ProjectTopic> lockedTopics = projectTopicMapper.selectByIdsForUpdate(affectedTopicIds);
        ProjectTopic topic = lockedTopics.stream()
                .filter(item -> Objects.equals(item.getId(), topicId))
                .findFirst()
                .orElse(null);
        if (topic == null) {
            throw new RuntimeException("课题不存在");
        }
        // 课题允许处于“通过”或“部分通过”；但学生所属专业的审核明细必须已通过。
        boolean topicApproved = Objects.equals(topic.getStatus(), 1) || Objects.equals(topic.getStatus(), 4);
        boolean majorApproved = topicMajorReviewMapper.selectCount(new LambdaQueryWrapper<ProjectTopicMajorReview>()
                .eq(ProjectTopicMajorReview::getTopicId, topicId)
                .eq(ProjectTopicMajorReview::getMajorId, student.getOrgId())
                .eq(ProjectTopicMajorReview::getStatus, 1)) > 0;
        if (!topicApproved || !majorApproved) {
            throw new RuntimeException("该学生所属专业的课题尚未审核通过，无法分配");
        }
        if (topic.getTargetGrade() != null && !topic.getTargetGrade().isBlank()
                && !Objects.equals(topic.getTargetGrade().trim(), student.getGrade().trim())) {
            throw new RuntimeException("课题面向年级与学生年级不一致，无法分配");
        }
        if (!Objects.equals(topic.getTeacherId(), teacherId)) {
            throw new RuntimeException("指定教师不是该课题的负责人");
        }

        // 优先更新当前有效分配；指定旧课题时允许复用对应历史记录，否则创建新的当前分配。
        MentorAssignment assignment = existingAssignments.stream()
                .filter(item -> item.getStatus() != null && item.getStatus() >= 1 && item.getStatus() <= 3)
                .findFirst()
                .orElseGet(() -> existingAssignments.stream()
                        .filter(item -> oldTopicId != null && Objects.equals(item.getTopicId(), oldTopicId))
                        .findFirst()
                        .orElse(null));

        List<MentorAssignment> topicAssignments = baseMapper.selectByTopicIdForUpdate(topicId);
        boolean topicAssignedToOtherStudent = topicAssignments.stream()
                .anyMatch(item -> item.getStatus() != null && item.getStatus() >= 1 && item.getStatus() <= 3
                        && !Objects.equals(item.getStudentId(), studentId));
        if (topicAssignedToOtherStudent) {
            throw new RuntimeException("该课题已分配给其他学生，无法再次分配");
        }
        if (studentSelectionMapper.countByTopicId(topicId) > 0) {
            boolean selectedByOtherStudent = lockedSelections.stream().noneMatch(item -> Objects.equals(item.getTopicId(), topicId)
                    && Objects.equals(item.getStatus(), SELECTION_ACCEPTED));
            if (selectedByOtherStudent) {
                throw new RuntimeException("该课题已录取其他学生，无法再次分配");
            }
        }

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

        List<StudentSelection> affectedTopicSelections =
                studentSelectionMapper.selectPendingByTopicId(topicId, null);
        Set<Long> affectedStudentIds = affectedTopicSelections.stream()
                .map(StudentSelection::getStudentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> affectedTeacherIds = collectTeacherIds(lockedSelections);
        affectedTeacherIds.addAll(collectTeacherIds(affectedTopicSelections));

        // 优先复用学生历史中的同一课题志愿；不存在时才新增管理员手动录取记录。
        StudentSelection matchedSelection = lockedSelections.stream()
                .filter(item -> Objects.equals(item.getTopicId(), topicId)
                        && Objects.equals(item.getTeacherId(), teacherId))
                .max(Comparator.comparing(StudentSelection::getId))
                .orElse(null);

        // 先释放原学生的已录取志愿，避免新志愿写入时触发唯一约束。
        for (StudentSelection item : lockedSelections) {
            if (Objects.equals(item.getId(), matchedSelection == null ? null : matchedSelection.getId())) {
                continue;
            }
            if (Objects.equals(item.getStatus(), SELECTION_ACCEPTED)) {
                item.setStatus(SELECTION_ADJUSTED);
                studentSelectionMapper.updateById(item);
            }
        }
        if (matchedSelection == null) {
            matchedSelection = new StudentSelection();
            matchedSelection.setStudentId(student.getId());
            matchedSelection.setStudentName(student.getRealName());
            matchedSelection.setStudentNo(student.getUsername());
            matchedSelection.setGrade(student.getGrade());
            matchedSelection.setMajorId(student.getOrgId());
            Organization studentMajor = organizationMapper.selectById(student.getOrgId());
            matchedSelection.setMajorName(studentMajor != null ? studentMajor.getName() : "");
            matchedSelection.setTopicId(topic.getId());
            matchedSelection.setTopicName(topic.getTopicName());
            matchedSelection.setTeacherId(topic.getTeacherId());
            matchedSelection.setTeacherName(topic.getTeacherName());
            matchedSelection.setVolunteerOrder(0);
            matchedSelection.setSelectionPhase("PHASE4");
            matchedSelection.setStatus(SELECTION_ACCEPTED);
            matchedSelection.setCreateTime(LocalDateTime.now());
            matchedSelection.setUpdateTime(LocalDateTime.now());
            studentSelectionMapper.insert(matchedSelection);
        } else if (!Objects.equals(matchedSelection.getStatus(), SELECTION_ACCEPTED)) {
            matchedSelection.setStatus(SELECTION_ACCEPTED);
            studentSelectionMapper.updateById(matchedSelection);
        }

        // 当前课题被分配后，其他学生的同课题待确认志愿失效；原学生的其他志愿也关闭。
        studentSelectionMapper.rejectOtherPendingByStudentId(studentId, matchedSelection.getId());
        studentSelectionMapper.rejectOtherPendingByTopicId(topicId, matchedSelection.getId());

        // 其他待确认志愿统一关闭，确保最终只有一条已录取记录。
        for (StudentSelection item : lockedSelections) {
            if (Objects.equals(item.getId(), matchedSelection.getId())) {
                continue;
            }
            if (Objects.equals(item.getStatus(), SELECTION_PENDING)) {
                item.setStatus(SELECTION_REJECTED);
                studentSelectionMapper.updateById(item);
            }
        }

        String originalAssignment = assignment == null ? "无最终分配" : describeAssignment(assignment);
        if (assignment != null && assignment.getId() != null
                && assignment.getStatus() != null
                && assignment.getStatus() >= 1
                && assignment.getStatus() <= 3) {
            baseMapper.insert(historyCopy(assignment));
        }

        // 先释放原有有效分配，避免新分配写入时触发学生唯一约束。
        for (MentorAssignment oldAssignment : existingAssignments) {
            if ((assignment != null && Objects.equals(oldAssignment.getId(), assignment.getId()))
                    || oldAssignment.getStatus() == null
                    || oldAssignment.getStatus() < 1
                    || oldAssignment.getStatus() > 3) {
                continue;
            }
            oldAssignment.setStatus(4);
            oldAssignment.setUpdateTime(LocalDateTime.now());
            updateById(oldAssignment);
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
        assignment.setAssignmentPhase("PHASE4");
        assignment.setAssignMethod("MANUAL");
        assignment.setStatus(1);
        assignment.setIsPublicized(0);

        if (assignment.getId() == null) {
            save(assignment);
        } else {
            updateById(assignment);
        }
        for (MentorAssignment oldAssignment : existingAssignments) {
            if (oldAssignment.getTeacherId() != null) {
                affectedTeacherIds.add(oldAssignment.getTeacherId());
            }
        }
        if (teacherId != null) {
            affectedTeacherIds.add(teacherId);
        }

        // 所有志愿状态完成后再同步旧课题和新课题的实际录取人数。
        for (ProjectTopic affectedTopic : lockedTopics) {
            int selectedCount = studentSelectionMapper.countSelectedStudentsByTopicId(affectedTopic.getId());
            affectedTopic.setSelectedCount(selectedCount);
            projectTopicMapper.updateById(affectedTopic);
        }
        affectedStudentIds.add(studentId);
        cacheHelper.evictStudentSelectionCachesAfterCommit(affectedStudentIds, affectedTeacherIds, true);

        String newAssignment = topic.getTeacherName() + " / " + topic.getTopicName();
        log.info("管理员调整分配, studentId={}, operatorId={}, teacherId={}, topicId={}, singleAssignment=true",
                studentId, operatorId, teacherId, topicId);
        saveOperationLog(operatorId, operatorName, "管理员调整分配",
                "原分配: " + originalAssignment + "；新分配: " + newAssignment + "；调整原因: " + adjustReason.trim(),
                "MENTOR_ASSIGNMENT", assignment.getId());
    }

    private String describeAssignment(MentorAssignment assignment) {
        return assignment.getTeacherName() + " / " + assignment.getTopicName();
    }

    private MentorAssignment historyCopy(MentorAssignment source) {
        MentorAssignment history = new MentorAssignment();
        org.springframework.beans.BeanUtils.copyProperties(source, history);
        history.setId(null);
        history.setStatus(4);
        history.setUpdateTime(LocalDateTime.now());
        return history;
    }

    private boolean hasRole(SysUser user, String role) {
        if (user == null || user.getRoleCodes() == null) {
            return false;
        }
        return java.util.Arrays.stream(user.getRoleCodes().split(","))
                .map(String::trim)
                .anyMatch(role::equals);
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
