package com.graduation.controller;

import com.graduation.entity.SysUser;
import com.graduation.service.ExportService;
import com.graduation.service.SysUserService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/export")
@RequiredArgsConstructor
public class ExportController {
    private final ExportService exportService;
    private final SysUserService sysUserService;

    private SysUser currentUser(Authentication auth) { return sysUserService.getByUsername(auth.getName()); }

    @GetMapping("/qualification")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public void qualification(HttpServletResponse response, @RequestParam(required = false) String deptCode,
                              @RequestParam(required = false) String academicYear, @RequestParam(required = false) Integer status, Authentication auth) {
        export(response, () -> exportService.exportQualification(response, deptCode, academicYear, status, currentUser(auth)));
    }
    @GetMapping("/topic")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void topic(HttpServletResponse response, @RequestParam(required = false) String deptCode, @RequestParam(required = false) String grade,
                      @RequestParam(required = false) Integer status, @RequestParam(required = false) Integer isEnterprise, Authentication auth) {
        export(response, () -> exportService.exportTopic(response, deptCode, grade, status, isEnterprise, currentUser(auth)));
    }
    @GetMapping("/selection")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void selection(HttpServletResponse response, @RequestParam(required = false) String deptCode, @RequestParam(required = false) String grade, Authentication auth) {
        export(response, () -> exportService.exportSelection(response, deptCode, grade, currentUser(auth)));
    }
    @GetMapping("/assignment")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void assignment(HttpServletResponse response, @RequestParam(required = false) String deptCode, @RequestParam(required = false) String grade, Authentication auth) {
        export(response, () -> exportService.exportAssignment(response, deptCode, grade, currentUser(auth)));
    }
    @GetMapping("/teacher-statistics")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public void teacherStatistics(HttpServletResponse response, @RequestParam(required = false) String deptCode, @RequestParam(required = false) String grade, Authentication auth) {
        export(response, () -> exportService.exportTeacherStatistics(response, deptCode, grade, currentUser(auth)));
    }
    @GetMapping("/dept-progress")
    @PreAuthorize("hasAuthority('COLLEGE_ADMIN')")
    public void deptProgress(HttpServletResponse response, @RequestParam(defaultValue = "false") boolean currentOnly, Authentication auth) {
        export(response, () -> exportService.exportDeptProgress(response, currentOnly, currentUser(auth)));
    }
    @GetMapping("/enterprise-topic")
    @PreAuthorize("hasAnyAuthority('DEPT_ADMIN','COLLEGE_ADMIN')")
    public void enterpriseTopic(HttpServletResponse response, @RequestParam(required = false) String deptCode, @RequestParam(required = false) String grade, Authentication auth) {
        export(response, () -> exportService.exportEnterpriseTopic(response, deptCode, grade, currentUser(auth)));
    }

    private void export(HttpServletResponse response, ExportAction action) {
        try { action.run(); }
        catch (IllegalArgumentException exception) { writeError(response, HttpStatus.BAD_REQUEST, exception.getMessage()); }
        catch (SecurityException exception) { writeError(response, HttpStatus.FORBIDDEN, exception.getMessage()); }
        catch (Exception exception) { writeError(response, HttpStatus.INTERNAL_SERVER_ERROR, "导出失败，请稍后重试"); }
    }
    private void writeError(HttpServletResponse response, HttpStatus status, String message) {
        if (response.isCommitted()) return;
        try {
            response.reset(); response.setStatus(status.value()); response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"" + escape(message) + "\"}");
        } catch (IOException ignored) { }
    }
    private String escape(String value) { return value == null ? "导出失败" : value.replace("\\", "\\\\").replace("\"", "\\\""); }
    @FunctionalInterface private interface ExportAction { void run() throws Exception; }
}
