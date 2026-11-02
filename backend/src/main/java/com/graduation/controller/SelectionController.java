package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.dto.SelectionDTO;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.StudentSelection;
import com.graduation.entity.SysUser;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import com.graduation.service.ProjectTopicService;
import com.graduation.service.SysUserService;
import com.graduation.service.StudentSelectionService;
import com.graduation.vo.StudentSelectionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/selection")
@RequiredArgsConstructor
public class SelectionController {

    private final StudentSelectionService selectionService;
    private final ProjectTopicService topicService;
    private final SysUserService sysUserService;

    @GetMapping("/my")
    @PreAuthorize("hasAnyAuthority('STUDENT','TEACHER')")
    public R<List<StudentSelection>> mySelections(Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        return R.ok(hasRole(user, "STUDENT")
                ? selectionService.getByStudentId(user.getId())
                : selectionService.getByTeacherId(user.getId()));
    }

    /**
     * 学生分页查询自己的选择记录
     */
    @GetMapping("/my-page")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<PageResult<StudentSelection>> mySelectionsPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String topicName,
            @RequestParam(required = false) String teacherName,
            @RequestParam(required = false) String majorName,
            @RequestParam(required = false) String selectionPhase,
            @RequestParam(required = false) Integer volunteerOrder,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "createTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortOrder,
            Authentication auth) {
        page = normalizePage(page);
        size = normalizeSize(size);
        SysUser user = sysUserService.getByUsername(auth.getName());
        PageResult<StudentSelection> result = selectionService.getByStudentIdPage(
                user.getId(), topicName, teacherName, majorName, selectionPhase,
                volunteerOrder, status, page, size, sortBy, sortOrder);
        return R.ok(result);
    }

    @GetMapping("/teacher/{teacherId}")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<List<StudentSelection>> byTeacher(@PathVariable Long teacherId, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        if (!user.getId().equals(teacherId)) {
            throw new AccessDeniedException("只能查询本人的选题记录");
        }
        return R.ok(selectionService.getByTeacherId(user.getId()));
    }

    @GetMapping("/topic/{topicId}")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<List<StudentSelection>> byTopic(@PathVariable Long topicId, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        ProjectTopic topic = topicService.getById(topicId);
        if (topic == null || !user.getId().equals(topic.getTeacherId())) {
            throw new AccessDeniedException("只能查询本人课题的选题记录");
        }
        return R.ok(selectionService.getByTopicId(topicId));
    }

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<PageResult<StudentSelection>> page(@RequestParam(defaultValue = "1") long current,
                                                 @RequestParam(defaultValue = "10") long size,
                                                 @RequestParam(required = false) String grade,
                                                 @RequestParam(required = false) String phase,
                                                 Authentication auth) {
        current = normalizePage(current);
        size = normalizeSize(size);
        SysUser currentUser = sysUserService.getByUsername(auth.getName());
        Page<StudentSelection> page = new Page<>(current, size);
        LambdaQueryWrapper<StudentSelection> wrapper = new LambdaQueryWrapper<>();
        wrapper.ne(StudentSelection::getStatus, 4);
        if (grade != null && !grade.isEmpty()) wrapper.eq(StudentSelection::getGrade, grade);
        if (phase != null && !phase.isEmpty()) wrapper.eq(StudentSelection::getSelectionPhase, phase);
        if (!hasRole(currentUser, "COLLEGE_ADMIN")) {
            wrapper.apply("EXISTS (SELECT 1 FROM organization major "
                    + "WHERE major.id = student_selection.major_id AND major.parent_id = {0})",
                    currentUser != null ? currentUser.getOrgId() : null);
        }
        wrapper.orderByDesc(StudentSelection::getId);
        Page<StudentSelection> result = selectionService.page(page, wrapper);
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), current, size));
    }

    @PostMapping("/submit")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<Void> submit(@RequestBody SelectionDTO dto, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        dto.setStudentId(user.getId());
        selectionService.submitSelection(user.getId(), dto);
        return R.ok();
    }

    /**
     * 获取学生当前阶段和选题权限
     */
    @GetMapping("/my-phase")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<Map<String, Object>> myPhase(Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        log.info("[MY-PHASE-START] userId={}, username={}, grade={}, isDoubleInnovation={}, advisorId={}",
                user.getId(), user.getUsername(), user.getGrade(), user.getIsDoubleInnovation(), user.getAdvisorId());

        String phase = selectionService.getCurrentPhase(user.getId());
        boolean canSelect = selectionService.canSelect(user.getId());
        String reason = selectionService.getCanSelectReason(user.getId());

        log.info("[MY-PHASE-RESULT] userId={}, phase={}, canSelect={}, reason={}", user.getId(), phase, canSelect, reason);

        Map<String, Object> result = new java.util.HashMap<>();
        result.put("phase", phase);
        result.put("canSelect", canSelect);
        result.put("reason", reason);
        if (!canSelect) {
            if ("submitted".equals(reason)) {
                result.put("tip", "您已完成志愿提交，当前不可再次选择");
            } else if ("closed".equals(reason)) {
                result.put("tip", "当前选题阶段已结束，暂无法选题");
            } else if ("not_started".equals(reason)) {
                result.put("tip", "当前选题阶段尚未开始，请关注开放时间");
            } else if ("access".equals(reason)) {
                result.put("tip", "您不符合该阶段的选题条件");
            } else {
                result.put("tip", "当前无法选题，请联系管理员");
            }
        } else {
            result.put("tip", "当前阶段：" + getPhaseLabel(phase));
        }
        return R.ok(result);
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SelectionController.class);

    private String getPhaseLabel(String phase) {
        switch (phase) {
            case "PHASE1": return "第一阶段（双创/有本科导师学生优先选题）";
            case "PHASE2": return "第二阶段（普通学生自主选题）";
            case "PHASE3": return "第三阶段（补选）";
            case "PHASE4": return "第四阶段（手动分配）";
            case "NO_PHASE": return "当前不在选题阶段";
            default: return "当前阶段未知";
        }
    }

    @GetMapping("/topics/available")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<ProjectTopic>> availableTopics(@RequestParam(required = false) String type,
                                                    @RequestParam(required = false) String keyword) {
        return R.ok(topicService.getAvailableTopics(type, keyword));
    }

    @GetMapping("/topics/available-page")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<PageResult<ProjectTopic>> availableTopicsPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String topicName,
            @RequestParam(required = false, name = "targetMajorName") String targetMajorName,
            @RequestParam(required = false) String topicType,
            @RequestParam(required = false) Integer isEnterprise,
            @RequestParam(required = false) String teacherName,
            Authentication auth) {
        page = normalizePage(page);
        size = normalizeSize(size);
        SysUser student = sysUserService.getByUsername(auth.getName());
        return R.ok(topicService.getAvailableTopicsPageForStudent(
                student, topicName, targetMajorName, topicType, isEnterprise, teacherName, page, size));
    }

    @GetMapping("/candidates")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<PageResult<StudentSelectionVO>> candidates(
            Authentication auth,
            @RequestParam(required = false) String studentName,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String topicName,
            @RequestParam(required = false) Integer isDoubleInnovation,
            @RequestParam(required = false) String selectionPhase,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(defaultValue = "createTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortOrder) {
        page = normalizePage(page);
        size = normalizeSize(size);
        SysUser user = sysUserService.getByUsername(auth.getName());
        PageResult<StudentSelectionVO> result = selectionService.getCandidatesByTeacherIdPage(
                user.getId(), studentName, studentNo, topicName, isDoubleInnovation, selectionPhase,
                page, size, sortBy, sortOrder);
        return R.ok(result);
    }

    @PutMapping("/confirm/{id}")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<Void> confirm(@PathVariable Long id, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        selectionService.confirmStudent(id, user.getId());
        return R.ok();
    }

    @PutMapping("/reject/{id}")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<Void> reject(@PathVariable Long id, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        selectionService.rejectStudent(id, user.getId());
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

    private int normalizePage(Integer page) {
        return page == null ? 1 : Math.max(page, 1);
    }

    private int normalizeSize(Integer size) {
        return size == null ? 10 : Math.min(Math.max(size, 1), 100);
    }

    private long normalizePage(long page) {
        return Math.max(page, 1L);
    }

    private long normalizeSize(long size) {
        return Math.min(Math.max(size, 1L), 100L);
    }
}
