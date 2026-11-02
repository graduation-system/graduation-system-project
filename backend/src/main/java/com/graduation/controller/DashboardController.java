package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.config.CacheHelper;
import com.graduation.entity.*;
import com.graduation.mapper.*;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final TeacherQualificationMapper qualMapper;
    private final ProjectTopicMapper topicMapper;
    private final ProjectTopicMajorReviewMapper topicMajorReviewMapper;
    private final StudentSelectionMapper selectionMapper;
    private final MentorAssignmentMapper assignmentMapper;
    private final SysUserMapper userMapper;
    private final OrganizationMapper orgMapper;
    private final TimeNodeMapper timeNodeMapper;
    private final DoubleInnovationApplicationMapper doubleInnovationApplicationMapper;
    private final com.graduation.service.StudentSelectionService studentSelectionService;
    private final CacheHelper cacheHelper;

    @GetMapping("/student")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<Map<String, Object>> studentDashboard(org.springframework.security.core.Authentication auth) {
        SysUser student = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, auth.getName()));
        if (student == null) return R.fail("用户不存在");

        return R.ok(cacheHelper.getStudentDashboard(student.getId(), student.getGrade(),
                () -> buildStudentDashboard(student)));
    }

    /**
     * 学生工作台-时间安排查询（支持事件名称过滤）
     */
    @GetMapping("/student/timeline")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<List<Map<String, Object>>> studentTimeline(
            org.springframework.security.core.Authentication auth,
            @RequestParam(required = false) String eventName) {
        SysUser student = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, auth.getName()));
        if (student == null) return R.fail("用户不存在");

        List<TimeNode> timeNodes = timeNodeMapper.selectList(new LambdaQueryWrapper<TimeNode>()
                .eq(TimeNode::getStatus, 1)
                .and(wrapper -> wrapper.eq(TimeNode::getTargetGrade, student.getGrade())
                        .or().isNull(TimeNode::getTargetGrade).or().eq(TimeNode::getTargetGrade, ""))
                .like(eventName != null && !eventName.trim().isEmpty(), TimeNode::getNodeName, eventName)
                .orderByAsc(TimeNode::getStartTime));

        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> timeline = timeNodes.stream()
                .map(node -> timelineItem(node, now))
                .collect(Collectors.toList());
        return R.ok(timeline);
    }

    /**
     * 学生工作台-待办与提醒分页查询（支持事件名称过滤）
     */
    @GetMapping("/student/reminders")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<PageResult<Map<String, Object>>> studentReminders(
            org.springframework.security.core.Authentication auth,
            @RequestParam(required = false) String eventName,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "5") long size) {
        SysUser student = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, auth.getName()));
        if (student == null) return R.fail("用户不存在");

        List<StudentSelection> selections = selectionMapper.selectList(new LambdaQueryWrapper<StudentSelection>()
                .eq(StudentSelection::getStudentId, student.getId()).orderByAsc(StudentSelection::getVolunteerOrder));
        List<MentorAssignment> assignments = assignmentMapper.selectList(new LambdaQueryWrapper<MentorAssignment>()
                .eq(MentorAssignment::getStudentId, student.getId()).orderByDesc(MentorAssignment::getUpdateTime));
        DoubleInnovationApplication doubleApplication = doubleInnovationApplicationMapper.selectOne(
                new LambdaQueryWrapper<DoubleInnovationApplication>().eq(DoubleInnovationApplication::getStudentId, student.getId())
                        .orderByDesc(DoubleInnovationApplication::getCreateTime).last("LIMIT 1"));

        boolean canSelect = studentSelectionService.canSelect(student.getId());
        String selectionReason = studentSelectionService.getCanSelectReason(student.getId());
        boolean assigned = assignments.stream().anyMatch(item -> item.getStatus() != null
                && item.getStatus() >= 1 && item.getStatus() <= 3);

        List<TimeNode> timeNodes = timeNodeMapper.selectList(new LambdaQueryWrapper<TimeNode>()
                .eq(TimeNode::getStatus, 1)
                .and(wrapper -> wrapper.eq(TimeNode::getTargetGrade, student.getGrade())
                        .or().isNull(TimeNode::getTargetGrade).or().eq(TimeNode::getTargetGrade, ""))
                .orderByAsc(TimeNode::getStartTime));
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> timeline = timeNodes.stream().map(node -> timelineItem(node, now)).collect(Collectors.toList());

        List<Map<String, Object>> allReminders = buildStudentReminders(canSelect, selectionReason, assigned, doubleApplication, timeline);

        // 按事件名称过滤
        if (eventName != null && !eventName.trim().isEmpty()) {
            allReminders = allReminders.stream()
                    .filter(r -> r.get("content") != null && r.get("content").toString().toLowerCase().contains(eventName.toLowerCase()))
                    .collect(Collectors.toList());
        }

        long total = allReminders.size();
        int fromIndex = (int) ((current - 1) * size);
        int toIndex = Math.min(fromIndex + (int) size, (int) total);

        List<Map<String, Object>> records = fromIndex >= total ? List.of() : allReminders.subList(fromIndex, toIndex);
        return R.ok(new PageResult<>(total, records, current, size));
    }

    /**
     * 学生工作台-我的最新动态分页查询（支持关键词模糊匹配）
     */
    @GetMapping("/student/activities")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<PageResult<Map<String, Object>>> studentActivities(
            org.springframework.security.core.Authentication auth,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "5") long size) {
        SysUser student = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, auth.getName()));
        if (student == null) return R.fail("用户不存在");

        List<StudentSelection> selections = selectionMapper.selectList(new LambdaQueryWrapper<StudentSelection>()
                .eq(StudentSelection::getStudentId, student.getId()).orderByAsc(StudentSelection::getVolunteerOrder));
        List<MentorAssignment> assignments = assignmentMapper.selectList(new LambdaQueryWrapper<MentorAssignment>()
                .eq(MentorAssignment::getStudentId, student.getId()).orderByDesc(MentorAssignment::getUpdateTime));
        DoubleInnovationApplication doubleApplication = doubleInnovationApplicationMapper.selectOne(
                new LambdaQueryWrapper<DoubleInnovationApplication>().eq(DoubleInnovationApplication::getStudentId, student.getId())
                        .orderByDesc(DoubleInnovationApplication::getCreateTime).last("LIMIT 1"));

        List<Map<String, Object>> allActivities = buildStudentActivities(selections, assignments, doubleApplication);

        // 按关键词模糊匹配
        if (keyword != null && !keyword.trim().isEmpty()) {
            allActivities = allActivities.stream()
                    .filter(a -> a.get("content") != null && a.get("content").toString().toLowerCase().contains(keyword.toLowerCase()))
                    .collect(Collectors.toList());
        }

        long total = allActivities.size();
        int fromIndex = (int) ((current - 1) * size);
        int toIndex = Math.min(fromIndex + (int) size, (int) total);

        List<Map<String, Object>> records = fromIndex >= total ? List.of() : allActivities.subList(fromIndex, toIndex);
        return R.ok(new PageResult<>(total, records, current, size));
    }

    private Map<String, Object> buildStudentDashboard(SysUser student) {
        List<StudentSelection> selections = selectionMapper.selectList(new LambdaQueryWrapper<StudentSelection>()
                .eq(StudentSelection::getStudentId, student.getId()).orderByAsc(StudentSelection::getVolunteerOrder));
        List<MentorAssignment> assignments = assignmentMapper.selectList(new LambdaQueryWrapper<MentorAssignment>()
                .eq(MentorAssignment::getStudentId, student.getId()).orderByDesc(MentorAssignment::getUpdateTime));
        DoubleInnovationApplication doubleApplication = doubleInnovationApplicationMapper.selectOne(
                new LambdaQueryWrapper<DoubleInnovationApplication>().eq(DoubleInnovationApplication::getStudentId, student.getId())
                        .orderByDesc(DoubleInnovationApplication::getCreateTime).last("LIMIT 1"));

        String phase = studentSelectionService.getCurrentPhase(student.getId());
        boolean canSelect = studentSelectionService.canSelect(student.getId());
        String selectionReason = studentSelectionService.getCanSelectReason(student.getId());
        boolean hasConfirmedSelection = selections.stream().anyMatch(item -> Objects.equals(item.getStatus(), 1));
        MentorAssignment latestAssignment = assignments.stream()
                .filter(item -> item.getStatus() != null && item.getStatus() >= 1 && item.getStatus() <= 3)
                .findFirst().orElse(null);
        boolean assigned = latestAssignment != null && latestAssignment.getStatus() != null
                && latestAssignment.getStatus() >= 1 && latestAssignment.getStatus() <= 3;

        // 本科导师与毕业设计选题指导教师分开显示，避免未完成选题时混淆两种身份。
        String undergraduateAdvisorName = "暂未确定";
        if (student.getAdvisorId() != null) {
            SysUser advisor = userMapper.selectById(student.getAdvisorId());
            if (advisor != null) undergraduateAdvisorName = advisor.getRealName();
        }

        String topicTeacherName = "暂未确定";
        String topicName = "暂未确定";
        if (assigned) {
            topicTeacherName = Optional.ofNullable(latestAssignment.getTeacherName()).orElse(topicTeacherName);
            topicName = Optional.ofNullable(latestAssignment.getTopicName()).orElse(topicName);
        } else if (hasConfirmedSelection) {
            StudentSelection confirmed = selections.stream().filter(item -> Objects.equals(item.getStatus(), 1)).findFirst().orElse(null);
            if (confirmed != null) {
                topicTeacherName = Optional.ofNullable(confirmed.getTeacherName()).orElse(topicTeacherName);
                topicName = Optional.ofNullable(confirmed.getTopicName()).orElse(topicName);
            }
        }

        List<TimeNode> timeNodes = timeNodeMapper.selectList(new LambdaQueryWrapper<TimeNode>()
                .eq(TimeNode::getStatus, 1)
                .and(wrapper -> wrapper.eq(TimeNode::getTargetGrade, student.getGrade())
                        .or().isNull(TimeNode::getTargetGrade).or().eq(TimeNode::getTargetGrade, ""))
                .orderByAsc(TimeNode::getStartTime));
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> timeline = timeNodes.stream().map(node -> timelineItem(node, now)).collect(Collectors.toList());

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("phase", phaseLabel(phase));
        overview.put("canSelect", canSelect);
        overview.put("selectionStatus", selectionStatusLabel(selections));
        overview.put("advisorName", topicTeacherName);
        overview.put("topicTeacherName", topicTeacherName);
        overview.put("undergraduateAdvisorName", undergraduateAdvisorName);
        overview.put("topicName", topicName);
        overview.put("doubleStatus", doubleStatusLabel(doubleApplication));
        overview.put("progress", calculateProgress(doubleApplication, selections, assigned));
        overview.put("progressItems", buildProgressItems(doubleApplication, selections, assigned));

        List<Map<String, Object>> selectionStatus = new ArrayList<>();
        selectionStatus.add(chartItem("待确认", selections.stream().filter(item -> Objects.equals(item.getStatus(), 0)).count()));
        selectionStatus.add(chartItem("已录取", selections.stream().filter(item -> Objects.equals(item.getStatus(), 1)).count()));
        selectionStatus.add(chartItem("已拒绝", selections.stream().filter(item -> Objects.equals(item.getStatus(), 2)).count()));
        selectionStatus.add(chartItem("已调整", selections.stream().filter(item -> Objects.equals(item.getStatus(), 3)).count()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("overview", overview);
        result.put("timeline", timeline);
        result.put("selectionStatus", selectionStatus);
        result.put("reminders", buildStudentReminders(canSelect, selectionReason, assigned, doubleApplication, timeline));
        result.put("activities", buildStudentActivities(selections, assignments, doubleApplication));
        return result;
    }

    private Map<String, Object> timelineItem(TimeNode node, LocalDateTime now) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("code", node.getNodeCode());
        item.put("name", node.getNodeName());
        item.put("startTime", node.getStartTime());
        item.put("endTime", node.getEndTime());
        item.put("description", node.getDescription());
        String status = "upcoming";
        if (node.getEndTime() != null && now.isAfter(node.getEndTime())) status = "finished";
        else if ((node.getStartTime() == null || !now.isBefore(node.getStartTime()))
                && (node.getEndTime() == null || !now.isAfter(node.getEndTime()))) status = "current";
        item.put("status", status);
        item.put("daysRemaining", "current".equals(status) && node.getEndTime() != null
                ? Math.max(0, ChronoUnit.DAYS.between(now, node.getEndTime())) : null);
        return item;
    }

    private Map<String, Object> chartItem(String name, long value) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("value", value);
        return item;
    }

    private int calculateProgress(DoubleInnovationApplication doubleApplication, List<StudentSelection> selections, boolean assigned) {
        int completed = 0;
        if (doubleApplication != null) completed++;
        if (!selections.isEmpty()) completed++;
        if (selections.stream().anyMatch(item -> Objects.equals(item.getStatus(), 1))) completed++;
        if (assigned) completed++;
        return completed * 25;
    }

    /**
     * 学生工作台-毕业设计进度明细。
     * 进度百分比与明细共用同一套判断条件，避免页面展示与百分比不一致。
     */
    private List<Map<String, Object>> buildProgressItems(DoubleInnovationApplication doubleApplication,
            List<StudentSelection> selections, boolean assigned) {
        List<Map<String, Object>> items = new ArrayList<>();
        items.add(progressItem("doubleApplication", "提交双创立项申请", doubleApplication != null));
        items.add(progressItem("submitSelection", "提交毕业设计志愿", !selections.isEmpty()));
        items.add(progressItem("confirmSelection", "志愿录取确认", selections.stream()
                .anyMatch(item -> Objects.equals(item.getStatus(), 1))));
        items.add(progressItem("mentorAssignment", "完成导师分配", assigned));
        return items;
    }

    private Map<String, Object> progressItem(String code, String name, boolean completed) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("code", code);
        item.put("name", name);
        item.put("completed", completed);
        item.put("status", completed ? "已完成" : "待完成");
        return item;
    }

    private String selectionStatusLabel(List<StudentSelection> selections) {
        if (selections.stream().anyMatch(item -> Objects.equals(item.getStatus(), 1))) return "已录取";
        if (selections.stream().anyMatch(item -> Objects.equals(item.getStatus(), 0))) return "待确认";
        // 原已录取志愿在管理员手动调整后会标记为3；没有新的已录取记录时，应显示已调整。
        if (selections.stream().anyMatch(item -> Objects.equals(item.getStatus(), 3))) return "已调整";
        if (selections.stream().anyMatch(item -> Objects.equals(item.getStatus(), 2))) return "待补选";
        return "未提交";
    }

    private String doubleStatusLabel(DoubleInnovationApplication application) {
        if (application == null) return "未申请";
        return switch (application.getStatus()) {
            case 0 -> "审核中";
            case 1 -> "已通过";
            case 2 -> "未通过";
            default -> "未知";
        };
    }

    private String phaseLabel(String phase) {
        return switch (phase) {
            case "PHASE1" -> "第一阶段优先选题";
            case "PHASE2" -> "第二阶段自主选题";
            case "PHASE3" -> "第三阶段补选";
            case "PHASE4" -> "第四阶段手动分配";
            case "NO_PHASE" -> "当前不在选题阶段";
            default -> "当前阶段未知";
        };
    }

    private List<Map<String, Object>> buildStudentReminders(boolean canSelect, String selectionReason, boolean assigned,
            DoubleInnovationApplication doubleApplication, List<Map<String, Object>> timeline) {
        List<Map<String, Object>> reminders = new ArrayList<>();
        if (canSelect) reminders.add(reminder("warning", "当前选题阶段已开放，请尽快完成志愿填报", "去选题", "/selection/available"));
        else if ("submitted".equals(selectionReason) && !assigned) reminders.add(reminder("info", "你已提交志愿，请留意导师确认结果", "查看结果", "/selection/my"));
        else if ("closed".equals(selectionReason) && !assigned) reminders.add(reminder("warning", "当前选题阶段已结束，请关注后续阶段安排", "查看进度", "/selection/my"));
        else if ("not_started".equals(selectionReason) && !assigned) reminders.add(reminder("info", "当前选题阶段尚未开始，请关注开放时间", "查看进度", "/selection/my"));
        else if ("access".equals(selectionReason) && !assigned) reminders.add(reminder("info", "当前阶段暂不满足选题条件，请关注后续选题安排", "查看进度", "/selection/my"));
        if (doubleApplication != null && Objects.equals(doubleApplication.getStatus(), 2)) reminders.add(reminder("error", "双创立项申请未通过，可查看原因后重新申请", "查看申请", "/selection/apply-double"));
        else if (doubleApplication != null && Objects.equals(doubleApplication.getStatus(), 0)) reminders.add(reminder("info", "双创立项申请正在审核中", "查看申请", "/selection/apply-double"));
        
        // 只过滤与学生相关的时间节点（排除导师资格申报、课题申报等教师专属节点）
        timeline.stream()
                .filter(item -> "current".equals(item.get("status")))
                .filter(item -> {
                    Object name = item.get("name");
                    if (name == null) return true;
                    String nameStr = name.toString().toLowerCase();
                    // 排除导师资格申报、课题申报等教师专属事项
                    return !nameStr.contains("导师资格") && !nameStr.contains("课题申报") && !nameStr.contains("资格申报");
                })
                .findFirst()
                .ifPresent(node -> {
                    Object days = node.get("daysRemaining");
                    if (days instanceof Long && (Long) days <= 3) 
                        reminders.add(reminder("error", node.get("name") + "将在 " + days + " 天后截止", "查看时间安排", "/selection/my"));
                });
        
        if (assigned) reminders.add(reminder("success", "导师与课题已确定，请及时关注后续毕业设计安排", "查看公示", "/selection/public"));
        if (reminders.isEmpty()) reminders.add(reminder("success", "当前暂无紧急待办，请持续关注系统进度", "查看可选课题", "/selection/available"));
        return reminders;
    }

    private Map<String, Object> reminder(String type, String content, String actionText, String path) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", type);
        item.put("content", content);
        item.put("actionText", actionText);
        item.put("path", path);
        return item;
    }

    private List<Map<String, Object>> buildStudentActivities(List<StudentSelection> selections, List<MentorAssignment> assignments,
            DoubleInnovationApplication doubleApplication) {
        List<Map<String, Object>> activities = new ArrayList<>();
        selections.forEach(item -> activities.add(activity("提交第" + item.getVolunteerOrder() + "志愿：" + item.getTopicName(), item.getUpdateTime())));
        assignments.stream()
                .filter(item -> item.getStatus() != null && item.getStatus() >= 1 && item.getStatus() <= 3)
                .limit(1)
                .forEach(item -> activities.add(activity("导师分配结果：" + item.getTeacherName(), item.getUpdateTime())));
        if (doubleApplication != null) activities.add(activity("双创立项申请状态：" + doubleStatusLabel(doubleApplication), doubleApplication.getUpdateTime()));
        return activities.stream().sorted((left, right) -> {
            LocalDateTime leftTime = (LocalDateTime) left.get("time");
            LocalDateTime rightTime = (LocalDateTime) right.get("time");
            if (leftTime == null) return 1;
            if (rightTime == null) return -1;
            return rightTime.compareTo(leftTime);
        }).limit(5).collect(Collectors.toList());
    }

    private Map<String, Object> activity(String content, LocalDateTime time) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("content", content);
        item.put("time", time);
        return item;
    }

    /**
     * 看板可选年级。所有图表均按学生年级 / 课题目标年级统一过滤。
     */
    @GetMapping("/grades")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<String>> dashboardGrades() {
        return R.ok(userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                        .like(SysUser::getRoleCodes, "STUDENT")
                        .isNotNull(SysUser::getGrade))
                .stream()
                .map(SysUser::getGrade)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(grade -> !grade.isEmpty())
                .distinct()
                .sorted(Comparator.reverseOrder())
                .collect(Collectors.toList()));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<Map<String, Object>> stats(@RequestParam(required = false) String grade) {
        String targetGrade = normalizeGrade(grade);
        List<SysUser> students = studentsOfGrade(targetGrade);
        List<ProjectTopic> availableTopics = availableTopicsOfGrade(targetGrade);
        Set<Long> studentIds = students.stream().map(SysUser::getId).collect(Collectors.toSet());
        int selectedStudents = selectedStudentIds(targetGrade, studentIds).size();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalStudents", students.size());
        stats.put("totalTeachers", userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().like(SysUser::getRoleCodes, "TEACHER")));
        stats.put("totalQualifications", qualMapper.selectCount(
                new LambdaQueryWrapper<TeacherQualification>().eq(TeacherQualification::getStatus, 1)));
        stats.put("totalTopics", availableTopics.size());
        stats.put("totalSelected", selectedStudents);
        stats.put("totalAssigned", assignmentMapper.selectCount(
                new LambdaQueryWrapper<MentorAssignment>()
                        .in(MentorAssignment::getStatus, 1, 2, 3)
                        .eq(targetGrade != null, MentorAssignment::getGrade, targetGrade)));
        return R.ok(stats);
    }

    @GetMapping("/recent")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<PageResult<StudentSelection>> recentSelections(@RequestParam(defaultValue = "1") long current,
                                                                @RequestParam(defaultValue = "10") long size) {
        size = Math.min(Math.max(size, 1), 50);
        LambdaQueryWrapper<StudentSelection> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(StudentSelection::getId, StudentSelection::getStudentId,
                       StudentSelection::getStudentName, StudentSelection::getStudentNo,
                       StudentSelection::getGrade, StudentSelection::getMajorId,
                       StudentSelection::getMajorName, StudentSelection::getTopicId,
                       StudentSelection::getTopicName, StudentSelection::getTeacherId,
                       StudentSelection::getTeacherName, StudentSelection::getVolunteerOrder,
                       StudentSelection::getSelectionPhase, StudentSelection::getStatus,
                       StudentSelection::getCreateTime, StudentSelection::getUpdateTime);
        wrapper.orderByDesc(StudentSelection::getCreateTime).orderByDesc(StudentSelection::getId);
        Page<StudentSelection> page = selectionMapper.selectPage(new Page<>(Math.max(current, 1), size), wrapper);
        return R.ok(new PageResult<>(page.getTotal(), page.getRecords(), page.getCurrent(), page.getSize()));
    }

    /**
     * 课题占用情况：严格按 topicId 聚合，每个课题最多对应一名已录取学生。
     */
    @GetMapping("/topic-selection")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<Map<String, Object>>> topicSelection(@RequestParam(required = false) String grade) {
        return R.ok(topicSelectionRows(normalizeGrade(grade)).stream().limit(10).collect(Collectors.toList()));
    }

    @GetMapping("/topic-selection/detail")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<Map<String, Object>>> topicSelectionDetail(@RequestParam(required = false) String grade) {
        return R.ok(topicSelectionRows(normalizeGrade(grade)));
    }

    private List<Map<String, Object>> topicSelectionRows(String grade) {
        List<ProjectTopic> topics = availableTopicsOfGrade(grade);
        Set<Long> topicIds = topics.stream().map(ProjectTopic::getId).collect(Collectors.toSet());
        Set<Long> selectedTopicIds = topicIds.isEmpty() ? Collections.emptySet() : selectionMapper.selectList(
                new LambdaQueryWrapper<StudentSelection>()
                        .eq(StudentSelection::getStatus, 1)
                        .in(StudentSelection::getTopicId, topicIds))
                .stream().map(StudentSelection::getTopicId).collect(Collectors.toSet());

        return topics.stream()
                .sorted(Comparator.comparing((ProjectTopic topic) -> selectedTopicIds.contains(topic.getId())).reversed()
                        .thenComparing(ProjectTopic::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(topic -> {
                    boolean selected = selectedTopicIds.contains(topic.getId());
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", topic.getId());
                    row.put("name", topicDisplayName(topic));
                    row.put("value", selected ? 1 : 0);
                    row.put("status", selected ? "已选" : "可选");
                    return row;
                }).collect(Collectors.toList());
    }

    /**
     * 学生选题进度。每名学生只计入一个最终状态，不按多个志愿记录重复计数。
     */
    @GetMapping("/selection-status")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<Map<String, Object>>> selectionStatus(@RequestParam(required = false) String grade) {
        String targetGrade = normalizeGrade(grade);
        List<SysUser> students = studentsOfGrade(targetGrade);
        Set<Long> studentIds = students.stream().map(SysUser::getId).collect(Collectors.toSet());
        Set<Long> confirmedIds = selectedStudentIds(targetGrade, studentIds);
        Set<Long> pendingIds = studentIds.isEmpty() ? Collections.emptySet() : selectionMapper.selectList(
                new LambdaQueryWrapper<StudentSelection>().eq(StudentSelection::getStatus, 0)
                        .eq(targetGrade != null, StudentSelection::getGrade, targetGrade))
                .stream().map(StudentSelection::getStudentId)
                .filter(studentIds::contains)
                .filter(id -> !confirmedIds.contains(id))
                .collect(Collectors.toSet());
        int unselected = Math.max(0, students.size() - confirmedIds.size() - pendingIds.size());
        return R.ok(List.of(
                chartItem("已录取", confirmedIds.size()),
                chartItem("待确认", pendingIds.size()),
                chartItem("未选题/待补选", unselected)
        ));
    }

    /**
     * 可选课题类型：包含完全通过和部分通过，但必须至少有一个专业审核通过。
     */
    @GetMapping("/topic-type")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<Map<String, Object>>> topicType(@RequestParam(required = false) String grade) {
        Map<String, Long> countMap = availableTopicsOfGrade(normalizeGrade(grade)).stream()
                .collect(Collectors.groupingBy(ProjectTopic::getTopicType, Collectors.counting()));
        return R.ok(countMap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.nullsLast(String::compareTo)))
                .map(e -> chartItem(e.getKey(), e.getValue().intValue()))
                .collect(Collectors.toList()));
    }

    /**
     * 各系学生选题进度：按学生所在专业归属到系，而非按教师发布课题所属系归属。
     */
    @GetMapping("/dept-progress")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<Map<String, Object>>> deptProgress(@RequestParam(required = false) String grade) {
        String targetGrade = normalizeGrade(grade);
        List<SysUser> students = studentsOfGrade(targetGrade);
        Set<Long> allStudentIds = students.stream().map(SysUser::getId).collect(Collectors.toSet());
        Set<Long> confirmedIds = selectedStudentIds(targetGrade, allStudentIds);
        List<Organization> depts = orgMapper.selectList(new LambdaQueryWrapper<Organization>()
                .eq(Organization::getOrgType, "DEPT").eq(Organization::getStatus, 1)
                .orderByAsc(Organization::getSortOrder));
        List<Organization> majors = orgMapper.selectList(new LambdaQueryWrapper<Organization>()
                .eq(Organization::getOrgType, "MAJOR").eq(Organization::getStatus, 1));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Organization dept : depts) {
            Set<Long> majorIds = majors.stream()
                    .filter(major -> Objects.equals(major.getParentId(), dept.getId()))
                    .map(Organization::getId).collect(Collectors.toSet());
            List<SysUser> deptStudents = students.stream()
                    .filter(student -> majorIds.contains(student.getOrgId()))
                    .collect(Collectors.toList());
            Set<Long> deptStudentIds = deptStudents.stream().map(SysUser::getId).collect(Collectors.toSet());
            int selected = (int) confirmedIds.stream().filter(deptStudentIds::contains).count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", dept.getName());
            row.put("selected", selected);
            row.put("unselected", Math.max(0, deptStudents.size() - selected));
            result.add(row);
        }
        return R.ok(result);
    }

    private String normalizeGrade(String grade) {
        return grade == null || grade.trim().isEmpty() ? null : grade.trim();
    }

    private List<SysUser> studentsOfGrade(String grade) {
        return userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .like(SysUser::getRoleCodes, "STUDENT")
                .eq(SysUser::getStatus, 1)
                .eq(grade != null, SysUser::getGrade, grade));
    }

    private Set<Long> selectedStudentIds(String grade, Set<Long> allowedStudentIds) {
        if (allowedStudentIds.isEmpty()) return Collections.emptySet();
        return selectionMapper.selectList(new LambdaQueryWrapper<StudentSelection>()
                        .eq(StudentSelection::getStatus, 1)
                        .eq(grade != null, StudentSelection::getGrade, grade))
                .stream().map(StudentSelection::getStudentId)
                .filter(allowedStudentIds::contains)
                .collect(Collectors.toSet());
    }

    private List<ProjectTopic> availableTopicsOfGrade(String grade) {
        List<ProjectTopic> candidates = topicMapper.selectList(new LambdaQueryWrapper<ProjectTopic>()
                .in(ProjectTopic::getStatus, 1, 4)
                .eq(grade != null, ProjectTopic::getTargetGrade, grade));
        if (candidates.isEmpty()) return candidates;
        Set<Long> approvedTopicIds = topicMajorReviewMapper.selectList(new LambdaQueryWrapper<ProjectTopicMajorReview>()
                        .eq(ProjectTopicMajorReview::getStatus, 1)
                        .in(ProjectTopicMajorReview::getTopicId,
                                candidates.stream().map(ProjectTopic::getId).collect(Collectors.toSet())))
                .stream().map(ProjectTopicMajorReview::getTopicId).collect(Collectors.toSet());
        return candidates.stream().filter(topic -> approvedTopicIds.contains(topic.getId())).collect(Collectors.toList());
    }

    private String topicDisplayName(ProjectTopic topic) {
        return (topic.getTopicCode() == null || topic.getTopicCode().isBlank() ? "" : "[" + topic.getTopicCode() + "] ")
                + Objects.toString(topic.getTopicName(), "未命名课题");
    }
}
