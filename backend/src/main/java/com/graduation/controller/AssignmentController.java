package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.graduation.entity.MentorAssignment;
import com.graduation.entity.SysUser;
import com.graduation.mapper.MentorAssignmentMapper;
import com.graduation.mapper.OrganizationMapper;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import com.graduation.service.MentorAssignmentService;
import com.graduation.service.SysUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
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
    private final MentorAssignmentMapper assignmentMapper;
    private final OrganizationMapper organizationMapper;
    private final SysUserService sysUserService;

    @GetMapping("/my")
    @PreAuthorize("hasAnyAuthority('STUDENT','TEACHER')")
    public R<List<MentorAssignment>> myAssignments(@RequestParam(required = false) String roleType,
                                                    Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        String effectiveRole = roleType == null || roleType.isBlank()
                ? (hasRole(user, "STUDENT") ? "STUDENT" : "TEACHER")
                : roleType.trim().toUpperCase();
        if (!hasRole(user, effectiveRole)) {
            throw new AccessDeniedException("无权查询该角色的分配记录");
        }
        return R.ok("STUDENT".equals(effectiveRole)
                ? assignmentService.getByStudentId(user.getId())
                : assignmentService.getByTeacherId(user.getId()));
    }

    @GetMapping("/teacher/{teacherId}")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<List<MentorAssignment>> byTeacher(@PathVariable Long teacherId, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        if (!user.getId().equals(teacherId)) {
            throw new AccessDeniedException("只能查询本人的教师分配记录");
        }
        return R.ok(assignmentService.getByTeacherId(user.getId()));
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<List<MentorAssignment>> byStudent(@PathVariable Long studentId, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        if (!user.getId().equals(studentId)) {
            throw new AccessDeniedException("只能查询本人的学生分配记录");
        }
        return R.ok(assignmentService.getByStudentId(user.getId()));
    }

    @GetMapping("/teacher-capacity")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<Map<String, Integer>> teacherCapacity(@RequestParam Long teacherId, Authentication auth) {
        assertAdminCanAccessTeacher(teacherId, auth);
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
                                                   @RequestParam(required = false) String targetMajorName,
                                                   Authentication auth) {
        current = normalizePage(current);
        size = normalizeSize(size);
        SysUser currentUser = sysUserService.getByUsername(auth.getName());
        boolean collegeAdmin = hasRole(currentUser, "COLLEGE_ADMIN");
        Long departmentId = collegeAdmin ? null : currentUser.getOrgId();
        long offset = (current - 1) * size;
        long total = assignmentMapper.countAssignmentPage(grade, phase, status, studentName, studentNo, teacherName,
                startTime, endTime, className, topicName, targetMajorName, null, departmentId, collegeAdmin);
        List<Map<String, Object>> pageRecords = assignmentMapper.selectAssignmentPage(grade, phase, status, studentName,
                studentNo, teacherName, startTime, endTime, sortField, sortOrder, className, topicName,
                targetMajorName, null, departmentId, collegeAdmin, offset, (int) size);

        log.info("[ASSIGN_PAGE] current={}, size={}, grade='{}', phase='{}', name='{}', no='{}', total={}, records.size()={}",
                current, size, grade, phase, studentName, studentNo, total, pageRecords.size());

        List<Map<String, Object>> records = pageRecords.stream()
                .<Map<String, Object>>map(row -> new LinkedHashMap<>(row))
                .toList();

        return R.ok(new PageResult<>(total, records, current, size));
    }

    /**
     * 学生端查看自己的分配列表
     */
    @GetMapping("/student-page")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    @Cacheable(value = "assignmentStudentPage", key = "new org.springframework.cache.interceptor.SimpleKey(#root.args[13].name, #current, #size, #grade, #phase, #status, #studentName, #studentNo, #className, #topicName, #targetMajorName, #teacherName, #sortField, #sortOrder)")
    public R<PageResult<Map<String, Object>>> studentPage(@RequestParam(defaultValue = "1") long current,
                                                           @RequestParam(defaultValue = "10") long size,
                                                           @RequestParam(required = false) String grade,
                                                           @RequestParam(required = false) String phase,
                                                           @RequestParam(required = false) Integer status,
                                                           @RequestParam(required = false) String studentName,
                                                           @RequestParam(required = false) String studentNo,
                                                           @RequestParam(required = false) String className,
                                                           @RequestParam(required = false) String topicName,
                                                           @RequestParam(required = false) String targetMajorName,
                                                           @RequestParam(required = false) String teacherName,
                                                           @RequestParam(defaultValue = "createTime") String sortField,
                                                           @RequestParam(defaultValue = "desc") String sortOrder,
                                                           Authentication auth) {
        current = normalizePage(current);
        size = normalizeSize(size);
        SysUser student = sysUserService.getByUsername(auth.getName());
        Long studentId = student.getId();
        long offset = (current - 1) * size;
        long total = assignmentMapper.countAssignmentPage(grade, phase, status, studentName, studentNo, teacherName,
                null, null, className, topicName, targetMajorName, studentId, null, false);
        List<Map<String, Object>> pageRecords = assignmentMapper.selectAssignmentPage(grade, phase, status, studentName,
                studentNo, teacherName, null, null, sortField, sortOrder, className, topicName, targetMajorName,
                studentId, null, false, offset, (int) size);

        List<Map<String, Object>> records = pageRecords.stream().map(row -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.putAll(row);
            return map;
        }).toList();

        return R.ok(new PageResult<>(total, records, current, size));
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

    private boolean hasRole(SysUser user, String role) {
        if (user == null || user.getRoleCodes() == null) {
            return false;
        }
        return java.util.Arrays.stream(user.getRoleCodes().split(","))
                .map(String::trim)
                .anyMatch(role::equals);
    }

    private long normalizePage(long page) {
        return Math.max(page, 1L);
    }

    private long normalizeSize(long size) {
        return Math.min(Math.max(size, 1L), 100L);
    }

    private void assertAdminCanAccessTeacher(Long teacherId, Authentication auth) {
        SysUser admin = sysUserService.getByUsername(auth.getName());
        if (hasRole(admin, "COLLEGE_ADMIN")) {
            return;
        }
        SysUser teacher = sysUserService.getById(teacherId);
        if (teacher == null || !hasRole(teacher, "TEACHER")) {
            throw new AccessDeniedException("教师不存在或无权访问");
        }
        com.graduation.entity.Organization teacherOrg = organizationMapper.selectById(teacher.getOrgId());
        if (admin.getOrgId() == null || teacherOrg == null
                || !(admin.getOrgId().equals(teacher.getOrgId())
                || admin.getOrgId().equals(teacherOrg.getParentId()))) {
            throw new AccessDeniedException("无权访问其他系的教师数据");
        }
    }
}
