package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.dto.QualificationDTO;
import com.graduation.entity.SysUser;
import com.graduation.entity.TeacherQualification;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import com.graduation.service.SysUserService;
import com.graduation.service.TeacherQualificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import java.util.List;

@RestController
@RequestMapping("/qualification")
@RequiredArgsConstructor
public class QualificationController {

    private final TeacherQualificationService qualificationService;
    private final SysUserService sysUserService;

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<PageResult<TeacherQualification>> page(@RequestParam(defaultValue = "1") long current,
                                                     @RequestParam(defaultValue = "10") long size,
                                                     @RequestParam(required = false) Integer status,
                                                     @RequestParam(required = false) Long majorId) {
        Page<TeacherQualification> page = new Page<>(current, size);
        LambdaQueryWrapper<TeacherQualification> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(TeacherQualification::getStatus, status);
        if (majorId != null) wrapper.eq(TeacherQualification::getMajorId, majorId);
        wrapper.orderByDesc(TeacherQualification::getCreateTime);
        Page<TeacherQualification> result = qualificationService.page(page, wrapper);
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), current, size));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<List<TeacherQualification>> myQualifications(Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        return R.ok(qualificationService.getByTeacherId(user.getId()));
    }

    @PostMapping("/submit")
    @PreAuthorize("hasAnyAuthority('TEACHER')")
    public R<Void> submit(@RequestBody QualificationDTO dto, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        qualificationService.submitQualification(dto, user.getId());
        return R.ok();
    }

    @PostMapping("/review/{id}/{status}")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<Void> review(@PathVariable Long id, @PathVariable Integer status,
                           @RequestParam(required = false) String reason, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        qualificationService.review(id, status, reason, user.getId());
        return R.ok();
    }

    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN','TEACHER')")
    public R<List<TeacherQualification>> list(@RequestParam(required = false) Long majorId) {
        LambdaQueryWrapper<TeacherQualification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeacherQualification::getStatus, 1);
        if (majorId != null) wrapper.eq(TeacherQualification::getMajorId, majorId);
        wrapper.orderByDesc(TeacherQualification::getCreateTime);
        return R.ok(qualificationService.list(wrapper));
    }

    @PostMapping("/upload-attachment")
    public R<String> uploadAttachment(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return R.fail("文件不能为空");
        }
        String originalFilename = file.getOriginalFilename();
        String ext = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String newFilename = UUID.randomUUID().toString().replace("-", "") + ext;
        String uploadDir = System.getProperty("catalina.home") != null
                ? System.getProperty("catalina.home") + "/uploads/attachments"
                : "uploads/attachments";
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }
        Path filePath = uploadPath.resolve(newFilename);
        Files.copy(file.getInputStream(), filePath);
        String fileUrl = "/api/qualification/download/" + newFilename;
        return R.ok(fileUrl);
    }

    @GetMapping("/download/{filename}")
    public void download(@PathVariable String filename, jakarta.servlet.http.HttpServletResponse response) throws IOException {
        String uploadDir = System.getProperty("catalina.home") != null
                ? System.getProperty("catalina.home") + "/uploads/attachments"
                : "uploads/attachments";
        Path filePath = Paths.get(uploadDir, filename);
        if (!Files.exists(filePath)) {
            response.sendError(404, "文件不存在");
            return;
        }
        String contentType = "application/octet-stream";
        if (filename.endsWith(".pdf")) contentType = "application/pdf";
        else if (filename.endsWith(".doc") || filename.endsWith(".docx")) contentType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        response.setContentType(contentType);
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        Files.copy(filePath, response.getOutputStream());
        response.getOutputStream().flush();
    }
}
