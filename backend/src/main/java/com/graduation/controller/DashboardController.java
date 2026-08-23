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
        boolean assigned = !assignments.isEmpty() && assignments.get(0).getStatus() != null && assignments.get(0).getStatus() >= 1;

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
        MentorAssignment latestAssignment = assignments.isEmpty() ? null : assignments.get(0);
        boolean assigned = latestAssignment != null && latestAssignment.getStatus() != null && latestAssignment.getStatus() >= 1;

        String advisorName = "暂未确定";
        String topicName = "暂未确定";
        if (assigned) {
            advisorName = Optional.ofNullable(latestAssignment.getTeacherName()).orElse(advisorName);
            topicName = Optional.ofNullable(latestAssignment.getTopicName()).orElse(topicName);
        } else if (hasConfirmedSelection) {
            StudentSelection confirmed = selections.stream().filter(item -> Objects.equals(item.getStatus(), 1)).findFirst().orElse(null);
            if (confirmed != null) {
                advisorName = Optional.ofNullable(confirmed.getTeacherName()).orElse(advisorName);
                topicName = Optional.ofNullable(confirmed.getTopicName()).orElse(topicName);
            }
        } else if (student.getAdvisorId() != null) {
            SysUser advisor = userMapper.selectById(student.getAdvisorId());
            if (advisor != null) advisorName = advisor.getRealName();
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
        overview.put("advisorName", advisorName);
        overview.put("topicName", topicName);
        overview.put("doubleStatus", doubleStatusLabel(doubleApplication));
        overview.put("progress", calculateProgress(doubleApplication, selections, assigned));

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

    private String selectionStatusLabel(List<StudentSelection> selections) {
        if (selections.stream().anyMatch(item -> Objects.equals(item.getStatus(), 1))) return "已录取";
        if (selections.stream().anyMatch(item -> Objects.equals(item.getStatus(), 0))) return "待确认";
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
            default -> "第四阶段手动分配";
        };
    }

    private List<Map<String, Object>> buildStudentReminders(boolean canSelect, String selectionReason, boolean assigned,
            DoubleInnovationApplication doubleApplication, List<Map<String, Object>> timeline) {
        List<Map<String, Object>> reminders = new ArrayList<>();
        if (canSelect) reminders.add(reminder("warning", "当前选题阶段已开放，请尽快完成志愿填报", "去选题", "/selection/available"));
        else if ("submitted".equals(selectionReason) && !assigned) reminders.add(reminder("info", "你已提交志愿，请留意导师确认结果", "查看结果", "/selection/my"));
        else if ("closed".equals(selectionReason) && !assigned) reminders.add(reminder("warning", "当前选题窗口未开放或已关闭，请关注后续阶段安排", "查看进度", "/selection/my"));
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
        assignments.stream().limit(1).forEach(item -> activities.add(activity("导师分配结果：" + item.getTeacherName(), item.getUpdateTime())));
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

    @GetMapping("/stats")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN','STUDENT')")
    public R<Map<String, Object>> stats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalStudents", userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().like(SysUser::getRoleCodes, "STUDENT")));
        stats.put("totalTeachers", userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().like(SysUser::getRoleCodes, "TEACHER")));
        stats.put("totalQualifications", qualMapper.selectCount(
                new LambdaQueryWrapper<TeacherQualification>().eq(TeacherQualification::getStatus, 1)));
        stats.put("totalTopics", topicMapper.selectCount(
                new LambdaQueryWrapper<ProjectTopic>().eq(ProjectTopic::getStatus, 1)));
        stats.put("totalSelected", selectionMapper.selectCount(
                new LambdaQueryWrapper<StudentSelection>().eq(StudentSelection::getStatus, 1)));
        stats.put("totalAssigned", assignmentMapper.selectCount(
                new LambdaQueryWrapper<MentorAssignment>().in(MentorAssignment::getStatus, 1, 2, 3)));
        return R.ok(stats);
    }

    @GetMapping("/recent")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN','STUDENT')")
    public R<PageResult<StudentSelection>> recentSelections(@RequestParam(defaultValue = "1") long current,
                                                                @RequestParam(defaultValue = "10") long size) {
        // 控制页大小，避免看板接口被过大的请求拖慢。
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
     * 各课题选题人数（柱状图）
     */
    @GetMapping("/topic-selection")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN','STUDENT')")
    public R<List<Map<String, Object>>> topicSelection() {
        // 图表仅展示人数最多的 10 个课题，完整列表在详情接口中提供。
        return R.ok(topicSelectionRows().stream().limit(10).collect(Collectors.toList()));
    }

    /**
     * 全部课题选题人数，用于看板详情弹窗的搜索和排序。
     */
    @GetMapping("/topic-selection/detail")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN','STUDENT')")
    public R<List<Map<String, Object>>> topicSelectionDetail() {
        return R.ok(topicSelectionRows());
    }

    private List<Map<String, Object>> topicSelectionRows() {
        return selectionMapper.selectList(
                new LambdaQueryWrapper<StudentSelection>().eq(StudentSelection::getStatus, 1)
        ).stream().collect(Collectors.groupingBy(
                StudentSelection::getTopicName, Collectors.counting()
        )).entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                .thenComparing(Map.Entry.comparingByKey(Comparator.nullsLast(String::compareTo))))
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", e.getKey());
                    m.put("value", e.getValue().intValue());
                    return m;
                }).collect(Collectors.toList());
    }

    /**
     * 选题状态分布（饼图）
     */
    @GetMapping("/selection-status")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN','STUDENT')")
    public R<List<Map<String, Object>>> selectionStatus() {
        List<Map<String, Object>> result = new ArrayList<>();
        int pending = selectionMapper.selectCount(
                new LambdaQueryWrapper<StudentSelection>().eq(StudentSelection::getStatus, 0)).intValue();
        int confirmed = selectionMapper.selectCount(
                new LambdaQueryWrapper<StudentSelection>().eq(StudentSelection::getStatus, 1)).intValue();
        int rejected = selectionMapper.selectCount(
                new LambdaQueryWrapper<StudentSelection>().eq(StudentSelection::getStatus, 2)).intValue();
        result.add(Map.of("name", "待确认", "value", pending));
        result.add(Map.of("name", "已录取", "value", confirmed));
        result.add(Map.of("name", "未录取", "value", rejected));
        return R.ok(result);
    }

    /**
     * 课题类型分布（饼图）
     */
    @GetMapping("/topic-type")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN','STUDENT')")
    public R<List<Map<String, Object>>> topicType() {
        List<ProjectTopic> list = topicMapper.selectList(
                new LambdaQueryWrapper<ProjectTopic>().eq(ProjectTopic::getStatus, 1)
        );
        Map<String, Long> countMap = list.stream().collect(Collectors.groupingBy(
                ProjectTopic::getTopicType, Collectors.counting()
        ));
        return R.ok(countMap.entrySet().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", e.getKey());
            m.put("value", e.getValue().intValue());
            return m;
        }).collect(Collectors.toList()));
    }

    /**
     * 各系选题进度（分组柱状图）
     */
    @GetMapping("/dept-progress")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN','STUDENT')")
    public R<List<Map<String, Object>>> deptProgress() {
        LambdaQueryWrapper<Organization> orgWrapper = new LambdaQueryWrapper<>();
        orgWrapper.eq(Organization::getOrgType, "DEPT").eq(Organization::getStatus, 1);
        List<Organization> depts = orgMapper.selectList(orgWrapper);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Organization dept : depts) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", dept.getName());
            LambdaQueryWrapper<ProjectTopic> topicW = new LambdaQueryWrapper<>();
            topicW.eq(ProjectTopic::getDeptId, dept.getId()).eq(ProjectTopic::getStatus, 1);
            List<ProjectTopic> topics = topicMapper.selectList(topicW);
            List<Long> topicIds = topics.stream().map(ProjectTopic::getId).toList();
            int selected = 0;
            if (!topicIds.isEmpty()) {
                selected = selectionMapper.selectCount(
                        new LambdaQueryWrapper<StudentSelection>()
                                .in(StudentSelection::getTopicId, topicIds)
                                .eq(StudentSelection::getStatus, 1)).intValue();
            }
            int totalStudents = userMapper.selectCount(
                    new LambdaQueryWrapper<SysUser>()
                            .like(SysUser::getRoleCodes, "STUDENT")
                            .eq(SysUser::getOrgId, dept.getId())).intValue();
            m.put("selected", selected);
            m.put("unselected", Math.max(0, totalStudents - selected));
            result.add(m);
        }
        return R.ok(result);
    }
}
