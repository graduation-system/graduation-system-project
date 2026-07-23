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
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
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
        String downloadUrl = "/qualification/download/" + newFilename;
        return R.ok(downloadUrl);
    }

    @GetMapping("/download/{filename}")
    public void download(@PathVariable String filename, jakarta.servlet.http.HttpServletRequest httpRequest, jakarta.servlet.http.HttpServletResponse response) throws IOException {
        log.info("[DOWNLOAD] 收到下载请求");
        log.info("[DOWNLOAD] 请求URL: {}", httpRequest.getRequestURL().toString());
        log.info("[DOWNLOAD] contextPath: {}", httpRequest.getContextPath());
        log.info("[DOWNLOAD] servletPath: {}", httpRequest.getServletPath());
        log.info("[DOWNLOAD] pathInfo: {}", httpRequest.getPathInfo());
        log.info("[DOWNLOAD] 提取的filename: {}", filename);

        String uploadDir = "uploads/attachments";
        log.info("[DOWNLOAD] 使用 uploads/attachments: {}", Paths.get(uploadDir).toAbsolutePath());
        Path filePath = Paths.get(uploadDir, filename);
        log.info("[DOWNLOAD] 完整文件路径: {}", filePath.toAbsolutePath());
        log.info("[DOWNLOAD] 文件是否存在: {}", Files.exists(filePath));

        if (!Files.exists(filePath)) {
            // 也试试 Catalina home 的路径
            String catalinaHome = System.getProperty("catalina.home", "");
            if (catalinaHome != null && !catalinaHome.isEmpty()) {
                Path catalinaPath = Paths.get(catalinaHome, "uploads", "attachments", filename);
                log.info("[DOWNLOAD] Catalina 尝试路径: {}, 存在: {}", catalinaPath.toAbsolutePath(), Files.exists(catalinaPath));
                if (Files.exists(catalinaPath)) {
                    filePath = catalinaPath;
                } else {
                    response.sendError(404, "文件不存在: " + filename);
                    return;
                }
            } else {
                response.sendError(404, "文件不存在: " + filename);
                return;
            }
        }
        String contentType = getContentType(filename);
        response.setContentType(contentType);
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        Files.copy(filePath, response.getOutputStream());
        response.getOutputStream().flush();
    }

    @GetMapping("/preview/{filename}")
    public void preview(@PathVariable String filename, jakarta.servlet.http.HttpServletRequest httpRequest, jakarta.servlet.http.HttpServletResponse response) throws IOException {
        log.info("[PREVIEW] filename: {}, 请求URL: {}", filename, httpRequest.getRequestURL().toString());

        String uploadDir = "uploads/attachments";
        log.info("[PREVIEW] 使用 uploads/attachments: {}", Paths.get(uploadDir).toAbsolutePath());
        Path filePath = Paths.get(uploadDir, filename);
        log.info("[PREVIEW] 文件路径: {}, 存在: {}", filePath.toAbsolutePath(), Files.exists(filePath));

        if (!Files.exists(filePath)) {
            String catalinaHome = System.getProperty("catalina.home", "");
            if (catalinaHome != null && !catalinaHome.isEmpty()) {
                Path catalinaPath = Paths.get(catalinaHome, "uploads", "attachments", filename);
                log.info("[PREVIEW] Catalina 尝试路径: {}, 存在: {}", catalinaPath.toAbsolutePath(), Files.exists(catalinaPath));
                if (Files.exists(catalinaPath)) {
                    filePath = catalinaPath;
                } else {
                    response.sendError(404, "文件不存在: " + filename);
                    return;
                }
            } else {
                response.sendError(404, "文件不存在: " + filename);
                return;
            }
        }
        String contentType = getContentType(filename);
        response.setContentType(contentType);
        response.setHeader("Content-Disposition", "inline; filename=\"" + filename + "\"");
        Files.copy(filePath, response.getOutputStream());
        response.getOutputStream().flush();
    }

    private String getContentType(String filename) {
        String lowerName = filename.toLowerCase();
        if (lowerName.endsWith(".pdf")) return "application/pdf";
        if (lowerName.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (lowerName.endsWith(".doc")) return "application/msword";
        if (lowerName.endsWith(".xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (lowerName.endsWith(".xls")) return "application/vnd.ms-excel";
        if (lowerName.endsWith(".pptx")) return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
        if (lowerName.endsWith(".ppt")) return "application/vnd.ms-powerpoint";
        if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) return "image/jpeg";
        if (lowerName.endsWith(".png")) return "image/png";
        if (lowerName.endsWith(".gif")) return "image/gif";
        if (lowerName.endsWith(".bmp")) return "image/bmp";
        if (lowerName.endsWith(".txt")) return "text/plain;charset=UTF-8";
        if (lowerName.endsWith(".md")) return "text/markdown;charset=UTF-8";
        if (lowerName.endsWith(".html") || lowerName.endsWith(".htm")) return "text/html;charset=UTF-8";
        if (lowerName.endsWith(".json")) return "application/json;charset=UTF-8";
        if (lowerName.endsWith(".xml")) return "text/xml;charset=UTF-8";
        return "application/octet-stream";
    }
}
