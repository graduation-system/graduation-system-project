package com.graduation.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.graduation.entity.*;
import com.graduation.mapper.*;
import com.graduation.service.ExportService;
import com.graduation.service.export.*;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 资格、课题按专业审核明细所属系划分范围；最终结果类报表以 mentor_assignment 为唯一权威来源。
 * student_selection 只作为最终分配的志愿快照与数据校验来源。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ExportServiceImpl implements ExportService {
    private static final int MAX_STUDENTS_PER_TEACHER = 8;
    private static final String NORMAL = "正常";

    private final TeacherQualificationMapper qualificationMapper;
    private final TeacherQualificationMajorReviewMapper qualificationReviewMapper;
    private final ProjectTopicMapper topicMapper;
    private final ProjectTopicMajorReviewMapper topicReviewMapper;
    private final StudentSelectionMapper selectionMapper;
    private final MentorAssignmentMapper assignmentMapper;
    private final SysUserMapper userMapper;
    private final OrganizationMapper organizationMapper;
    private final TimeNodeMapper timeNodeMapper;
    private final OperationLogMapper operationLogMapper;

    private String role(SysUser user) {
        String codes = user == null ? null : user.getRoleCodes();
        if (codes == null) return "UNKNOWN";
        if (codes.contains("COLLEGE_ADMIN")) return "COLLEGE_ADMIN";
        if (codes.contains("DEPT_ADMIN")) return "DEPT_ADMIN";
        if (codes.contains("TEACHER")) return "TEACHER";
        return "UNKNOWN";
    }
    private Long userId(SysUser user) { return user == null ? null : user.getId(); }
    private String clean(String value) { return value == null || value.trim().isEmpty() ? null : value.trim(); }

    /** 系管理员固定本系；学院管理员可选择某系；教师没有“所属系”数据范围。 */
    private Long scopedDeptId(String deptCode, SysUser user) {
        if ("DEPT_ADMIN".equals(role(user))) {
            Long deptId = user == null ? null : user.getOrgId();
            if (deptId == null) throw new IllegalArgumentException("系管理员未绑定所属系，无法导出数据");
            return deptId;
        }
        if (!"COLLEGE_ADMIN".equals(role(user))) return null;
        String code = clean(deptCode);
        if (code == null) return null;
        Organization dept = organizationMapper.selectOne(new LambdaQueryWrapper<Organization>()
                .eq(Organization::getCode, code).eq(Organization::getOrgType, "DEPT").eq(Organization::getStatus, 1));
        if (dept == null) throw new IllegalArgumentException("所选系不存在或已停用");
        return dept.getId();
    }

    private List<ProjectTopicMajorReview> topicReviews(Long topicId) { return topicReviewMapper.selectByTopicId(topicId); }
    private boolean approvedTopic(ProjectTopic topic, Long deptId) {
        if (topic == null || (!Objects.equals(topic.getStatus(), 1) && !Objects.equals(topic.getStatus(), 4))) return false;
        return topicReviews(topic.getId()).stream().anyMatch(review -> Objects.equals(review.getStatus(), 1)
                && (deptId == null || Objects.equals(review.getDepartmentId(), deptId)));
    }

    private List<ProjectTopic> topicsInScope(String deptCode, String grade, Integer status, Integer isEnterprise, SysUser user) {
        Long deptId = scopedDeptId(deptCode, user);
        List<ProjectTopic> topics = topicMapper.selectList(new LambdaQueryWrapper<ProjectTopic>()
                .eq("TEACHER".equals(role(user)), ProjectTopic::getTeacherId, userId(user))
                .eq(clean(grade) != null, ProjectTopic::getTargetGrade, clean(grade))
                .eq(status != null, ProjectTopic::getStatus, status)
                .eq(isEnterprise != null, ProjectTopic::getIsEnterprise, isEnterprise));
        return topics.stream().filter(topic -> deptId == null || topicReviews(topic.getId()).stream()
                        .anyMatch(review -> Objects.equals(review.getDepartmentId(), deptId)))
                .sorted(Comparator.comparing(ProjectTopic::getTargetGrade, Comparator.nullsLast(String::compareTo))
                        .thenComparing(ProjectTopic::getTopicCode, Comparator.nullsLast(String::compareTo))
                        .thenComparing(ProjectTopic::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }
    private List<ProjectTopic> approvedTopicsInScope(String deptCode, String grade, Integer enterprise, SysUser user) {
        Long deptId = scopedDeptId(deptCode, user);
        return topicsInScope(deptCode, grade, null, enterprise, user).stream()
                .filter(topic -> approvedTopic(topic, deptId)).collect(Collectors.toList());
    }

    private String statusText(Integer status) {
        if (Objects.equals(status, 1)) return "通过";
        if (Objects.equals(status, 2)) return "不通过";
        if (Objects.equals(status, 3)) return "撤销";
        if (Objects.equals(status, 4)) return "部分通过";
        return "待审核";
    }
    private String assignmentStatusText(Integer status) {
        if (Objects.equals(status, 4)) return "历史失效";
        return Objects.equals(status, 3) ? "已生效" : Objects.equals(status, 2) ? "已公示" : "已分配";
    }
    private String qualificationReviewText(TeacherQualification qualification, Long deptId) {
        return qualificationReviewMapper.selectByQualificationId(qualification.getId()).stream()
                .filter(review -> deptId == null || Objects.equals(review.getDepartmentId(), deptId))
                .map(review -> review.getMajorName() + "（" + statusText(review.getStatus())
                        + (Objects.equals(review.getStatus(), 2) && clean(review.getRejectReason()) != null ? "：" + clean(review.getRejectReason()) : "") + "）")
                .collect(Collectors.joining("；"));
    }
    private String topicReviewText(ProjectTopic topic, Long deptId) {
        return topicReviews(topic.getId()).stream().filter(review -> deptId == null || Objects.equals(review.getDepartmentId(), deptId))
                .map(review -> review.getMajorName() + "（" + statusText(review.getStatus())
                        + (Objects.equals(review.getStatus(), 2) && clean(review.getRejectReason()) != null ? "：" + clean(review.getRejectReason()) : "") + "）")
                .collect(Collectors.joining("；"));
    }

    /** 当前有效导师分配是最终归属；异常不丢弃，写入 Excel 的“数据校验”列。 */
    private List<FinalAssignment> finalAssignments(String grade, Long deptId, Long teacherId) {
        List<MentorAssignment> assignments = assignmentMapper.selectList(new LambdaQueryWrapper<MentorAssignment>()
                .in(MentorAssignment::getStatus, 1, 2, 3)
                .eq(clean(grade) != null, MentorAssignment::getGrade, clean(grade))
                .eq(teacherId != null, MentorAssignment::getTeacherId, teacherId)
                .orderByAsc(MentorAssignment::getGrade).orderByAsc(MentorAssignment::getStudentNo).orderByAsc(MentorAssignment::getId));
        if (assignments.isEmpty()) return new ArrayList<>();

        Set<Long> studentIds = assignments.stream().map(MentorAssignment::getStudentId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, SysUser> students = studentIds.isEmpty() ? Collections.emptyMap() : userMapper.selectBatchIds(studentIds).stream().collect(Collectors.toMap(SysUser::getId, value -> value));
        List<StudentSelection> accepted = selectionMapper.selectList(new LambdaQueryWrapper<StudentSelection>()
                .eq(StudentSelection::getStatus, 1).in(!studentIds.isEmpty(), StudentSelection::getStudentId, studentIds));
        Map<String, List<StudentSelection>> selections = accepted.stream().collect(Collectors.groupingBy(item -> key(item.getStudentId(), item.getTopicId())));

        Set<Long> majorIds = new HashSet<>();
        accepted.forEach(item -> { if (item.getMajorId() != null) majorIds.add(item.getMajorId()); });
        students.values().forEach(item -> { if (item.getOrgId() != null) majorIds.add(item.getOrgId()); });
        Map<Long, Organization> majors = majorIds.isEmpty() ? Collections.emptyMap() : organizationMapper.selectBatchIds(majorIds).stream().collect(Collectors.toMap(Organization::getId, value -> value));
        Set<Long> deptIds = majors.values().stream().map(Organization::getParentId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Organization> depts = deptIds.isEmpty() ? Collections.emptyMap() : organizationMapper.selectBatchIds(deptIds).stream().collect(Collectors.toMap(Organization::getId, value -> value));
        Map<Long, Long> byStudent = assignments.stream().collect(Collectors.groupingBy(MentorAssignment::getStudentId, Collectors.counting()));
        Map<Long, Long> byTopic = assignments.stream().collect(Collectors.groupingBy(MentorAssignment::getTopicId, Collectors.counting()));

        List<FinalAssignment> result = new ArrayList<>();
        for (MentorAssignment assignment : assignments) {
            List<String> issues = new ArrayList<>();
            List<StudentSelection> matched = selections.getOrDefault(key(assignment.getStudentId(), assignment.getTopicId()), Collections.emptyList());
            StudentSelection selection = matched.isEmpty() ? null : matched.get(0);
            if (selection == null) issues.add("缺少对应的已录取志愿记录");
            if (matched.size() > 1) issues.add("同一学生和课题存在多条已录取志愿记录");
            if (byStudent.getOrDefault(assignment.getStudentId(), 0L) > 1) issues.add("同一学生存在多条当前有效分配");
            if (byTopic.getOrDefault(assignment.getTopicId(), 0L) > 1) issues.add("同一课题存在多条当前有效分配");
            if (selection != null && !Objects.equals(clean(selection.getGrade()), clean(assignment.getGrade()))) issues.add("选题记录与分配记录年级不一致");
            if (selection != null && !Objects.equals(selection.getTeacherId(), assignment.getTeacherId())) issues.add("选题记录与分配记录教师不一致");

            SysUser student = students.get(assignment.getStudentId());
            Long majorId = selection != null ? selection.getMajorId() : student == null ? null : student.getOrgId();
            Organization major = majors.get(majorId);
            Organization dept = major == null ? null : depts.get(major.getParentId());
            if (major == null) issues.add("学生专业快照不存在或已失效");
            else if (!"MAJOR".equals(major.getOrgType())) issues.add("学生专业快照不是专业组织");
            if (dept == null) issues.add("学生所属系不存在");
            if (deptId == null || (dept != null && Objects.equals(dept.getId(), deptId))) result.add(new FinalAssignment(assignment, selection, major, dept, issues));
        }
        return result;
    }

    private String key(Long first, Long second) { return String.valueOf(first) + ':' + second; }
    private Map<Long, List<FinalAssignment>> finalAssignmentsByTopic(List<FinalAssignment> assignments) {
        return assignments.stream().collect(Collectors.groupingBy(item -> item.assignment.getTopicId()));
    }
    private Comparator<FinalAssignment> finalAssignmentComparator() {
        return Comparator.comparing((FinalAssignment item) -> item.assignment.getGrade(), Comparator.nullsLast(String::compareTo))
                .thenComparing(item -> item.dept == null ? null : item.dept.getName(), Comparator.nullsLast(String::compareTo))
                .thenComparing(item -> item.major == null ? null : item.major.getName(), Comparator.nullsLast(String::compareTo))
                .thenComparing(item -> item.assignment.getStudentNo(), Comparator.nullsLast(String::compareTo));
    }
    private String checkText(Collection<FinalAssignment> assignments) {
        LinkedHashSet<String> issues = assignments.stream().filter(item -> !item.isNormal()).flatMap(item -> item.issues.stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return issues.isEmpty() ? NORMAL : String.join("；", issues);
    }
    /** 全部历史统计保留停用的历史学生/专业；当前进行中统计仅统计当前有效学生和专业。 */
    private Set<Long> studentIdsOfDept(Long deptId, String grade, boolean activeOnly) {
        if (deptId == null) return Collections.emptySet();
        List<Organization> majors = organizationMapper.selectList(new LambdaQueryWrapper<Organization>()
                .eq(Organization::getParentId, deptId).eq(Organization::getOrgType, "MAJOR").eq(activeOnly, Organization::getStatus, 1));
        if (majors.isEmpty()) return Collections.emptySet();
        return userMapper.selectList(new LambdaQueryWrapper<SysUser>().like(SysUser::getRoleCodes, "STUDENT").eq(activeOnly, SysUser::getStatus, 1)
                        .in(SysUser::getOrgId, majors.stream().map(Organization::getId).collect(Collectors.toSet()))
                        .eq(clean(grade) != null, SysUser::getGrade, clean(grade)))
                .stream().map(SysUser::getId).collect(Collectors.toSet());
    }

    @Override
    public void exportQualification(HttpServletResponse response, String deptCode, String academicYear, Integer status, SysUser currentUser) throws IOException {
        Long deptId = scopedDeptId(deptCode, currentUser);
        List<TeacherQualification> qualifications = qualificationMapper.selectList(new LambdaQueryWrapper<TeacherQualification>()
                .eq(clean(academicYear) != null, TeacherQualification::getAcademicYear, clean(academicYear)).eq(status != null, TeacherQualification::getStatus, status))
                .stream().filter(item -> deptId == null || qualificationReviewMapper.selectByQualificationId(item.getId()).stream()
                        .anyMatch(review -> Objects.equals(review.getDepartmentId(), deptId)))
                .sorted(Comparator.comparing(TeacherQualification::getAcademicYear, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(TeacherQualification::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(TeacherQualification::getTeacherNo, Comparator.nullsLast(String::compareTo))).collect(Collectors.toList());
        List<QualificationExcelVO> data = new ArrayList<>();
        for (TeacherQualification item : qualifications) {
            QualificationExcelVO row = new QualificationExcelVO();
            row.setIndex(data.size() + 1); row.setTeacherName(item.getTeacherName()); row.setTeacherNo(item.getTeacherNo());
            row.setMajorNames(item.getMajorNames()); row.setAcademicYear(item.getAcademicYear()); row.setStatusText(statusText(item.getStatus()));
            row.setMajorReviewStatus(qualificationReviewText(item, deptId)); row.setRejectReason(item.getRejectReason()); row.setReviewTime(item.getReviewTime());
            row.setResearchDirection(item.getResearchDirection()); row.setGuidanceHistory(item.getGuidanceHistory()); row.setResearchAchievements(item.getResearchAchievements()); data.add(row);
        }
        writeExcel(response, "导师资格申报汇总表", "导师资格申报.xlsx", data, QualificationExcelVO.class);
        logExport(currentUser, "导师资格申报汇总表", scope(currentUser, deptCode, null, academicYear));
    }

    @Override
    public void exportTopic(HttpServletResponse response, String deptCode, String grade, Integer status, Integer isEnterprise, SysUser currentUser) throws IOException {
        Long deptId = scopedDeptId(deptCode, currentUser);
        List<ProjectTopic> topics = topicsInScope(deptCode, grade, status, isEnterprise, currentUser);
        Map<Long, List<FinalAssignment>> globalByTopic = finalAssignmentsByTopic(finalAssignments(grade, null, null));
        Long teacherId = "TEACHER".equals(role(currentUser)) ? userId(currentUser) : null;
        Map<Long, List<FinalAssignment>> scopedByTopic = finalAssignmentsByTopic(finalAssignments(grade, deptId, teacherId));
        List<TopicExcelVO> data = new ArrayList<>();
        for (ProjectTopic item : topics) {
            List<FinalAssignment> global = globalByTopic.getOrDefault(item.getId(), Collections.emptyList());
            List<FinalAssignment> scoped = scopedByTopic.getOrDefault(item.getId(), Collections.emptyList());
            TopicExcelVO row = new TopicExcelVO();
            row.setIndex(data.size() + 1); row.setTopicCode(item.getTopicCode()); row.setTopicName(item.getTopicName()); row.setTargetGrade(item.getTargetGrade());
            row.setTargetMajorNames(item.getTargetMajorNames()); row.setStatusText(statusText(item.getStatus())); row.setMajorReviewStatus(topicReviewText(item, deptId));
            row.setRejectReason(item.getRejectReason()); row.setTopicType(item.getTopicType()); row.setIsEnterpriseText(Objects.equals(item.getIsEnterprise(), 1) ? "是" : "否");
            row.setEnterpriseName(item.getEnterpriseName()); row.setTeacherName(item.getTeacherName()); row.setGlobalSelectionStatus(global.isEmpty() ? "未录取" : "已录取");
            row.setGlobalSelectedCount(global.size()); row.setScopedSelectedCount(scoped.size()); row.setAbstractContent(item.getAbstractContent());
            row.setTechRoute(item.getTechRoute()); row.setExpectedResult(item.getExpectedResult()); row.setDataCheck(checkText(global)); data.add(row);
        }
        writeExcel(response, "课题申报汇总表", "课题申报汇总.xlsx", data, TopicExcelVO.class);
        logExport(currentUser, "课题申报汇总表", scope(currentUser, deptCode, grade, null));
    }

    @Override
    public void exportSelection(HttpServletResponse response, String deptCode, String grade, SysUser currentUser) throws IOException {
        Long deptId = scopedDeptId(deptCode, currentUser);
        Long teacherId = "TEACHER".equals(role(currentUser)) ? userId(currentUser) : null;
        List<FinalAssignment> assignments = finalAssignments(grade, deptId, teacherId); assignments.sort(finalAssignmentComparator());
        List<SelectionExcelVO> data = new ArrayList<>();
        for (FinalAssignment item : assignments) {
            MentorAssignment assignment = item.assignment; StudentSelection selection = item.selection; SelectionExcelVO row = new SelectionExcelVO();
            row.setIndex(data.size() + 1); row.setStudentName(assignment.getStudentName()); row.setStudentNo(assignment.getStudentNo()); row.setGrade(assignment.getGrade());
            row.setDeptName(item.dept == null ? "-" : item.dept.getName()); row.setMajorName(selection != null ? selection.getMajorName() : item.major == null ? "-" : item.major.getName());
            row.setVolunteerOrder(selection == null ? null : selection.getVolunteerOrder()); row.setTopicName(assignment.getTopicName()); row.setTeacherName(assignment.getTeacherName());
            row.setSelectionPhase(selection == null ? assignment.getAssignmentPhase() : selection.getSelectionPhase()); row.setStatusText("最终已录取"); row.setDataCheck(item.checkText()); data.add(row);
        }
        writeExcel(response, "选题结果汇总表", "选题结果汇总.xlsx", data, SelectionExcelVO.class);
        logExport(currentUser, "选题结果汇总表", scope(currentUser, deptCode, grade, null));
    }

    @Override
    public void exportAssignment(HttpServletResponse response, String deptCode, String grade, SysUser currentUser) throws IOException {
        Long deptId = scopedDeptId(deptCode, currentUser);
        Long teacherId = "TEACHER".equals(role(currentUser)) ? userId(currentUser) : null;
        List<FinalAssignment> assignments = finalAssignments(grade, deptId, teacherId); assignments.sort(finalAssignmentComparator());
        List<AssignmentExcelVO> data = new ArrayList<>();
        for (FinalAssignment item : assignments) {
            MentorAssignment assignment = item.assignment; AssignmentExcelVO row = new AssignmentExcelVO();
            row.setIndex(data.size() + 1); row.setStudentName(assignment.getStudentName()); row.setStudentNo(assignment.getStudentNo()); row.setGrade(assignment.getGrade());
            row.setDeptName(item.dept == null ? "-" : item.dept.getName()); row.setMajorName(item.selection != null ? item.selection.getMajorName() : item.major == null ? "-" : item.major.getName());
            row.setTopicName(assignment.getTopicName()); row.setTeacherName(assignment.getTeacherName()); row.setAssignMethod(assignment.getAssignMethod());
            row.setAssignmentPhase(assignment.getAssignmentPhase()); row.setStatusText(assignmentStatusText(assignment.getStatus())); row.setDataCheck(item.checkText()); data.add(row);
        }
        writeExcel(response, "导师分配汇总表", "导师分配汇总.xlsx", data, AssignmentExcelVO.class);
        logExport(currentUser, "导师分配汇总表", scope(currentUser, deptCode, grade, null));
    }

    @Override
    public void exportTeacherStatistics(HttpServletResponse response, String deptCode, String grade, SysUser currentUser) throws IOException {
        Long deptId = scopedDeptId(deptCode, currentUser);
        List<FinalAssignment> allAssignments = finalAssignments(null, null, null);
        List<FinalAssignment> scopedAssignments = finalAssignments(grade, deptId, null);
        Set<Long> teacherIds = teacherIdsForStatistics(deptId, grade, scopedAssignments);
        Map<Long, SysUser> teachers = teacherIds.isEmpty() ? Collections.emptyMap() : userMapper.selectBatchIds(teacherIds).stream().collect(Collectors.toMap(SysUser::getId, item -> item));
        List<TeacherStatExcelVO> data = new ArrayList<>();
        for (Long teacherId : teacherIds.stream().sorted().collect(Collectors.toList())) {
            SysUser teacher = teachers.get(teacherId); if (teacher == null) continue;
            int qualificationMajorCount = (int) qualificationReviewMapper.selectList(new LambdaQueryWrapper<TeacherQualificationMajorReview>()
                    .eq(TeacherQualificationMajorReview::getTeacherId, teacherId).eq(TeacherQualificationMajorReview::getStatus, 1)).stream()
                    .filter(review -> deptId == null || Objects.equals(review.getDepartmentId(), deptId)).count();
            int passedTopicCount = (int) topicsForTeacherInScope(teacherId, grade, deptId).stream().filter(topic -> approvedTopic(topic, deptId)).count();
            List<FinalAssignment> teacherScoped = scopedAssignments.stream().filter(item -> Objects.equals(item.assignment.getTeacherId(), teacherId)).collect(Collectors.toList());
            List<FinalAssignment> teacherTotal = allAssignments.stream().filter(item -> Objects.equals(item.assignment.getTeacherId(), teacherId)).collect(Collectors.toList());
            TeacherStatExcelVO row = new TeacherStatExcelVO();
            row.setIndex(data.size() + 1); row.setTeacherName(teacher.getRealName()); row.setTeacherNo(teacher.getUsername()); row.setQualificationMajorCount(qualificationMajorCount);
            row.setPassedTopicCount(passedTopicCount); row.setAssignedTopicCount((int) teacherScoped.stream().map(item -> item.assignment.getTopicId()).distinct().count());
            row.setScopedStudentCount((int) teacherScoped.stream().map(item -> item.assignment.getStudentId()).distinct().count());
            row.setTotalStudentCount((int) teacherTotal.stream().map(item -> item.assignment.getStudentId()).distinct().count());
            row.setRemainingQuota(Math.max(0, MAX_STUDENTS_PER_TEACHER - row.getTotalStudentCount())); row.setAnomalyCount((int) teacherScoped.stream().filter(item -> !item.isNormal()).count()); data.add(row);
        }
        writeExcel(response, "教师指导情况统计表", "教师指导情况统计.xlsx", data, TeacherStatExcelVO.class);
        logExport(currentUser, "教师指导情况统计表", scope(currentUser, deptCode, grade, null));
    }

    private Set<Long> teacherIdsForStatistics(Long deptId, String grade, List<FinalAssignment> scopedAssignments) {
        Set<Long> ids = new LinkedHashSet<>();
        if (deptId == null) {
            ids.addAll(userMapper.selectList(new LambdaQueryWrapper<SysUser>().like(SysUser::getRoleCodes, "TEACHER").eq(SysUser::getStatus, 1))
                    .stream().map(SysUser::getId).collect(Collectors.toSet()));
            return ids;
        }
        ids.addAll(qualificationReviewMapper.selectList(new LambdaQueryWrapper<TeacherQualificationMajorReview>()
                .eq(TeacherQualificationMajorReview::getDepartmentId, deptId).eq(TeacherQualificationMajorReview::getStatus, 1)).stream()
                .map(TeacherQualificationMajorReview::getTeacherId).collect(Collectors.toSet()));
        for (ProjectTopic topic : topicMapper.selectList(new LambdaQueryWrapper<ProjectTopic>().eq(clean(grade) != null, ProjectTopic::getTargetGrade, clean(grade))))
            if (approvedTopic(topic, deptId)) ids.add(topic.getTeacherId());
        ids.addAll(scopedAssignments.stream().map(item -> item.assignment.getTeacherId()).collect(Collectors.toSet()));
        return ids;
    }
    private List<ProjectTopic> topicsForTeacherInScope(Long teacherId, String grade, Long deptId) {
        return topicMapper.selectList(new LambdaQueryWrapper<ProjectTopic>().eq(ProjectTopic::getTeacherId, teacherId)
                        .eq(clean(grade) != null, ProjectTopic::getTargetGrade, clean(grade))).stream()
                .filter(topic -> deptId == null || topicReviews(topic.getId()).stream().anyMatch(review -> Objects.equals(review.getDepartmentId(), deptId))).collect(Collectors.toList());
    }

    @Override
    public void exportDeptProgress(HttpServletResponse response, boolean currentOnly, SysUser currentUser) throws IOException {
        if (!"COLLEGE_ADMIN".equals(role(currentUser))) throw new SecurityException("无权导出各系选题进度");
        List<String> grades = currentOnly ? new ArrayList<>(activeSelectionGrades()) : Collections.singletonList(null);
        if (grades.isEmpty()) throw new IllegalArgumentException("当前没有配置正在进行的、指定年级的毕业选题时间节点");
        grades.sort(Comparator.nullsLast(String::compareTo));
        List<Organization> depts = organizationMapper.selectList(new LambdaQueryWrapper<Organization>().eq(Organization::getOrgType, "DEPT")
                .eq(Organization::getStatus, 1).orderByAsc(Organization::getSortOrder));
        List<DeptProgressExcelVO> data = new ArrayList<>();
        for (String grade : grades) for (Organization dept : depts) {
            Set<Long> students = studentIdsOfDept(dept.getId(), grade, currentOnly); List<FinalAssignment> assignments = finalAssignments(grade, dept.getId(), null);
            Set<Long> selectedStudentIds = assignments.stream().map(item -> item.assignment.getStudentId()).filter(students::contains).collect(Collectors.toSet());
            int outOfRosterCount = (int) assignments.stream().map(item -> item.assignment.getStudentId()).filter(id -> !students.contains(id)).distinct().count();
            int selected = selectedStudentIds.size();
            DeptProgressExcelVO row = new DeptProgressExcelVO(); row.setIndex(data.size() + 1); row.setGrade(grade == null ? "全部历史年级" : grade + "级"); row.setDeptName(dept.getName()); row.setTotalStudents(students.size());
            row.setSelectedStudents(selected); row.setUnselectedStudents(Math.max(0, students.size() - selected));
            row.setCompletionRate(String.format("%.1f%%", students.isEmpty() ? 0 : selected * 100.0 / students.size()));
            row.setAnomalyCount((int) assignments.stream().filter(item -> !item.isNormal()).count() + outOfRosterCount); data.add(row);
        }
        String fileName = currentOnly ? "各系选题进度（当前进行中年级）.xlsx" : "各系选题进度（全部历史年级）.xlsx";
        writeExcel(response, "各系选题进度统计表", fileName, data, DeptProgressExcelVO.class);
        logExport(currentUser, "各系选题进度统计表", currentOnly ? "全院数据 + 当前进行中选题年级" : "全院数据 + 全部历史年级");
    }

    /** 支持节点编码 SELECTION_P1 / SELECTION_P1_2025；必须能得到明确 targetGrade 才可统计当前届。 */
    private Set<String> activeSelectionGrades() {
        LocalDateTime now = LocalDateTime.now();
        Set<String> grades = new LinkedHashSet<>();
        for (TimeNode node : timeNodeMapper.selectList(new LambdaQueryWrapper<TimeNode>().eq(TimeNode::getStatus, 1))) {
            String code = clean(node.getNodeCode());
            if (code == null || !code.matches("SELECTION_P[1-4](_.+)?")) continue;
            if (node.getStartTime() != null && now.isBefore(node.getStartTime())) continue;
            if (node.getEndTime() != null && now.isAfter(node.getEndTime())) continue;
            String grade = clean(node.getTargetGrade());
            if (grade == null && code.matches("SELECTION_P[1-4]_.+")) grade = clean(code.substring(code.indexOf('_', "SELECTION_P".length()) + 1));
            if (grade != null) grades.add(grade);
        }
        return grades;
    }

    @Override
    public void exportEnterpriseTopic(HttpServletResponse response, String deptCode, String grade, SysUser currentUser) throws IOException {
        Long deptId = scopedDeptId(deptCode, currentUser);
        List<ProjectTopic> topics = approvedTopicsInScope(deptCode, grade, 1, currentUser);
        Map<Long, List<FinalAssignment>> globalByTopic = finalAssignmentsByTopic(finalAssignments(grade, null, null));
        Map<Long, List<FinalAssignment>> scopedByTopic = finalAssignmentsByTopic(finalAssignments(grade, deptId, null));
        List<EnterpriseTopicExcelVO> data = new ArrayList<>();
        for (ProjectTopic topic : topics) {
            List<FinalAssignment> global = globalByTopic.getOrDefault(topic.getId(), Collections.emptyList());
            List<FinalAssignment> scoped = scopedByTopic.getOrDefault(topic.getId(), Collections.emptyList());
            FinalAssignment visible = scoped.size() == 1 ? scoped.get(0) : null; // 其他系学生仅显示“全局已录取”，不暴露身份信息。
            EnterpriseTopicExcelVO row = new EnterpriseTopicExcelVO(); row.setIndex(data.size() + 1); row.setTopicName(topic.getTopicName()); row.setTeacherName(topic.getTeacherName());
            row.setEnterpriseName(topic.getEnterpriseName()); row.setTargetGrade(topic.getTargetGrade()); row.setTargetMajorNames(topic.getTargetMajorNames());
            row.setMajorReviewStatus(topicReviewText(topic, deptId)); row.setGlobalSelectionStatus(global.isEmpty() ? "未录取" : "已录取");
            row.setStudentName(visible == null ? "-" : visible.assignment.getStudentName()); row.setStudentNo(visible == null ? "-" : visible.assignment.getStudentNo()); row.setDataCheck(checkText(global)); data.add(row);
        }
        writeExcel(response, "校企协同课题统计表", "校企协同课题统计.xlsx", data, EnterpriseTopicExcelVO.class);
        logExport(currentUser, "校企协同课题统计表", scope(currentUser, deptCode, grade, null));
    }

    private void writeExcel(HttpServletResponse response, String sheetName, String fileName, List<?> data, Class<?> rowClass) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20"));
        response.setHeader("X-Export-Empty", String.valueOf(data.isEmpty()));
        EasyExcel.write(response.getOutputStream(), rowClass).sheet(sheetName).doWrite(data);
    }
    private void logExport(SysUser user, String name, String scope) {
        try {
            OperationLog item = new OperationLog(); item.setUserId(userId(user)); item.setUserName(user == null || user.getRealName() == null ? "系统" : user.getRealName());
            item.setOperationType("数据导出"); item.setOperationDesc(name + " - " + scope); item.setTargetType("EXPORT"); item.setTargetId(0L); item.setCreateTime(LocalDateTime.now()); operationLogMapper.insert(item);
        } catch (Exception exception) { log.warn("记录导出日志失败: {}", exception.getMessage()); }
    }
    private String scope(SysUser user, String deptCode, String grade, String academicYear) {
        StringBuilder result = new StringBuilder("TEACHER".equals(role(user)) ? "本人数据" : "DEPT_ADMIN".equals(role(user)) ? "本系数据" : "全院数据");
        if ("COLLEGE_ADMIN".equals(role(user)) && clean(deptCode) != null) result.append(" + 系[").append(deptCode).append(']');
        if (clean(grade) != null) result.append(" + 年级[").append(grade).append(']');
        if (clean(academicYear) != null) result.append(" + 学年[").append(academicYear).append(']');
        return result.toString();
    }

    private static final class FinalAssignment {
        private final MentorAssignment assignment;
        private final StudentSelection selection;
        private final Organization major;
        private final Organization dept;
        private final List<String> issues;
        private FinalAssignment(MentorAssignment assignment, StudentSelection selection, Organization major, Organization dept, List<String> issues) {
            this.assignment = assignment; this.selection = selection; this.major = major; this.dept = dept; this.issues = issues;
        }
        private boolean isNormal() { return issues.isEmpty(); }
        private String checkText() { return isNormal() ? NORMAL : String.join("；", issues); }
    }
}
