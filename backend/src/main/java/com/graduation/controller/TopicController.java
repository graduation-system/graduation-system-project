package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.dto.TopicDTO;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.SysUser;
import com.graduation.entity.ProjectTopicMajorReview;
import com.graduation.mapper.ProjectTopicMajorReviewMapper;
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

@RestController
@RequestMapping("/topic")
@RequiredArgsConstructor
public class TopicController {

    private final ProjectTopicService topicService;
    private final SysUserService sysUserService;
    private final ProjectTopicMajorReviewMapper topicMajorReviewMapper;

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<PageResult<ProjectTopic>> page(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) Integer status,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(defaultValue = "createTime") String sortField,
                                             @RequestParam(defaultValue = "desc") String sortOrder, Authentication auth) {
        SysUser currentUser = sysUserService.getByUsername(auth.getName());
        boolean collegeAdmin = currentUser.getRoleCodes() != null && currentUser.getRoleCodes().contains("COLLEGE_ADMIN");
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
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN','TEACHER','STUDENT')")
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
        SysUser student = sysUserService.getByUsername(auth.getName());
        return R.ok(topicService.getAvailableTopicsPageForStudent(
                student, topicName, targetMajorName, topicType, isEnterprise, teacherName, page, size));
    }

    @GetMapping("/approved-by-teacher")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<ProjectTopic>> approvedTopicsByTeacher(@RequestParam Long teacherId,
                                                          @RequestParam(required = false) String keyword) {
        return R.ok(topicService.getAvailableTopicsByTeacher(teacherId, keyword));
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
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN','TEACHER','STUDENT')")
    public R<ProjectTopic> getById(@PathVariable Long id) {
        return R.ok(topicService.getById(id));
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

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<Void> withdrawTopic(@PathVariable Long id, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        topicService.withdrawTopic(id, user.getId());
        return R.ok();
    }
}
