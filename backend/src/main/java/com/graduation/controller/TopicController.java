package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.dto.TopicDTO;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.SysUser;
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

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<PageResult<ProjectTopic>> page(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) Integer status,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(defaultValue = "createTime") String sortField,
                                             @RequestParam(defaultValue = "desc") String sortOrder) {
        Page<ProjectTopic> page = new Page<>(current, size);
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(ProjectTopic::getStatus, status);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(ProjectTopic::getTopicName, keyword).or().like(ProjectTopic::getTopicCode, keyword));
        }
        boolean ascending = "asc".equalsIgnoreCase(sortOrder);
        switch (sortField) {
            case "teacherName" -> wrapper.orderBy(true, ascending, ProjectTopic::getTeacherName);
            case "topicName" -> wrapper.orderBy(true, ascending, ProjectTopic::getTopicName);
            case "createTime" -> wrapper.orderBy(true, ascending, ProjectTopic::getCreateTime);
            default -> wrapper.orderByDesc(ProjectTopic::getCreateTime);
        }
        Page<ProjectTopic> result = topicService.page(page, wrapper);
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), current, size));
    }

    @GetMapping("/approved")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN','TEACHER','STUDENT')")
    public R<List<ProjectTopic>> approvedTopics(@RequestParam(required = false) String keyword) {
        // 复用 availableTopics 的缓存逻辑，因为 approved 和 available 都是 status=1
        return R.ok(topicService.getAvailableTopics(null, keyword));
    }

    @GetMapping("/approved-by-teacher")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<ProjectTopic>> approvedTopicsByTeacher(@RequestParam Long teacherId,
                                                          @RequestParam(required = false) String keyword) {
        return R.ok(topicService.getAvailableTopicsByTeacher(teacherId, keyword));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<List<ProjectTopic>> myTopics(Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        return R.ok(topicService.getByTeacherId(user.getId()));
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
                           @RequestParam(required = false) String rejectAttachmentPath, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        topicService.reviewTopic(id, status, reason, rejectAttachmentPath, user.getId());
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
