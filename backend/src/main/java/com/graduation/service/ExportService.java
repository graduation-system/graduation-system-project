package com.graduation.service;

import com.graduation.entity.SysUser;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public interface ExportService {
    void exportQualification(HttpServletResponse response, String deptCode, String academicYear, Integer status, SysUser currentUser) throws IOException;
    void exportTopic(HttpServletResponse response, String deptCode, String grade, Integer status, Integer isEnterprise, SysUser currentUser) throws IOException;
    void exportSelection(HttpServletResponse response, String deptCode, String grade, SysUser currentUser) throws IOException;
    void exportAssignment(HttpServletResponse response, String deptCode, String grade, SysUser currentUser) throws IOException;
    void exportTeacherStatistics(HttpServletResponse response, String deptCode, String grade, SysUser currentUser) throws IOException;
    void exportDeptProgress(HttpServletResponse response, boolean currentOnly, SysUser currentUser) throws IOException;
    void exportEnterpriseTopic(HttpServletResponse response, String deptCode, String grade, SysUser currentUser) throws IOException;
}
