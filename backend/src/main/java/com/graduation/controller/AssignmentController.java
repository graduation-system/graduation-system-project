package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.graduation.entity.MentorAssignment;
import com.graduation.result.R;
import com.graduation.service.MentorAssignmentService;
import com.graduation.service.StudentSelectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/assignment")
@RequiredArgsConstructor
public class AssignmentController {

    private final MentorAssignmentService assignmentService;
    private final StudentSelectionService selectionService;

    @GetMapping("/my")
    @PreAuthorize("hasAnyAuthority('STUDENT','TEACHER')")
    public R<List<MentorAssignment>> myAssignments(@RequestParam(required = false) String roleType) {
        // roleType: STUDENT or TEACHER
        return R.ok(assignmentService.list());
    }

    @GetMapping("/teacher/{teacherId}")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<List<MentorAssignment>> byTeacher(@PathVariable Long teacherId) {
        return R.ok(assignmentService.getByTeacherId(teacherId));
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<List<MentorAssignment>> byStudent(@PathVariable Long studentId) {
        return R.ok(assignmentService.getByStudentId(studentId));
    }

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN','STUDENT')")
    public R<List<Map<String, Object>>> page(@RequestParam(required = false) String grade,
                                             @RequestParam(required = false) String phase) {
        LambdaQueryWrapper<MentorAssignment> wrapper = new LambdaQueryWrapper<>();
        if (grade != null && !grade.isEmpty()) wrapper.eq(MentorAssignment::getGrade, grade);
        if (phase != null && !phase.isEmpty()) wrapper.eq(MentorAssignment::getAssignmentPhase, phase);
        wrapper.orderByDesc(MentorAssignment::getId);
        List<MentorAssignment> list = assignmentService.list(wrapper);

        // 每条记录增加 currentPhase（实时判断）
        return R.ok(list.stream().map(a -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", a.getId());
            map.put("studentId", a.getStudentId());
            map.put("studentName", a.getStudentName());
            map.put("studentNo", a.getStudentNo());
            map.put("grade", a.getGrade());
            map.put("topicId", a.getTopicId());
            map.put("topicName", a.getTopicName());
            map.put("teacherId", a.getTeacherId());
            map.put("teacherName", a.getTeacherName());
            map.put("assignmentPhase", a.getAssignmentPhase());
            map.put("assignMethod", a.getAssignMethod());
            map.put("status", a.getStatus());
            map.put("isPublicized", a.getIsPublicized());
            map.put("createTime", a.getCreateTime());
            map.put("currentPhase", selectionService.getCurrentPhase(a.getStudentId()));
            return map;
        }).toList());
    }

    @PostMapping("/auto-assign")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<Void> autoAssign() {
        assignmentService.autoAssign();
        return R.ok();
    }

    @PostMapping("/manual")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<Void> manualAssign(@RequestParam Long studentId,
                                 @RequestParam Long topicId,
                                 @RequestParam Long teacherId,
                                 @RequestParam(defaultValue = "PHASE4") String phase) {
        assignmentService.manualAssign(studentId, topicId, teacherId, phase);
        return R.ok();
    }

    @PostMapping("/publicize")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> publicize() {
        LambdaQueryWrapper<MentorAssignment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MentorAssignment::getStatus, 1);
        List<MentorAssignment> list = assignmentService.list(wrapper);
        for (MentorAssignment a : list) {
            a.setStatus(2);
            a.setIsPublicized(1);
        }
        assignmentService.updateBatchById(list);
        return R.ok();
    }
}
