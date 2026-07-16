package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.graduation.entity.*;
import com.graduation.mapper.*;
import com.graduation.result.R;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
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
    public R<List<StudentSelection>> recentSelections() {
        LambdaQueryWrapper<StudentSelection> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(StudentSelection::getId, StudentSelection::getStudentId,
                       StudentSelection::getStudentName, StudentSelection::getStudentNo,
                       StudentSelection::getGrade, StudentSelection::getMajorId,
                       StudentSelection::getMajorName, StudentSelection::getTopicId,
                       StudentSelection::getTopicName, StudentSelection::getTeacherId,
                       StudentSelection::getTeacherName, StudentSelection::getVolunteerOrder,
                       StudentSelection::getSelectionPhase, StudentSelection::getStatus,
                       StudentSelection::getCreateTime, StudentSelection::getUpdateTime);
        wrapper.orderByDesc(StudentSelection::getId);
        wrapper.last("LIMIT 10");
        return R.ok(selectionMapper.selectList(wrapper));
    }

    /**
     * 各课题选题人数（柱状图）
     */
    @GetMapping("/topic-selection")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN','STUDENT')")
    public R<List<Map<String, Object>>> topicSelection() {
        // 用原生SQL避免ONLY_FULL_GROUP_BY问题
        List<Map<String, Object>> rows = selectionMapper.selectList(
                new LambdaQueryWrapper<StudentSelection>().eq(StudentSelection::getStatus, 1)
        ).stream().collect(Collectors.groupingBy(
                StudentSelection::getTopicName, Collectors.counting()
        )).entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10).map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", e.getKey());
                    m.put("value", e.getValue().intValue());
                    return m;
                }).collect(Collectors.toList());
        return R.ok(rows);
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
