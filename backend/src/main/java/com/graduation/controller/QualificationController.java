package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.dto.BatchReviewDTO;
import com.graduation.dto.QualificationDTO;
import com.graduation.entity.SysUser;
import com.graduation.entity.TeacherQualification;
import com.graduation.entity.TeacherQualificationMajorReview;
import com.graduation.mapper.TeacherQualificationMajorReviewMapper;
import org.springframework.beans.BeanUtils;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/qualification")
@RequiredArgsConstructor
@Slf4j
public class QualificationController {

    private final TeacherQualificationService qualificationService;
    private final SysUserService sysUserService;
    private final TeacherQualificationMajorReviewMapper qualificationMajorReviewMapper;

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<PageResult<TeacherQualification>> page(@RequestParam(defaultValue = "1") long current,
                                                     @RequestParam(defaultValue = "10") long size,
                                                     @RequestParam(required = false) Integer status,
                                                     @RequestParam(required = false) Long majorId,
                                                     @RequestParam(required = false) String keyword, Authentication auth) {
        SysUser currentUser = sysUserService.getByUsername(auth.getName());
        boolean collegeAdmin = currentUser.getRoleCodes() != null && currentUser.getRoleCodes().contains("COLLEGE_ADMIN");
        LambdaQueryWrapper<TeacherQualification> wrapper = new LambdaQueryWrapper<>();
        // 已撤销申请不进入审核列表，也不应再产生任何审核操作。
        wrapper.ne(TeacherQualification::getStatus, 3);
        String reviewScope = "SELECT 1 FROM teacher_qualification_major_review r WHERE r.qualification_id = teacher_qualification.id"
                + (collegeAdmin ? "" : " AND r.department_id = " + currentUser.getOrgId())
                + (status == null ? "" : " AND r.status = " + status)
                + (majorId == null ? "" : " AND r.major_id = " + majorId);
        wrapper.exists(reviewScope);
        if (keyword != null && !keyword.trim().isEmpty()) { String value=keyword.trim(); wrapper.and(w -> w.like(TeacherQualification::getTeacherName,value).or().like(TeacherQualification::getTeacherNo,value)); }
        wrapper.orderByDesc(TeacherQualification::getCreateTime);
        Page<TeacherQualification> result=qualificationService.page(new Page<>(current,size),wrapper);
        // 保留申请的全部申报专业，用于页面展示；reviewItems 只放当前登录系部可审核的专业。
        for (TeacherQualification qualification : result.getRecords()) {
            java.util.List<TeacherQualificationMajorReview> reviewItems = qualificationMajorReviewMapper.selectByQualificationId(qualification.getId()).stream()
                    .filter(review -> (collegeAdmin || java.util.Objects.equals(review.getDepartmentId(), currentUser.getOrgId()))
                            && (status == null || java.util.Objects.equals(review.getStatus(), status))
                            && (majorId == null || java.util.Objects.equals(review.getMajorId(), majorId)))
                    .toList();
            qualification.setReviewItems(reviewItems);
        }
        return R.ok(new PageResult<>(result.getTotal(),result.getRecords(),current,size));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<PageResult<TeacherQualification>> myQualifications(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long majorId,
            @RequestParam(required = false) String researchDirection,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder,
            Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        Page<TeacherQualification> page = new Page<>(current, size);
        LambdaQueryWrapper<TeacherQualification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeacherQualification::getTeacherId, user.getId());
        if (majorId != null) {
            wrapper.apply("FIND_IN_SET({0}, major_ids)", majorId);
        }
        if (researchDirection != null && !researchDirection.trim().isEmpty()) {
            wrapper.like(TeacherQualification::getResearchDirection, researchDirection.trim());
        }
        if (academicYear != null && !academicYear.trim().isEmpty()) {
            wrapper.eq(TeacherQualification::getAcademicYear, academicYear.trim());
        }
        // 排序逻辑
        if (sortField != null && sortOrder != null) {
            boolean isAsc = "asc".equalsIgnoreCase(sortOrder);
            switch (sortField) {
                case "academicYear":
                    wrapper.orderBy(true, isAsc, TeacherQualification::getAcademicYear);
                    break;
                case "reviewTime":
                    wrapper.orderBy(true, isAsc, TeacherQualification::getReviewTime);
                    break;
                case "createTime":
                    wrapper.orderBy(true, isAsc, TeacherQualification::getCreateTime);
                    break;
                default:
                    wrapper.orderByDesc(TeacherQualification::getCreateTime);
            }
        } else {
            wrapper.orderByDesc(TeacherQualification::getCreateTime);
        }
        Page<TeacherQualification> result = qualificationService.page(page, wrapper);
        result.getRecords().forEach(qualification -> qualification.setReviewItems(qualificationMajorReviewMapper.selectByQualificationId(qualification.getId())));
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), current, size));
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
                           @RequestParam(required = false) String reason,
                           @RequestParam(required = false) String rejectAttachmentPath, @RequestParam Long majorId, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        qualificationService.review(id, majorId, status, reason, rejectAttachmentPath, user.getId());
        return R.ok();
    }

    /**
     * 批量资质审核：逐条复用单条审核 Service（每条各自独立事务），单条失败不影响其余记录。
     * 不改写原有审核逻辑，权限校验、缓存清理、汇总状态刷新等仍由原 Service 全权处理。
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
                qualificationService.review(item.getId(), item.getMajorId(), dto.getStatus(),
                        dto.getReason(), dto.getRejectAttachmentPath(), user.getId());
                success++;
            } catch (Exception e) {
                failed++;
                String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                errors.add("申报 " + item.getId() + " / 专业 " + item.getMajorId() + "：" + msg);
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
    public R<Void> withdraw(@PathVariable Long id, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        qualificationService.withdrawQualification(id, user.getId());
        return R.ok();
    }

    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN','TEACHER')")
    public R<List<TeacherQualification>> list(@RequestParam(required = false) Long majorId) {
        LambdaQueryWrapper<TeacherQualification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeacherQualification::getStatus, 1);
        if (majorId != null) wrapper.exists("SELECT 1 FROM teacher_qualification_major_review r WHERE r.qualification_id = teacher_qualification.id AND r.major_id = " + majorId + " AND r.status = 1");
        wrapper.orderByDesc(TeacherQualification::getCreateTime);
        return R.ok(qualificationService.list(wrapper));
    }

    private static final Path ATTACHMENT_BASE_DIR;

    static {
        try {
            ATTACHMENT_BASE_DIR = Paths.get(System.getProperty("user.dir"))
                    .resolve("uploads/attachments")
                    .normalize()
                    .toAbsolutePath();
            if (!Files.exists(ATTACHMENT_BASE_DIR)) {
                Files.createDirectories(ATTACHMENT_BASE_DIR);
            }
            System.out.println("[UPLOAD] 附件存储目录: " + ATTACHMENT_BASE_DIR);
        } catch (IOException e) {
            throw new RuntimeException("初始化附件目录失败", e);
        }
    }

    @PostMapping("/upload-review-attachment")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public R<String> uploadReviewAttachment(@RequestParam("file") MultipartFile file) throws IOException {
        return uploadAttachment(file);
    }

    @PostMapping("/upload-attachment")
    public R<String> uploadAttachment(@RequestParam("file") MultipartFile file) throws IOException {
        log.info("[UPLOAD] 收到上传请求: filename={}, size={}", file.getOriginalFilename(), file.getSize());
        if (file.isEmpty()) {
            return R.fail("文件不能为空");
        }
        // 检查文件大小（最大 30MB）
        long maxSize = 30L * 1024 * 1024;
        if (file.getSize() > maxSize) {
            return R.fail("文件大小不能超过 30MB");
        }
        String originalFilename = file.getOriginalFilename();
        String ext = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String newFilename = UUID.randomUUID().toString().replace("-", "") + ext;
        Path filePath = ATTACHMENT_BASE_DIR.resolve(newFilename);
        log.info("[UPLOAD] 保存路径: {}", filePath.toAbsolutePath());
        Files.copy(file.getInputStream(), filePath);
        log.info("[UPLOAD] 保存成功: exists={}", Files.exists(filePath));
        String downloadUrl = "/qualification/download/" + newFilename;
        log.info("[UPLOAD] 返回URL: {}", downloadUrl);
        // 返回 JSON 格式：originalName|path
        String result = originalFilename + "|" + downloadUrl;
        return R.ok(result);
    }

    @GetMapping("/download/{filename}")
    public void download(@PathVariable String filename, jakarta.servlet.http.HttpServletRequest httpRequest, jakarta.servlet.http.HttpServletResponse response) throws IOException {
        log.info("[DOWNLOAD] 收到请求: filename={}, url={}", filename, httpRequest.getRequestURL());
        log.info("[DOWNLOAD] 基础目录: {}", ATTACHMENT_BASE_DIR.toAbsolutePath());
        Path filePath = resolveAttachmentPath(filename);
        log.info("[DOWNLOAD] 解析文件路径: {}", filePath);
        log.info("[DOWNLOAD] 文件存在: {}", filePath != null && Files.isRegularFile(filePath));

        if (filePath == null || !Files.isRegularFile(filePath)) {
            writeAttachmentNotFound(response);
            return;
        }
        String contentType = getContentType(filename);
        response.setContentType(contentType);
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        Files.copy(filePath, response.getOutputStream());
        response.getOutputStream().flush();
    }

    @GetMapping("/preview/{filename}")
    public void preview(@PathVariable String filename, jakarta.servlet.http.HttpServletRequest httpRequest, jakarta.servlet.http.HttpServletResponse response) throws IOException {
        log.info("[PREVIEW] 收到请求: filename={}, url={}", filename, httpRequest.getRequestURL());
        log.info("[PREVIEW] 基础目录: {}", ATTACHMENT_BASE_DIR.toAbsolutePath());
        Path filePath = resolveAttachmentPath(filename);
        log.info("[PREVIEW] 解析文件路径: {}", filePath);
        log.info("[PREVIEW] 文件存在: {}", filePath != null && Files.isRegularFile(filePath));

        if (filePath == null || !Files.isRegularFile(filePath)) {
            writeAttachmentNotFound(response);
            return;
        }
        String contentType = getContentType(filename);
        response.setContentType(contentType);
        response.setHeader("Content-Disposition", "inline; filename=\"" + filename + "\"");
        Files.copy(filePath, response.getOutputStream());
        response.getOutputStream().flush();
    }

    /** 解析附件路径，避免路径穿越并保证不存在文件时直接返回 404。 */
    private Path resolveAttachmentPath(String filename) {
        if (filename == null || filename.isBlank()) return null;
        Path filePath = ATTACHMENT_BASE_DIR.resolve(filename).normalize().toAbsolutePath();
        return filePath.startsWith(ATTACHMENT_BASE_DIR) ? filePath : null;
    }

    /** 不调用 sendError，避免错误二次分发被安全过滤器误判为未登录。 */
    private void writeAttachmentNotFound(jakarta.servlet.http.HttpServletResponse response) throws IOException {
        response.setStatus(jakarta.servlet.http.HttpServletResponse.SC_NOT_FOUND);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":404,\"msg\":\"附件不存在或已被删除\",\"data\":null}");
        response.getWriter().flush();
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
