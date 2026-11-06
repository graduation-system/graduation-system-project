package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.dto.BatchReviewDTO;
import com.graduation.dto.TopicDTO;
import com.graduation.entity.Organization;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.SysUser;
import com.graduation.entity.ProjectTopicMajorReview;
import com.graduation.mapper.ProjectTopicMajorReviewMapper;
import com.graduation.mapper.OrganizationMapper;
import org.springframework.beans.BeanUtils;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import com.graduation.service.ProjectTopicService;
import com.graduation.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/topic")
@RequiredArgsConstructor
public class TopicController {

    private final ProjectTopicService topicService;
    private final SysUserService sysUserService;
    private final ProjectTopicMajorReviewMapper topicMajorReviewMapper;
    private final OrganizationMapper organizationMapper;

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<PageResult<ProjectTopic>> page(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) Integer status,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(defaultValue = "createTime") String sortField,
                                             @RequestParam(defaultValue = "desc") String sortOrder, Authentication auth) {
        current = normalizePage(current);
        size = normalizeSize(size);
        SysUser currentUser = sysUserService.getByUsername(auth.getName());
        boolean collegeAdmin = hasRole(currentUser, "COLLEGE_ADMIN");
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        // 已撤销申请不进入审核列表，也不应再产生任何审核操作。
        wrapper.ne(ProjectTopic::getStatus, 3);
        String reviewScope = "SELECT 1 FROM project_topic_major_review r WHERE r.topic_id = project_topic.id"
                + (collegeAdmin ? "" : " AND r.department_id = " + currentUser.getOrgId())
                + (status == null ? "" : " AND r.status = " + status);
        wrapper.exists(reviewScope);
        if (keyword != null && !keyword.isEmpty()) wrapper.and(w -> w.like(ProjectTopic::getTopicName, keyword).or().like(ProjectTopic::getTopicCode, keyword));
        boolean ascending = "asc".equalsIgnoreCase(sortOrder);
        switch (sortField) { case "teacherName" -> wrapper.orderBy(true, ascending, ProjectTopic::getTeacherName); case "topicName" -> wrapper.orderBy(true, ascending, ProjectTopic::getTopicName); case "createTime" -> wrapper.orderBy(true, ascending, ProjectTopic::getCreateTime); default -> wrapper.orderByDesc(ProjectTopic::getCreateTime); }
        Page<ProjectTopic> result = topicService.page(new Page<>(current, size), wrapper);
        // 保留课题原始的全部面向专业，用于页面展示；reviewItems 只放当前登录系部可审核的专业。
        for (ProjectTopic topic : result.getRecords()) {
            java.util.List<ProjectTopicMajorReview> reviewItems = topicMajorReviewMapper.selectByTopicId(topic.getId()).stream()
                    .filter(review -> (collegeAdmin || java.util.Objects.equals(review.getDepartmentId(), currentUser.getOrgId()))
                            && (status == null || java.util.Objects.equals(review.getStatus(), status)))
                    .toList();
            topic.setReviewItems(reviewItems);
        }
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), current, size));
    }

    @GetMapping("/approved")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN','TEACHER')")
    public R<List<ProjectTopic>> approvedTopics(@RequestParam(required = false) String keyword) {
        // 复用 availableTopics 的缓存逻辑，因为 approved 和 available 都是 status=1
        return R.ok(topicService.getAvailableTopics(null, keyword));
    }

    @GetMapping("/available-page")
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

    @GetMapping("/approved-by-teacher")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<ProjectTopic>> approvedTopicsByTeacher(@RequestParam Long teacherId,
                                                          @RequestParam(required = false) String keyword,
                                                          @RequestParam(required = false) Long studentId,
                                                          Authentication auth) {
        SysUser currentUser = sysUserService.getByUsername(auth.getName());
        assertAdminCanAccessTeacher(teacherId, currentUser);
        if (studentId != null) {
            assertAdminCanAccessStudent(studentId, currentUser);
        }
        return R.ok(studentId == null
                ? topicService.getAvailableTopicsByTeacher(teacherId, keyword)
                : topicService.getAvailableTopicsByTeacherForStudent(teacherId, studentId, keyword));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<PageResult<ProjectTopic>> myTopics(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String topicName,
            @RequestParam(required = false) String targetMajorName,
            @RequestParam(required = false) String topicType,
            @RequestParam(required = false) Integer isEnterprise,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder,
            Authentication auth) {
        current = normalizePage(current);
        size = normalizeSize(size);
        SysUser user = sysUserService.getByUsername(auth.getName());
        Page<ProjectTopic> page = new Page<>(current, size);
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectTopic::getTeacherId, user.getId());
        
        // 查询条件
        if (topicName != null && !topicName.isEmpty()) {
            wrapper.like(ProjectTopic::getTopicName, topicName);
        }
        if (targetMajorName != null && !targetMajorName.isBlank()) {
            wrapper.like(ProjectTopic::getTargetMajorNames, targetMajorName.trim());
        }
        if (topicType != null && !topicType.isEmpty()) {
            wrapper.eq(ProjectTopic::getTopicType, topicType);
        }
        if (isEnterprise != null) {
            wrapper.eq(ProjectTopic::getIsEnterprise, isEnterprise);
        }
        
        // 排序
        if (sortField != null && sortOrder != null) {
            boolean ascending = "asc".equalsIgnoreCase(sortOrder);
            switch (sortField) {
                case "createTime" -> wrapper.orderBy(true, ascending, ProjectTopic::getCreateTime);
                case "reviewTime" -> wrapper.orderBy(true, ascending, ProjectTopic::getReviewTime);
                default -> wrapper.orderByDesc(ProjectTopic::getCreateTime);
            }
        } else {
            wrapper.orderByDesc(ProjectTopic::getCreateTime);
        }
        
        Page<ProjectTopic> result = topicService.page(page, wrapper);
        result.getRecords().forEach(topic -> topic.setReviewItems(topicMajorReviewMapper.selectByTopicId(topic.getId())));
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), current, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN','TEACHER')")
    public R<ProjectTopic> getById(@PathVariable Long id, Authentication auth) {
        ProjectTopic topic = topicService.getById(id);
        if (topic == null) {
            return R.ok(null);
        }

        SysUser currentUser = sysUserService.getByUsername(auth.getName());
        if (hasRole(currentUser, "COLLEGE_ADMIN")) {
            return R.ok(topic);
        }
        if (hasRole(currentUser, "DEPT_ADMIN")
                && topicMajorReviewMapper.selectByTopicId(id).stream()
                .anyMatch(review -> java.util.Objects.equals(review.getDepartmentId(), currentUser.getOrgId()))) {
            topic.setReviewItems(topicMajorReviewMapper.selectByTopicId(id).stream()
                    .filter(review -> java.util.Objects.equals(review.getDepartmentId(), currentUser.getOrgId()))
                    .toList());
            return R.ok(topic);
        }
        if (hasRole(currentUser, "TEACHER")
                && java.util.Objects.equals(topic.getTeacherId(), currentUser.getId())) {
            return R.ok(topic);
        }
        throw new org.springframework.security.access.AccessDeniedException("无权访问该课题");
    }

    @PostMapping("/submit")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<Void> submit(@RequestBody TopicDTO dto, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        topicService.submitTopic(dto, user.getId());
        return R.ok();
    }

    @PostMapping("/review/{id}/{status}")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<Void> review(@PathVariable Long id, @PathVariable Integer status,
                           @RequestParam(required = false) String reason,
                           @RequestParam(required = false) String rejectAttachmentPath, @RequestParam Long majorId, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        topicService.reviewTopic(id, majorId, status, reason, rejectAttachmentPath, user.getId());
        return R.ok();
    }

    /**
     * 批量课题审核：逐条复用单条审核 Service（每条各自独立事务），单条失败不影响其余记录。
     * 不改写原有审核逻辑，行锁、权限校验、缓存清理、汇总状态刷新等仍由原 Service 全权处理。
     */
    @PostMapping("/batch-review")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<Map<String, Object>> batchReview(@RequestBody BatchReviewDTO dto, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        if (dto.getStatus() == null || (dto.getStatus() != 1 && dto.getStatus() != 2)) {
            throw new RuntimeException("审核状态不正确");
        }
        List<BatchReviewDTO.Item> items = dto.getItems();
        if (items == null || items.isEmpty()) {
            throw new RuntimeException("请至少选择一条待审核记录");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int total = 0, success = 0, failed = 0;
        for (BatchReviewDTO.Item item : items) {
            if (item == null || item.getId() == null || item.getMajorId() == null) {
                failed++;
                errors.add("存在缺少 id 或 majorId 的审核项");
                continue;
            }
            if (!seen.add(item.getId() + ":" + item.getMajorId())) {
                continue;
            }
            total++;
            try {
                topicService.reviewTopic(item.getId(), item.getMajorId(), dto.getStatus(),
                        dto.getReason(), dto.getRejectAttachmentPath(), user.getId());
                success++;
            } catch (Exception e) {
                failed++;
                String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                errors.add("课题 " + item.getId() + " / 专业 " + item.getMajorId() + "：" + msg);
            }
        }
        result.put("total", total);
        result.put("success", success);
        result.put("failed", failed);
        result.put("errors", errors);
        return R.ok(result);
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<Void> withdrawTopic(@PathVariable Long id, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        topicService.withdrawTopic(id, user.getId());
        return R.ok();
    }

    private void assertAdminCanAccessTeacher(Long teacherId, SysUser admin) {
        if (hasRole(admin, "COLLEGE_ADMIN")) {
            return;
        }
        SysUser teacher = sysUserService.getById(teacherId);
        if (!hasRole(admin, "DEPT_ADMIN") || teacher == null || !hasRole(teacher, "TEACHER")) {
            throw new org.springframework.security.access.AccessDeniedException("教师不存在或无权访问");
        }
        com.graduation.entity.Organization teacherOrg = organizationMapper.selectById(teacher.getOrgId());
        if (admin.getOrgId() == null || teacherOrg == null
                || !(admin.getOrgId().equals(teacher.getOrgId())
                || admin.getOrgId().equals(teacherOrg.getParentId()))) {
            throw new org.springframework.security.access.AccessDeniedException("无权访问其他系的教师课题");
        }
    }

    private void assertAdminCanAccessStudent(Long studentId, SysUser admin) {
        SysUser student = sysUserService.getById(studentId);
        if (student == null || !Integer.valueOf(1).equals(student.getStatus())
                || !hasRole(student, "STUDENT")) {
            throw new org.springframework.security.access.AccessDeniedException("Student does not exist or is not accessible");
        }
        if (hasRole(admin, "COLLEGE_ADMIN")) {
            return;
        }
        Organization studentMajor = organizationMapper.selectById(student.getOrgId());
        if (admin.getOrgId() == null || studentMajor == null
                || !admin.getOrgId().equals(studentMajor.getParentId())) {
            throw new org.springframework.security.access.AccessDeniedException("Student is outside the department scope");
        }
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
