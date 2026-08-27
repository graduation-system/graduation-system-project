package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.graduation.entity.MentorAssignment;
import com.graduation.entity.SysUser;
import com.graduation.mapper.MentorAssignmentMapper;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import com.graduation.service.MentorAssignmentService;
import com.graduation.service.StudentSelectionService;
import com.graduation.service.SysUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/assignment")
@RequiredArgsConstructor
public class AssignmentController {

    private static final int MAX_STUDENTS_PER_TEACHER = 8;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AssignmentController.class);

    private final MentorAssignmentService assignmentService;
    private final StudentSelectionService selectionService;
    private final MentorAssignmentMapper assignmentMapper;
    private final SysUserService sysUserService;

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

    @GetMapping("/teacher-capacity")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<Map<String, Integer>> teacherCapacity(@RequestParam Long teacherId) {
        int assignedCount = assignmentMapper.countByTeacherId(teacherId);
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("assignedCount", assignedCount);
        result.put("maximum", MAX_STUDENTS_PER_TEACHER);
        result.put("remaining", Math.max(0, MAX_STUDENTS_PER_TEACHER - assignedCount));
        return R.ok(result);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long current,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) String grade,
                                                   @RequestParam(required = false) String phase,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) String studentName,
                                                   @RequestParam(required = false) String studentNo,
                                                   @RequestParam(required = false) String teacherName,
                                                   @RequestParam(required = false) String startTime,
                                                   @RequestParam(required = false) String endTime,
                                                   @RequestParam(defaultValue = "createTime") String sortField,
                                                   @RequestParam(defaultValue = "desc") String sortOrder,
                                                   @RequestParam(required = false) String className,
                                                   @RequestParam(required = false) String topicName,
                                                   @RequestParam(required = false) String primaryTargetMajorName) {
        List<Map<String, Object>> allRecords = assignmentMapper.selectAssignmentPage(grade, phase, status, studentName, studentNo, teacherName, startTime, endTime, sortField, sortOrder, className, topicName, primaryTargetMajorName);

        log.info("[ASSIGN_PAGE] current={}, size={}, grade='{}', phase='{}', name='{}', no='{}', allRecords.size()={}",
                current, size, grade, phase, studentName, studentNo, allRecords.size());

        long total = allRecords.size();
        int fromIndex = (int) ((current - 1) * size);
        int toIndex = Math.min(fromIndex + (int) size, (int) total);

        log.info("[ASSIGN_PAGE] fromIndex={}, toIndex={}, will return {} records", fromIndex, toIndex, toIndex - fromIndex);

        if (fromIndex >= total) {
            log.info("[ASSIGN_PAGE] Warning: fromIndex({}) >= total({}), returning empty", fromIndex, total);
            return R.ok(new PageResult<>(total, List.of(), current, size));
        }

        List<Map<String, Object>> pageRecords = allRecords.subList(fromIndex, toIndex);

        List<Map<String, Object>> records = pageRecords.stream().map(row -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.putAll(row);
            Long sid = (Long) row.get("studentId");
            if (sid != null) {
                try {
                    map.put("currentPhase", selectionService.getCurrentPhase(sid));
                } catch (Exception e) {
                    map.put("currentPhase", "N/A");
                }
            }
            return map;
        }).toList();

        return R.ok(new PageResult<>(total, records, current, size));
    }

    /**
     * 学生端查看分配列表（不含 currentPhase，避免循环查数据库）
     */
    @GetMapping("/student-page")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    @Cacheable(value = "assignmentStudentPage", key = "new org.springframework.cache.interceptor.SimpleKey(#current, #size, #grade, #phase, #status, #studentName, #studentNo, #className, #topicName, #primaryTargetMajorName, #teacherName, #sortField, #sortOrder)")
    public R<PageResult<Map<String, Object>>> studentPage(@RequestParam(defaultValue = "1") long current,
                                                           @RequestParam(defaultValue = "10") long size,
                                                           @RequestParam(required = false) String grade,
                                                           @RequestParam(required = false) String phase,
                                                           @RequestParam(required = false) Integer status,
                                                           @RequestParam(required = false) String studentName,
                                                           @RequestParam(required = false) String studentNo,
                                                           @RequestParam(required = false) String className,
                                                           @RequestParam(required = false) String topicName,
                                                           @RequestParam(required = false) String primaryTargetMajorName,
                                                           @RequestParam(required = false) String teacherName,
                                                           @RequestParam(defaultValue = "createTime") String sortField,
                                                           @RequestParam(defaultValue = "desc") String sortOrder) {
        List<Map<String, Object>> allRecords = assignmentMapper.selectAssignmentPage(grade, phase, status, studentName, studentNo, teacherName, null, null, sortField, sortOrder, className, topicName, primaryTargetMajorName);

        long total = allRecords.size();
        int fromIndex = (int) ((current - 1) * size);
        int toIndex = Math.min(fromIndex + (int) size, (int) total);

        if (fromIndex >= total) {
            return R.ok(new PageResult<>(total, List.of(), current, size));
        }

        List<Map<String, Object>> records = allRecords.subList(fromIndex, toIndex).stream().map(row -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.putAll(row);
            return map;
        }).toList();

        return R.ok(new PageResult<>(total, records, current, size));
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
                                 @RequestParam(required = false) Long oldTopicId,
                                 @RequestParam Long topicId,
                                 @RequestParam Long teacherId,
                                 @RequestParam(defaultValue = "PHASE4") String phase,
                                 @RequestParam String adjustReason,
                                 Authentication auth) {
        SysUser operator = sysUserService.getByUsername(auth.getName());
        assignmentService.manualAssign(studentId, oldTopicId, topicId, teacherId, phase, adjustReason,
                operator != null ? operator.getId() : 0L,
                operator != null ? operator.getRealName() : auth.getName());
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
        assignmentService.publicizeBatch(list);
        return R.ok();
    }
}
