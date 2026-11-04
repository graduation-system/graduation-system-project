package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.dto.SelectionDTO;
import com.graduation.dto.SelectionDTO.VolunteerDTO;
import com.graduation.entity.*;
import com.graduation.vo.StudentSelectionVO;
import com.graduation.mapper.MentorAssignmentMapper;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.ProjectTopicMapper;
import com.graduation.mapper.ProjectTopicMajorReviewMapper;
import com.graduation.mapper.OrganizationMapper;
import com.graduation.mapper.StudentSelectionMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.result.PageResult;
import com.graduation.service.StudentSelectionService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class StudentSelectionServiceImpl extends ServiceImpl<StudentSelectionMapper, StudentSelection> implements StudentSelectionService {

    private final OperationLogMapper operationLogMapper;
    private final MentorAssignmentMapper assignmentMapper;
    private final SysUserMapper sysUserMapper;
    private final ProjectTopicMapper projectTopicMapper;
    private final ProjectTopicMajorReviewMapper topicMajorReviewMapper;
    private final OrganizationMapper organizationMapper;
    private final TimeNodeService timeNodeService;
    private final CacheHelper cacheHelper;
    private final StudentSelectionMapper studentSelectionMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitSelection(Long studentId, SelectionDTO dto) {
        // 锁定学生主表行作为学生维度互斥锁。首次提交时 student_selection 尚无记录，
        // 仅锁志愿表无法阻止两个并发请求同时判定“未提交”。
        SysUser student = sysUserMapper.selectByIdForUpdate(studentId);
        if (student == null) {
            throw new RuntimeException("学生用户不存在");
        }

        if (!hasRole(student, "STUDENT") || !Integer.valueOf(1).equals(student.getStatus())) {
            throw new RuntimeException("Student account is disabled or does not have the student role");
        }

        String currentPhase = getCurrentPhase(student);
        dto.setSelectionPhase(currentPhase);

        if ("PHASE4".equals(currentPhase)) {
            throw new RuntimeException("您已进入第四阶段（手动分配阶段），请联系系管理员进行分配");
        }
        if ("NO_PHASE".equals(currentPhase)) {
            throw new RuntimeException("当前不在选课阶段，无法提交志愿");
        }

        String phaseNum = currentPhase.replace("PHASE", "");
        String phaseCode = buildNodeCode("SELECTION_P" + phaseNum, student.getGrade());
        if (!isNodeOpen(phaseCode, student.getGrade())) {
            throw new RuntimeException("当前阶段已关闭，无法提交志愿");
        }

        List<VolunteerDTO> volunteers = dto.getVolunteers();
        if (volunteers == null || volunteers.isEmpty()) {
            throw new RuntimeException("至少选择一个志愿课题");
        }
        if (volunteers.size() > 4) {
            throw new RuntimeException("最多只能选择4个志愿课题");
        }
        long distinctTopicCount = volunteers.stream()
                .filter(v -> v != null && v.getTopicId() != null)
                .map(VolunteerDTO::getTopicId)
                .distinct().count();
        if (distinctTopicCount != volunteers.size()) {
            throw new RuntimeException("志愿课题不能重复，且课题不能为空");
        }
        Set<Integer> volunteerOrders = volunteers.stream()
                .map(VolunteerDTO::getOrder)
                .collect(Collectors.toSet());
        if (volunteerOrders.size() != volunteers.size()
                || volunteerOrders.stream().anyMatch(order -> order == null || order < 1 || order > 4)) {
            throw new RuntimeException("志愿顺序必须为1到4且不能重复");
        }

        // 检查学生是否已经在当前阶段提交过志愿
        // 统一锁顺序：学生主表 -> 该学生志愿 -> 导师分配 -> 教师主表 -> 课题。
        List<StudentSelection> existingSelections = studentSelectionMapper.selectByStudentIdForUpdate(studentId);
        List<StudentSelection> currentPhaseSelections = existingSelections.stream()
                .filter(s -> currentPhase.equals(s.getSelectionPhase()))
                .collect(java.util.stream.Collectors.toList());
        
        // 如果已提交且有待确认的志愿，不允许重复提交
        boolean hasPendingInCurrentPhase = currentPhaseSelections.stream()
                .anyMatch(s -> s.getStatus() == 0);
        if (hasPendingInCurrentPhase) {
            throw new RuntimeException("您已在当前阶段提交过志愿，请等待教师审核");
        }
        
        // 如果已提交且已被录取，不允许重复提交
        boolean hasConfirmedInCurrentPhase = currentPhaseSelections.stream()
                .anyMatch(s -> s.getStatus() == 1);
        if (hasConfirmedInCurrentPhase) {
            throw new RuntimeException("您已在当前阶段被录取，无需重复提交");
        }

        // 不能只依赖前端 /my-phase 的按钮状态；提交接口必须在学生锁内重新执行阶段准入。
        validateSubmissionEligibility(student, currentPhase, existingSelections);

        List<VolunteerDTO> sortedVolunteers = new ArrayList<>(volunteers);
        Collections.sort(sortedVolunteers, (a, b) -> a.getOrder() - b.getOrder());

        // 按 topicId 固定顺序批量锁定本次涉及的课题。批量锁仍然保持与教师确认、
        // 管理员分配一致的课题行锁语义，同时避免每个志愿单独发起一次锁查询。
        List<Long> topicIds = volunteers.stream()
                .map(VolunteerDTO::getTopicId)
                .sorted()
                .collect(Collectors.toList());
        List<ProjectTopic> topicRows = projectTopicMapper.selectByIdsForUpdate(topicIds);
        Map<Long, ProjectTopic> lockedTopics = topicRows.stream()
                .collect(Collectors.toMap(ProjectTopic::getId, topic -> topic));
        if (lockedTopics.size() != topicIds.size()) {
            Long missingTopicId = topicIds.stream()
                    .filter(topicId -> !lockedTopics.containsKey(topicId))
                    .findFirst()
                    .orElse(null);
            throw new RuntimeException("课题不存在: id=" + missingTopicId);
        }
        for (Long topicId : topicIds) {
            ProjectTopic topic = lockedTopics.get(topicId);
            if (Integer.valueOf(3).equals(topic.getStatus())) {
                throw new RuntimeException("课题已撤销，无法选择: " + topic.getTopicName());
            }
        }
        Set<Long> selectedTopicIds = new HashSet<>(
                studentSelectionMapper.selectSelectedTopicIds(topicIds));
        if (!selectedTopicIds.isEmpty()) {
            Long selectedTopicId = topicIds.stream()
                    .filter(selectedTopicIds::contains)
                    .findFirst()
                    .orElse(null);
            ProjectTopic selectedTopic = lockedTopics.get(selectedTopicId);
            throw new RuntimeException("课题已被其他学生录取，无法选择: " + selectedTopic.getTopicName());
        }
        List<ProjectTopicMajorReview> reviewRows = topicMajorReviewMapper.selectByTopicIds(topicIds);
        Map<Long, List<ProjectTopicMajorReview>> reviewsByTopic = reviewRows.stream()
                .collect(Collectors.groupingBy(ProjectTopicMajorReview::getTopicId));
        List<Long> reviewedMajorIds = reviewRows.stream()
                .map(ProjectTopicMajorReview::getMajorId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Organization> reviewedMajorsById = reviewedMajorIds.isEmpty()
                ? Collections.emptyMap()
                : organizationMapper.selectBatchIds(reviewedMajorIds).stream()
                        .collect(Collectors.toMap(Organization::getId, Function.identity()));

        Organization studentMajor = organizationMapper.selectById(student.getOrgId());
        List<StudentSelection> selections = new ArrayList<>();
        for (VolunteerDTO vol : sortedVolunteers) {
            ProjectTopic topic = lockedTopics.get(vol.getTopicId());
            if (!isTopicVisibleToStudent(topic, student, studentMajor,
                    reviewsByTopic.getOrDefault(topic.getId(), Collections.emptyList()), reviewedMajorsById)) {
                throw new RuntimeException("您不符合该课题的面向专业或年级要求: " + topic.getTopicName());
            }

            StudentSelection selection = new StudentSelection();
            selection.setStudentId(studentId);
            selection.setStudentName(student.getRealName());
            selection.setStudentNo(student.getUsername());
            selection.setGrade(student.getGrade());
            selection.setMajorId(student.getOrgId());
            selection.setMajorName(studentMajor != null ? studentMajor.getName() : "");
            selection.setTopicId(vol.getTopicId());
            selection.setTopicName(topic.getTopicName());
            selection.setTeacherId(topic.getTeacherId());
            selection.setTeacherName(topic.getTeacherName());
            selection.setVolunteerOrder(vol.getOrder());
            selection.setSelectionPhase(currentPhase);
            selection.setStatus(0);
            selections.add(selection);
        }

        saveBatch(selections);

        // 清除该学生缓存 + 对应教师的 candidates 缓存（事务提交后执行）
        cacheHelper.evictAfterCommit("mySelections", String.valueOf(studentId));
        cacheHelper.evictAfterCommit("myPhase", "current_" + studentId);
        cacheHelper.evictAfterCommit("myPhase", "can_" + studentId);
        cacheHelper.bumpStudentDashboardVersionAfterCommit(studentId);
        Set<Long> affectedTeacherIds = selections.stream()
                .map(StudentSelection::getTeacherId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        for (Long teacherId : affectedTeacherIds) {
            cacheHelper.evictAfterCommit("candidates", String.valueOf(teacherId));
        }
        log.info("学生提交志愿选择, studentId={}, phase={}, count={}", studentId, currentPhase, selections.size());
        saveOperationLog(studentId, student.getRealName(), "志愿选择", "提交" + selections.size() + "个志愿选择(阶段:" + currentPhase + ")", "STUDENT_SELECTION", studentId);
    }

    /**
     * 提交接口内的最终阶段准入校验。该方法在学生行锁与学生志愿行锁持有期间执行，
     * 不能只依赖前端的 canSelect() 结果，否则可通过直接请求绕过阶段规则。
     */
    private void validateSubmissionEligibility(SysUser student, String currentPhase,
                                               List<StudentSelection> existingSelections) {
        boolean hasConfirmed = existingSelections.stream()
                .anyMatch(s -> Objects.equals(s.getStatus(), 1));
        if (hasConfirmed) {
            throw new RuntimeException("您已被录取，无需重复提交");
        }

        boolean hasPending = existingSelections.stream()
                .anyMatch(s -> Objects.equals(s.getStatus(), 0));
        if (hasPending) {
            throw new RuntimeException("您仍有待确认志愿，请等待教师审核");
        }

        switch (currentPhase) {
            case "PHASE1":
                boolean isDoubleInnovation = student.getIsDoubleInnovation() != null
                        && student.getIsDoubleInnovation() == 1;
                if (!isDoubleInnovation && student.getAdvisorId() == null) {
                    throw new RuntimeException("第一阶段仅面向双创立项学生或已有本科导师学生");
                }
                return;
            case "PHASE2":
                return;
            case "PHASE3":
                boolean allRejected = existingSelections.isEmpty() || existingSelections.stream()
                        .allMatch(s -> Objects.equals(s.getStatus(), 2));
                if (!allRejected) {
                    throw new RuntimeException("第三阶段仅允许志愿全部被拒绝或从未提交过志愿的学生选题");
                }
                return;
            default:
                throw new RuntimeException("当前阶段不允许提交志愿");
        }
    }

    private boolean isTopicVisibleToStudent(ProjectTopic topic, SysUser student, Organization studentMajor,
                                             List<ProjectTopicMajorReview> topicReviews,
                                             Map<Long, Organization> reviewedMajorsById) {
        if (student.getOrgId() == null || student.getGrade() == null || student.getGrade().isBlank()
                || studentMajor == null) {
            return false;
        }
        // 课题按“院系+专业名”审核；班级级别的同专业组织记录应共享该审核结果。
        boolean topicApproved = Objects.equals(topic.getStatus(), 1)
                || Objects.equals(topic.getStatus(), 4);
        boolean majorMatched = topicReviews.stream()
                .filter(review -> Objects.equals(review.getStatus(), 1))
                .map(review -> reviewedMajorsById.get(review.getMajorId()))
                .anyMatch(reviewedMajor -> isSameAcademicMajor(studentMajor, reviewedMajor));
        // Historical topics may not have target_grade; preserve their legacy unrestricted visibility.
        boolean gradeMatched = topic.getTargetGrade() == null
                || topic.getTargetGrade().isBlank()
                || student.getGrade().trim().equals(topic.getTargetGrade().trim());
        return topicApproved && majorMatched && gradeMatched;
    }

    private boolean isSameAcademicMajor(Organization first, Organization second) {
        return first != null && second != null
                && "MAJOR".equals(first.getOrgType())
                && "MAJOR".equals(second.getOrgType())
                && Objects.equals(first.getParentId(), second.getParentId())
                && first.getName() != null && second.getName() != null
                && first.getName().trim().equals(second.getName().trim());
    }

    @Override
    @Cacheable(value = "mySelections", key = "#studentId")
    public List<StudentSelection> getByStudentId(Long studentId) {
        return baseMapper.selectByStudentId(studentId);
    }

    @Override
    public PageResult<StudentSelection> getByStudentIdPage(Long studentId, String topicName, String teacherName,
            String majorName, String selectionPhase, Integer volunteerOrder, Integer status,
            Integer page, Integer size, String sortBy, String sortOrder) {
        page = page == null ? 1 : Math.max(page, 1);
        size = size == null ? 10 : Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<StudentSelection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentSelection::getStudentId, studentId)
                .ne(StudentSelection::getStatus, 4);
        
        if (topicName != null && !topicName.trim().isEmpty()) {
            wrapper.like(StudentSelection::getTopicName, topicName);
        }
        if (teacherName != null && !teacherName.trim().isEmpty()) {
            wrapper.like(StudentSelection::getTeacherName, teacherName);
        }
        if (majorName != null && !majorName.trim().isEmpty()) {
            wrapper.like(StudentSelection::getMajorName, majorName);
        }
        if (selectionPhase != null && !selectionPhase.isEmpty()) {
            wrapper.eq(StudentSelection::getSelectionPhase, selectionPhase);
        }
        if (volunteerOrder != null) {
            wrapper.eq(StudentSelection::getVolunteerOrder, volunteerOrder);
        }
        if (status != null) {
            wrapper.eq(StudentSelection::getStatus, status);
        }
        
        // 排序
        if ("createTime".equals(sortBy)) {
            if ("asc".equalsIgnoreCase(sortOrder)) {
                wrapper.orderByAsc(StudentSelection::getCreateTime);
            } else {
                wrapper.orderByDesc(StudentSelection::getCreateTime);
            }
        } else {
            wrapper.orderByDesc(StudentSelection::getCreateTime);
        }
        
        Page<StudentSelection> pageObj = new Page<>(page, size);
        Page<StudentSelection> result = page(pageObj, wrapper);
        
        return new PageResult<>(result.getTotal(), result.getRecords(), page, size);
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
        // 先取得学生ID，再锁定该学生的全部志愿记录，避免两个教师并发确认同一学生。
        StudentSelection requested = getById(studentSelectionId);
        if (requested == null) {
            throw new RuntimeException("选题记录不存在");
        }

        Long studentId = requested.getStudentId();
        // 所有提交、确认、拒绝和手动分配先锁该学生，避免同一学生的状态交叉覆盖。
        SysUser lockedStudent = sysUserMapper.selectByIdForUpdate(studentId);
        if (lockedStudent == null) {
            throw new RuntimeException("学生用户不存在");
        }
        if (!hasRole(lockedStudent, "STUDENT") || !Integer.valueOf(1).equals(lockedStudent.getStatus())) {
            throw new RuntimeException("Student account is disabled or does not have the student role");
        }
        List<StudentSelection> lockedSelections =
                studentSelectionMapper.selectByStudentIdForUpdate(studentId);
        StudentSelection selection = lockedSelections.stream()
                .filter(item -> Objects.equals(item.getId(), studentSelectionId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("选题记录不存在"));

        if (!Objects.equals(selection.getTeacherId(), teacherId)) {
            throw new RuntimeException("无权操作此记录");
        }
        if (!Objects.equals(selection.getStatus(), 0)) {
            throw new RuntimeException("该学生已处理，无需重复确认");
        }

        // 行锁生效后再检查，保证同一个学生在并发确认时只能有一个成功。
        boolean hasAcceptedSelection = lockedSelections.stream()
                .anyMatch(item -> Objects.equals(item.getStatus(), 1));
        if (hasAcceptedSelection) {
            throw new RuntimeException("该学生已被录取，无法重复确认");
        }

        // 导师分配表也是最终归属数据，防止历史/并发分配再次产生第二条当前分配。
        List<MentorAssignment> assignments = assignmentMapper.selectByStudentIdForUpdate(studentId);
        boolean hasActiveAssignment = assignments.stream()
                .anyMatch(item -> item.getStatus() != null && item.getStatus() >= 1 && item.getStatus() <= 3);
        if (hasActiveAssignment) {
            throw new RuntimeException("该学生已有导师分配，无法重复确认");
        }

        // 所有会占用导师名额的入口都锁定教师行后再统计，保证“最多 8 人”判断是原子的。
        SysUser lockedTeacher = sysUserMapper.selectByIdForUpdate(teacherId);
        if (lockedTeacher == null) {
            throw new RuntimeException("教师用户不存在");
        }
        if (!hasRole(lockedTeacher, "TEACHER") || !Integer.valueOf(1).equals(lockedTeacher.getStatus())) {
            throw new RuntimeException("Teacher account is disabled or does not have the teacher role");
        }
        // 锁定课题行：同一课题的两个教师确认请求会串行执行，保证课题最终只录取一名学生。
        ProjectTopic topic = projectTopicMapper.selectByIdForUpdate(selection.getTopicId());
        if (topic == null || !Objects.equals(topic.getTeacherId(), teacherId)) {
            throw new RuntimeException("课题不存在或不属于当前教师");
        }
        if (!(Objects.equals(topic.getStatus(), 1) || Objects.equals(topic.getStatus(), 4))) {
            throw new RuntimeException("Topic is not available for confirmation");
        }
        if (lockedStudent.getOrgId() == null
                || lockedStudent.getGrade() == null
                || (topic.getTargetGrade() != null
                && !topic.getTargetGrade().isBlank()
                && !topic.getTargetGrade().trim().equals(lockedStudent.getGrade().trim()))) {
            throw new RuntimeException("Topic grade does not match student");
        }
        boolean majorApproved = topicMajorReviewMapper.selectCount(new LambdaQueryWrapper<ProjectTopicMajorReview>()
                .eq(ProjectTopicMajorReview::getTopicId, topic.getId())
                .eq(ProjectTopicMajorReview::getMajorId, lockedStudent.getOrgId())
                .eq(ProjectTopicMajorReview::getStatus, 1)) > 0;
        if (!majorApproved) {
            throw new RuntimeException("Topic is not approved for the student's major");
        }
        if (baseMapper.countByTopicId(selection.getTopicId()) > 0) {
            throw new RuntimeException("该课题已录取其他学生，无法重复确认");
        }
        List<MentorAssignment> topicAssignments = assignmentMapper.selectByTopicIdForUpdate(selection.getTopicId());
        boolean topicAlreadyAssigned = topicAssignments.stream()
                .anyMatch(item -> item.getStatus() != null && item.getStatus() >= 1 && item.getStatus() <= 3);
        if (topicAlreadyAssigned) {
            throw new RuntimeException("该课题已完成导师分配，无法重复确认");
        }

        int currentCount = baseMapper.countByTeacherId(teacherId);
        if (currentCount >= 8) {
            throw new RuntimeException("该教师已达到最大指导学生数量上限(8人)");
        }

        List<StudentSelection> affectedTopicSelections =
                studentSelectionMapper.selectPendingByTopicId(selection.getTopicId(), studentSelectionId);
        Set<Long> affectedStudentIds = affectedTopicSelections.stream()
                .map(StudentSelection::getStudentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> affectedTeacherIds = collectTeacherIds(lockedSelections);
        affectedTeacherIds.addAll(collectTeacherIds(affectedTopicSelections));

        int updated = studentSelectionMapper.confirmStudent(studentSelectionId, teacherId);
        if (updated != 1) {
            throw new RuntimeException("该学生已被其他老师录取或状态已变更");
        }

        // 当前志愿录取后：该学生的其他志愿、该课题被其他学生提交的待确认志愿都自动失效，保留完整历史。
        studentSelectionMapper.rejectOtherPendingByStudentId(studentId, studentSelectionId);
        studentSelectionMapper.rejectOtherPendingByTopicId(selection.getTopicId(), studentSelectionId);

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

        updateSelectedCount(selection.getTopicId());
        affectedStudentIds.add(studentId);
        cacheHelper.evictStudentSelectionCachesAfterCommit(affectedStudentIds, affectedTeacherIds, true);
        cacheHelper.clearAfterCommit("availableTopics");

        log.info("教师确认录取学生, studentId={}, teacherId={}, topicId={}, rejectedOtherPending=true, rejectedTopicCandidates=true",
                selection.getStudentId(), teacherId, selection.getTopicId());
        saveOperationLog(teacherId, "教师", "确认录取", "确认录取学生: " + selection.getStudentName(),
                "STUDENT_SELECTION", selection.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectStudent(Long studentSelectionId, Long teacherId) {
        StudentSelection requested = getById(studentSelectionId);
        if (requested == null) {
            throw new RuntimeException("选题记录不存在");
        }

        Long studentId = requested.getStudentId();
        SysUser lockedStudent = sysUserMapper.selectByIdForUpdate(studentId);
        SysUser lockedTeacher = sysUserMapper.selectByIdForUpdate(teacherId);
        if (lockedTeacher == null) {
            throw new RuntimeException("Teacher user does not exist");
        }
        if (!hasRole(lockedTeacher, "TEACHER") || !Integer.valueOf(1).equals(lockedTeacher.getStatus())) {
            throw new RuntimeException("Teacher account is disabled or does not have the teacher role");
        }
        if (lockedStudent == null) {
            throw new RuntimeException("学生用户不存在");
        }
        if (!hasRole(lockedStudent, "STUDENT") || !Integer.valueOf(1).equals(lockedStudent.getStatus())) {
            throw new RuntimeException("Student account is disabled or does not have the student role");
        }
        List<StudentSelection> lockedSelections =
                studentSelectionMapper.selectByStudentIdForUpdate(studentId);
        StudentSelection selection = lockedSelections.stream()
                .filter(item -> Objects.equals(item.getId(), studentSelectionId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("选题记录不存在"));

        if (!Objects.equals(selection.getTeacherId(), teacherId)) {
            throw new RuntimeException("无权操作此记录");
        }
        if (!Objects.equals(selection.getStatus(), 0)) {
            throw new RuntimeException("该学生已处理，无需重复操作");
        }

        selection.setStatus(2);
        updateById(selection);

        cacheHelper.evictStudentSelectionCachesAfterCommit(
                studentId, collectTeacherIds(lockedSelections), false);

        log.info("教师拒绝学生, studentId={}, teacherId={}", selection.getStudentId(), teacherId);
        saveOperationLog(teacherId, "教师", "拒绝录取", "拒绝学生: " + selection.getStudentName(),
                "STUDENT_SELECTION", selection.getId());
    }

    private Set<Long> collectTeacherIds(List<StudentSelection> selections) {
        Set<Long> teacherIds = new HashSet<>();
        for (StudentSelection item : selections) {
            if (item.getTeacherId() != null) {
                teacherIds.add(item.getTeacherId());
            }
        }
        return teacherIds;
    }

    private boolean hasRole(SysUser user, String role) {
        if (user == null || user.getRoleCodes() == null) {
            return false;
        }
        return java.util.Arrays.stream(user.getRoleCodes().split(","))
                .map(String::trim)
                .anyMatch(role::equals);
    }

    @Override
    @Cacheable(value = "candidates", key = "#teacherId")
    public List<StudentSelectionVO> getCandidatesByTeacherId(Long teacherId) {
        List<StudentSelectionVO> list = baseMapper.selectByTeacherIdVO(teacherId);
        for (StudentSelectionVO vo : list) {
            vo.setCurrentPhase(getCurrentPhase(vo.getStudentId()));
        }
        return list;
    }

    @Override
    public PageResult<StudentSelectionVO> getCandidatesByTeacherIdPage(
            Long teacherId, String studentName, String studentNo, String topicName,
            Integer isDoubleInnovation, String selectionPhase,
            Integer page, Integer size, String sortBy, String sortOrder) {
        page = page == null ? 1 : Math.max(page, 1);
        size = size == null ? 10 : Math.min(Math.max(size, 1), 100);
        // 查询总数
        String safeSortBy = Set.of("grade", "className", "volunteerOrder", "volunteer_order",
                "selectionPhase", "selection_phase", "createTime").contains(sortBy)
                ? sortBy : "createTime";
        String safeSortOrder = "asc".equalsIgnoreCase(sortOrder) ? "asc" : "desc";
        Long total = baseMapper.countCandidatesByTeacherId(
                teacherId, studentName, studentNo, topicName, isDoubleInnovation, selectionPhase);
        
        // 查询列表
        long offset = ((long) page - 1L) * size;
        List<StudentSelectionVO> list = baseMapper.selectCandidatesByTeacherIdPage(
                teacherId, studentName, studentNo, topicName, isDoubleInnovation, selectionPhase,
                offset, size, safeSortBy, safeSortOrder);
        
        // 设置当前阶段
        for (StudentSelectionVO vo : list) {
            vo.setCurrentPhase(getCurrentPhase(vo.getStudentId()));
        }
        
        return new PageResult<>(total, list, page, size);
    }


    @Override
    @Cacheable(value = "myPhase", key = "'current_' + #studentId")
    public String getCurrentPhase(Long studentId) {
        SysUser student = sysUserMapper.selectById(studentId);
        return getCurrentPhase(student, studentId);
    }

    /**
     * 使用已查询到的学生对象计算当前阶段，避免提交事务中重复查询 sys_user。
     */
    private String getCurrentPhase(SysUser student) {
        return getCurrentPhase(student, student != null ? student.getId() : null);
    }

    private String getCurrentPhase(SysUser student, Long studentId) {
        if (student == null) {
            log.warn("getCurrentPhase: 学生不存在, studentId={}", studentId);
            return "PHASE4";
        }

        String grade = student.getGrade();

        // 阶段节点创建时要求必须绑定年级，且实际编码通常为 SELECTION_P1_2022 这种形式。
        // 一次查询当前年级的全部选题阶段节点，再在内存中按 PHASE1 -> PHASE4 判断开放状态。
        LambdaQueryWrapper<TimeNode> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(TimeNode::getNodeCode, "SELECTION_P")
                .and(w -> w.eq(TimeNode::getTargetGrade, grade)
                        .or().isNull(TimeNode::getTargetGrade)
                        .or().eq(TimeNode::getTargetGrade, ""));
        List<TimeNode> phaseNodes = timeNodeService.list(wrapper);
        Map<Integer, TimeNode> phaseNodeMap = phaseNodes.stream()
                .filter(node -> node.getNodeCode() != null)
                .map(node -> Map.entry(parseSelectionPhaseNumber(node.getNodeCode()), node))
                .filter(entry -> entry.getKey() >= 1 && entry.getKey() <= 4)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (first, second) -> isExactGrade(first, grade)
                                ? first : second));

        LocalDateTime now = LocalDateTime.now();
        for (int phaseNum = 1; phaseNum <= 4; phaseNum++) {
            TimeNode node = phaseNodeMap.get(phaseNum);
            if (isNodeOpen(node, now)) {
                String result = "PHASE" + phaseNum;
                log.info("getCurrentPhase: studentId={}, grade={}, found open node={} -> {}", studentId, grade,
                        node.getNodeCode(), result);
                return result;
            }
        }

        log.info("getCurrentPhase: studentId={}, grade={}, no phase open", studentId, grade);
        return "NO_PHASE";
    }

    private boolean isExactGrade(TimeNode node, String grade) {
        return node != null && grade != null && grade.equals(node.getTargetGrade());
    }

    /**
     * 从 SELECTION_P1_2022 或 SELECTION_P1 中提取阶段编号。
     */
    private int parseSelectionPhaseNumber(String nodeCode) {
        int start = "SELECTION_P".length();
        int end = nodeCode.indexOf('_', start);
        String phaseNumber = end >= 0 ? nodeCode.substring(start, end) : nodeCode.substring(start);
        try {
            return Integer.parseInt(phaseNumber);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** 在已批量查询出的时间节点上判断是否开放，不再访问数据库。 */
    private boolean isNodeOpen(TimeNode node, LocalDateTime now) {
        if (node == null || !Integer.valueOf(1).equals(node.getStatus())) {
            return false;
        }
        if (node.getStartTime() != null && now.isBefore(node.getStartTime())) {
            return false;
        }
        return node.getEndTime() == null || !now.isAfter(node.getEndTime());
    }

    /**
     * 判断学生是否可以选题（考虑阶段开放状态 + 准入条件 + 已提交锁定）
     */
    @Override
    @Cacheable(value = "myPhase", key = "'can_' + #studentId")
    public boolean canSelect(Long studentId) {
        String phase = getCurrentPhase(studentId);
        boolean canSelect = canSelectWithPhase(studentId, phase);
        log.info("canSelect: studentId={}, phase={}, result={}", studentId, phase, canSelect);
        return canSelect;
    }

    private boolean canSelectWithPhase(Long studentId, String phase) {
        if ("NO_PHASE".equals(phase) || "PHASE4".equals(phase)) {
            return false;
        }

        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) return false;

        int phaseNum = Integer.parseInt(phase.replace("PHASE", ""));
        boolean isDoubleInnovation = student.getIsDoubleInnovation() != null && student.getIsDoubleInnovation() == 1;
        boolean hasAdvisor = student.getAdvisorId() != null;
        String grade = student.getGrade();

        // 查该学生在所有阶段的选题记录
        List<StudentSelection> allSelections = studentSelectionMapper.selectList(
                new LambdaQueryWrapper<StudentSelection>()
                        .eq(StudentSelection::getStudentId, studentId)
                        .ne(StudentSelection::getStatus, 4));

        boolean hasAnyRecord = !allSelections.isEmpty();
        boolean hasConfirmed = allSelections.stream().anyMatch(s -> s.getStatus() == 1);

        // 如果已被录取（任何阶段），后续阶段不能选
        if (hasConfirmed) {
            log.info("canSelectWithPhase: studentId={} already confirmed, blocked", studentId);
            return false;
        }

        // 检查该学生是否在当前阶段已提交过
        String currentPhaseCode = "PHASE" + phaseNum;
        long currentPhaseCount = allSelections.stream().filter(s -> currentPhaseCode.equals(s.getSelectionPhase())).count();
        if (currentPhaseCount > 0) {
            log.info("canSelectWithPhase: studentId={} already submitted in {}, blocked", studentId, currentPhaseCode);
            return false;
        }

        // 如果有任何记录且其中有待确认(status=0)，结果未出前不能选其他阶段
        boolean hasPending = allSelections.stream().anyMatch(s -> s.getStatus() == 0);
        if (hasPending) {
            log.info("canSelectWithPhase: studentId={} has pending selections, blocked", studentId);
            return false;
        }

        // 根据阶段检查准入条件
        switch (phaseNum) {
            case 1:
                // 第一阶段：仅双创或有导师学生
                return isDoubleInnovation || hasAdvisor;
            case 2:
                // 第二阶段：所有人可参与（含双创/有导师被拒的）
                return true;
            case 3:
                // 第三阶段：所有人都可以补选，只要志愿全被拒或从未选题
                if (!hasAnyRecord) return true; // 从未选题过
                boolean allRejected = allSelections.stream()
                        .allMatch(s -> s.getStatus() == 2);
                return allRejected;
            default:
                return false;
        }
    }

    /**
     * 获取选题原因（用于前端提示）
     * 返回值: null=可以选, "submitted"=已提交, "closed"=阶段关闭, "access"=不符合准入条件
     */
    @Override
    public String getCanSelectReason(Long studentId) {
        String phase = getCurrentPhase(studentId);

        if ("NO_PHASE".equals(phase) || "PHASE4".equals(phase)) {
            // 没有开放阶段时，区分“尚未开始”和“已经结束”，避免前端统一提示造成误解。
            SysUser student = sysUserMapper.selectById(studentId);
            return student == null ? "closed" : getSelectionWindowReason(student.getGrade());
        }

        boolean canSelect = canSelectWithPhase(studentId, phase);
        if (canSelect) return null;

        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) return "closed";

        int phaseNum = Integer.parseInt(phase.replace("PHASE", ""));
        boolean isDoubleInnovation = student.getIsDoubleInnovation() != null && student.getIsDoubleInnovation() == 1;
        boolean hasAdvisor = student.getAdvisorId() != null;
        String grade = student.getGrade();

        // 查该学生的所有选题记录
        List<StudentSelection> allSelections = studentSelectionMapper.selectList(
                new LambdaQueryWrapper<StudentSelection>()
                        .eq(StudentSelection::getStudentId, studentId)
                        .ne(StudentSelection::getStatus, 4));

        boolean hasAnyRecord = !allSelections.isEmpty();
        boolean hasConfirmed = allSelections.stream().anyMatch(s -> s.getStatus() == 1);

        // 已被录取 → 不能再选
        if (hasConfirmed) {
            return "submitted";
        }

        String currentPhaseCode = "PHASE" + phaseNum;
        // 当前阶段已提交 → 不能再选
        long currentPhaseCount = allSelections.stream().filter(s -> currentPhaseCode.equals(s.getSelectionPhase())).count();
        if (currentPhaseCount > 0) {
            return "submitted";
        }

        // 有待确认(status=0)，结果未出前不能选其他阶段
        boolean hasPending = allSelections.stream().anyMatch(s -> s.getStatus() == 0);
        if (hasPending) {
            return "submitted";
        }

        // 检查准入条件
        switch (phaseNum) {
            case 1:
                if (!(isDoubleInnovation || hasAdvisor)) return "access";
                break;
            case 2:
                break; // 所有人都能选
            case 3:
                if (hasAnyRecord) {
                    boolean allRejected = allSelections.stream()
                            .allMatch(s -> s.getStatus() == 2);
                    if (!allRejected) return "access";
                }
                break;
        }

        // 阶段节点关闭
        String phaseCode = buildNodeCode("SELECTION_P" + phaseNum, grade);
        if (!isNodeOpen(phaseCode, grade)) {
            return "closed";
        }
        return null;
    }

    private String getSelectionWindowReason(String grade) {
        LocalDateTime now = LocalDateTime.now();
        boolean hasConfiguredNode = false;
        boolean hasStartedNode = false;
        boolean hasFutureNode = false;

        for (int phaseNum = 1; phaseNum <= 4; phaseNum++) {
            TimeNode node = timeNodeService.getByCodeAndGrade(buildNodeCode("SELECTION_P" + phaseNum, grade), grade);
            if (node == null) continue;
            hasConfiguredNode = true;
            if (node.getStatus() != null && node.getStatus() == 1) {
                if (node.getStartTime() == null || !now.isBefore(node.getStartTime())) {
                    hasStartedNode = true;
                } else {
                    hasFutureNode = true;
                }
            }
        }

        // 有已开始但当前不开放的节点，说明选题阶段已经结束或被关闭。
        if (hasStartedNode) return "closed";
        // 存在未来开放节点，说明选题尚未开始。
        if (hasFutureNode) return "not_started";
        // 没有配置节点时沿用关闭提示，避免误报“尚未开始”。
        return hasConfiguredNode ? "closed" : "closed";
    }

    private String buildNodeCode(String baseCode, String grade) {
        if (StrUtil.isBlank(grade)) {
            return baseCode;
        }
        String codedWithGrade = baseCode + "_" + grade;
        TimeNode node = timeNodeService.getByCodeAndGrade(codedWithGrade, grade);
        if (node != null) {
            return codedWithGrade;
        }
        return baseCode;
    }

    private boolean isNodeOpen(String nodeCode, String grade) {
        boolean result = timeNodeService.isNodeOpen(nodeCode, grade);
        log.info("isNodeOpen: nodeCode={}, grade={}, result={}", nodeCode, grade, result);
        return result;
    }

    /**
     * 重新计算指定课题的已录取人数（仅 status=1）并更新到 project_topic 表。
     */
    public void updateSelectedCount(Long topicId) {
        int count = baseMapper.countSelectedStudentsByTopicId(topicId);
        ProjectTopic topic = projectTopicMapper.selectById(topicId);
        log.info("[SELECTED-COUNT-ASYNC] topicId={}, oldCount={}, newCount={}", topicId, topic != null ? topic.getSelectedCount() : "null", count);
        if (topic != null) {
            topic.setSelectedCount(count);
            projectTopicMapper.updateById(topic);
        }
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
