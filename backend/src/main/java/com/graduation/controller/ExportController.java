package com.graduation.controller;

import com.graduation.entity.SysUser;
import com.graduation.service.ExportService;
import com.graduation.service.SysUserService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/export")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;
    private final SysUserService sysUserService;

    private SysUser getCurrentUser(Authentication auth) {
        return sysUserService.getByUsername(auth.getName());
    }

    @GetMapping("/qualification")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void exportQualification(HttpServletResponse response,
                                    @RequestParam(required = false) String deptCode,
                                    Authentication auth) {
        try {
            exportService.exportQualification(response, deptCode, getCurrentUser(auth));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @GetMapping("/topic")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void exportTopic(HttpServletResponse response,
                            @RequestParam(required = false) String deptCode,
                            Authentication auth) {
        try {
            exportService.exportTopic(response, deptCode, getCurrentUser(auth));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @GetMapping("/selection")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void exportSelection(HttpServletResponse response,
                                @RequestParam(required = false) String grade,
                                Authentication auth) {
        try {
            exportService.exportSelection(response, grade, getCurrentUser(auth));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @GetMapping("/assignment")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void exportAssignment(HttpServletResponse response,
                                 @RequestParam(required = false) String grade,
                                 Authentication auth) {
        try {
            exportService.exportAssignment(response, grade, getCurrentUser(auth));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @GetMapping("/teacher-statistics")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void exportTeacherStatistics(HttpServletResponse response,
                                        @RequestParam(required = false) String deptCode,
                                        Authentication auth) {
        try {
            exportService.exportTeacherStatistics(response, deptCode, getCurrentUser(auth));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @GetMapping("/dept-progress")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void exportDeptProgress(HttpServletResponse response,
                                   Authentication auth) {
        try {
            exportService.exportDeptProgress(response, getCurrentUser(auth));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @GetMapping("/enterprise-topic")
    @PreAuthorize("hasAnyAuthority('TEACHER','DEPT_ADMIN','COLLEGE_ADMIN')")
    public void exportEnterpriseTopic(HttpServletResponse response,
                                      @RequestParam(required = false) String deptCode,
                                      Authentication auth) {
        try {
            exportService.exportEnterpriseTopic(response, deptCode, getCurrentUser(auth));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
