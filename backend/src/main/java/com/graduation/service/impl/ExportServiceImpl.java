package com.graduation.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.graduation.entity.*;
import com.graduation.mapper.*;
import com.graduation.service.ExportService;
import com.graduation.service.export.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Slf4j
@RequiredArgsConstructor
@Service
public class ExportServiceImpl implements ExportService {

    private final TeacherQualificationMapper qualMapper;
    private final ProjectTopicMapper topicMapper;
    private final StudentSelectionMapper selectionMapper;
    private final MentorAssignmentMapper assignmentMapper;
    private final SysUserMapper userMapper;
    private final OrganizationMapper orgMapper;
    private final OperationLogMapper operationLogMapper;

    /**
     * 判断用户角色
     */
    private String getUserRole(SysUser user) {
        if (user == null) return "UNKNOWN";
        String roleCodes = user.getRoleCodes();
        if (roleCodes == null) return "UNKNOWN";
        if (roleCodes.contains("COLLEGE_ADMIN")) return "COLLEGE_ADMIN";
        if (roleCodes.contains("DEPT_ADMIN")) return "DEPT_ADMIN";
        if (roleCodes.contains("TEACHER")) return "TEACHER";
        if (roleCodes.contains("STUDENT")) return "STUDENT";
        return "UNKNOWN";
    }

    /**
     * 获取用户所属部门ID
     */
    private Long getUserDeptId(SysUser user) {
        if (user == null) return null;
        return user.getOrgId();
    }

    /**
     * 获取用户ID
     */
    private Long getUserId(SysUser user) {
        if (user == null) return null;
        return user.getId();
    }

    /**
     * 记录导出日志
     */
    private void logExport(SysUser user, String reportName, String scope) {
        try {
            OperationLog logEntry = new OperationLog();
            logEntry.setUserId(getUserId(user));
            logEntry.setUserName(user.getRealName() != null ? user.getRealName() : user.getUsername());
            logEntry.setOperationType("数据导出");
            logEntry.setOperationDesc(reportName + " - " + scope);
            logEntry.setTargetType("EXPORT");
            logEntry.setTargetId(0L);
            logEntry.setCreateTime(LocalDateTime.now());
            operationLogMapper.insert(logEntry);
        } catch (Exception e) {
            log.warn("记录导出日志失败: {}", e.getMessage());
        }
    }

    @Override
    public void exportQualification(HttpServletResponse response, String deptCode, SysUser currentUser) throws IOException {
        String role = getUserRole(currentUser);
        LambdaQueryWrapper<TeacherQualification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeacherQualification::getStatus, 1);

        if ("TEACHER".equals(role)) {
            // 教师只能导出自己的资质数据
            wrapper.eq(TeacherQualification::getTeacherId, getUserId(currentUser));
        } else if ("DEPT_ADMIN".equals(role)) {
            // 系管理员只能导出本系的资质数据
            Long deptId = getUserDeptId(currentUser);
            if (deptId != null) {
                wrapper.eq(TeacherQualification::getDeptId, deptId);
            }
        }
        // COLLEGE_ADMIN 不限制

        List<TeacherQualification> list = qualMapper.selectList(wrapper);

        List<QualificationExcelVO> excelData = IntStream.range(0, list.size()).mapToObj(i -> {
            TeacherQualification q = list.get(i);
            QualificationExcelVO vo = new QualificationExcelVO();
            vo.setIndex(i + 1);
            vo.setTeacherName(q.getTeacherName());
            vo.setTeacherNo(q.getTeacherNo());
            vo.setMajorName(q.getMajorName());
            vo.setResearchDirection(q.getResearchDirection());
            vo.setGuidanceHistory(q.getGuidanceHistory());
            vo.setResearchAchievements(q.getResearchAchievements());
            vo.setAcademicYear(q.getAcademicYear());
            vo.setStatusText(q.getStatus() == 1 ? "通过" : "不通过");
            vo.setReviewTime(q.getReviewTime());
            return vo;
        }).collect(ArrayList::new, (l, v) -> l.add(v), ArrayList::addAll);

        writeExcel(response, "导师资格申报汇总表", "导师资格申报.xlsx", excelData, QualificationExcelVO.class);
        logExport(currentUser, "导师资格申报汇总表", getScopeDesc(role, deptCode));
    }

    @Override
    public void exportTopic(HttpServletResponse response, String deptCode, SysUser currentUser) throws IOException {
        String role = getUserRole(currentUser);
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ProjectTopic::getStatus, 1, 3);

        if ("TEACHER".equals(role)) {
            // 教师只能导出自己的课题
            wrapper.eq(ProjectTopic::getTeacherId, getUserId(currentUser));
        } else if ("DEPT_ADMIN".equals(role)) {
            // 系管理员只能导出本系的课题
            Long deptId = getUserDeptId(currentUser);
            if (deptId != null) {
                wrapper.eq(ProjectTopic::getDeptId, deptId);
            }
        }

        List<ProjectTopic> list = topicMapper.selectList(wrapper);

        List<TopicExcelVO> excelData = IntStream.range(0, list.size()).mapToObj(i -> {
            ProjectTopic t = list.get(i);
            TopicExcelVO vo = new TopicExcelVO();
            vo.setIndex(i + 1);
            vo.setTopicCode(t.getTopicCode());
            vo.setTopicName(t.getTopicName());
            vo.setTeacherName(t.getTeacherName());
            vo.setMajorName(t.getMajorName());
            vo.setTopicType(t.getTopicType());
            vo.setIsEnterpriseText(t.getIsEnterprise() == 1 ? "是" : "否");
            vo.setEnterpriseName(t.getEnterpriseName());
            vo.setAbstractContent(t.getAbstractContent());
            vo.setTechRoute(t.getTechRoute());
            vo.setExpectedResult(t.getExpectedResult());
            vo.setDifficultyLevel(t.getDifficultyLevel());
            vo.setSelectedCount(t.getSelectedCount() != null ? t.getSelectedCount() : 0);
            return vo;
        }).collect(ArrayList::new, (l, v) -> l.add(v), ArrayList::addAll);

        writeExcel(response, "课题申报汇总表", "课题申报汇总.xlsx", excelData, TopicExcelVO.class);
        logExport(currentUser, "课题申报汇总表", getScopeDesc(role, deptCode));
    }

    @Override
    public void exportSelection(HttpServletResponse response, String grade, SysUser currentUser) throws IOException {
        String role = getUserRole(currentUser);
        LambdaQueryWrapper<StudentSelection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentSelection::getStatus, 1);

        if ("TEACHER".equals(role)) {
            // 教师只能导出自己课题的选题结果
            wrapper.eq(StudentSelection::getTeacherId, getUserId(currentUser));
        } else if ("DEPT_ADMIN".equals(role)) {
            // 系管理员导出本系的选题结果 - 需要通过课题关联
            Long deptId = getUserDeptId(currentUser);
            if (deptId != null) {
                LambdaQueryWrapper<ProjectTopic> topicWrapper = new LambdaQueryWrapper<>();
                topicWrapper.select(ProjectTopic::getId).eq(ProjectTopic::getDeptId, deptId).eq(ProjectTopic::getStatus, 1);
                List<ProjectTopic> deptTopics = topicMapper.selectList(topicWrapper);
                List<Long> topicIds = deptTopics.stream().map(ProjectTopic::getId).toList();
                if (!topicIds.isEmpty()) {
                    wrapper.in(StudentSelection::getTopicId, topicIds);
                } else {
                    wrapper.apply("1=0"); // 无数据
                }
            }
        }
        if (grade != null && !grade.isEmpty()) {
            wrapper.eq(StudentSelection::getGrade, grade);
        }
        wrapper.orderByAsc(StudentSelection::getGrade, StudentSelection::getVolunteerOrder);

        List<StudentSelection> list = selectionMapper.selectList(wrapper);

        List<SelectionExcelVO> excelData = IntStream.range(0, list.size()).mapToObj(i -> {
            StudentSelection s = list.get(i);
            SelectionExcelVO vo = new SelectionExcelVO();
            vo.setIndex(i + 1);
            vo.setStudentNo(s.getStudentNo());
            vo.setStudentName(s.getStudentName());
            vo.setGrade(s.getGrade());
            vo.setMajorName(s.getMajorName());
            vo.setVolunteerOrder(s.getVolunteerOrder());
            vo.setTopicName(s.getTopicName());
            vo.setTeacherName(s.getTeacherName());
            vo.setSelectionPhase(s.getSelectionPhase());
            return vo;
        }).collect(ArrayList::new, (l, v) -> l.add(v), ArrayList::addAll);

        writeExcel(response, "选题结果汇总表", "选题结果汇总.xlsx", excelData, SelectionExcelVO.class);
        logExport(currentUser, "选题结果汇总表", getScopeDesc(role, grade));
    }

    @Override
    public void exportAssignment(HttpServletResponse response, String grade, SysUser currentUser) throws IOException {
        String role = getUserRole(currentUser);
        LambdaQueryWrapper<MentorAssignment> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(MentorAssignment::getStatus, 1, 2, 3);

        if ("TEACHER".equals(role)) {
            // 教师只能导出自己指导的分配数据
            wrapper.eq(MentorAssignment::getTeacherId, getUserId(currentUser));
        } else if ("DEPT_ADMIN".equals(role)) {
            // 系管理员导出本系的分配数据 - 通过课题关联
            Long deptId = getUserDeptId(currentUser);
            if (deptId != null) {
                LambdaQueryWrapper<ProjectTopic> topicWrapper = new LambdaQueryWrapper<>();
                topicWrapper.select(ProjectTopic::getId).eq(ProjectTopic::getDeptId, deptId);
                List<ProjectTopic> deptTopics = topicMapper.selectList(topicWrapper);
                List<Long> topicIds = deptTopics.stream().map(ProjectTopic::getId).toList();
                if (!topicIds.isEmpty()) {
                    wrapper.in(MentorAssignment::getTopicId, topicIds);
                } else {
                    wrapper.apply("1=0");
                }
            }
        }
        if (grade != null && !grade.isEmpty()) {
            wrapper.eq(MentorAssignment::getGrade, grade);
        }
        wrapper.orderByDesc(MentorAssignment::getCreateTime);

        List<MentorAssignment> list = assignmentMapper.selectList(wrapper);

        List<AssignmentExcelVO> excelData = IntStream.range(0, list.size()).mapToObj(i -> {
            MentorAssignment a = list.get(i);
            AssignmentExcelVO vo = new AssignmentExcelVO();
            vo.setIndex(i + 1);
            vo.setStudentNo(a.getStudentNo());
            vo.setStudentName(a.getStudentName());
            vo.setGrade(a.getGrade());
            vo.setTopicName(a.getTopicName());
            vo.setTeacherName(a.getTeacherName());
            vo.setAssignmentPhase(a.getAssignmentPhase());
            vo.setAssignMethod(a.getAssignMethod());
            vo.setStatusText(a.getStatus() == 3 ? "已生效" : a.getStatus() == 2 ? "已公示" : a.getStatus() == 1 ? "已分配" : "待分配");
            return vo;
        }).collect(ArrayList::new, (l, v) -> l.add(v), ArrayList::addAll);

        writeExcel(response, "导师分配汇总表", "导师分配汇总.xlsx", excelData, AssignmentExcelVO.class);
        logExport(currentUser, "导师分配汇总表", getScopeDesc(role, grade));
    }

    @Override
    public void exportTeacherStatistics(HttpServletResponse response, String deptCode, SysUser currentUser) throws IOException {
        String role = getUserRole(currentUser);

        // 查询教师列表
        LambdaQueryWrapper<SysUser> userWrapper = new LambdaQueryWrapper<>();
        userWrapper.like(SysUser::getRoleCodes, "TEACHER");

        if ("DEPT_ADMIN".equals(role)) {
            Long deptId = getUserDeptId(currentUser);
            if (deptId != null) {
                userWrapper.eq(SysUser::getOrgId, deptId);
            }
        }
        // COLLEGE_ADMIN 不限制；TEACHER 不允许导出此报表

        List<SysUser> teachers = userMapper.selectList(userWrapper);
        List<TeacherStatExcelVO> excelData = new ArrayList<>();

        for (int i = 0; i < teachers.size(); i++) {
            SysUser teacher = teachers.get(i);
            // 统计该教师的课题数
            LambdaQueryWrapper<ProjectTopic> topicW = new LambdaQueryWrapper<>();
            topicW.eq(ProjectTopic::getTeacherId, teacher.getId()).in(ProjectTopic::getStatus, 1, 3);
            int topicCount = topicMapper.selectCount(topicW).intValue();

            // 统计该教师指导的学生数（通过选题status=1）
            LambdaQueryWrapper<StudentSelection> selW = new LambdaQueryWrapper<>();
            selW.eq(StudentSelection::getTeacherId, teacher.getId()).eq(StudentSelection::getStatus, 1);
            int studentCount = selectionMapper.selectCount(selW).intValue();

            // 通过课题数反推指导学生数（一个课题最多8人，但实际以选题为准）
            int quotaRate = topicCount > 0 ? Math.min(studentCount, topicCount * 8) : 0;
            int maxQuota = topicCount * 8;
            String rateText = maxQuota > 0 ? String.format("%.0f%%", quotaRate * 100.0 / maxQuota) : "0%";

            TeacherStatExcelVO vo = new TeacherStatExcelVO();
            vo.setIndex(i + 1);
            vo.setTeacherName(teacher.getRealName());
            vo.setTeacherNo(teacher.getUsername());
            vo.setTopicCount(topicCount);
            vo.setStudentCount(studentCount);
            vo.setQuotaRate(rateText);
            excelData.add(vo);
        }

        writeExcel(response, "教师指导情况统计表", "教师指导情况统计.xlsx", excelData, TeacherStatExcelVO.class);
        logExport(currentUser, "教师指导情况统计表", getScopeDesc(role, deptCode));
    }

    @Override
    public void exportDeptProgress(HttpServletResponse response, SysUser currentUser) throws IOException {
        String role = getUserRole(currentUser);
        // 只有学院管理员能导出此报表
        if (!"COLLEGE_ADMIN".equals(role)) {
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"error\":\"权限不足\"}");
            return;
        }

        // 按系统计
        LambdaQueryWrapper<Organization> orgWrapper = new LambdaQueryWrapper<>();
        orgWrapper.eq(Organization::getOrgType, "DEPT").eq(Organization::getStatus, 1);
        List<Organization> depts = orgMapper.selectList(orgWrapper);

        List<DeptProgressExcelVO> excelData = new ArrayList<>();
        for (int i = 0; i < depts.size(); i++) {
            Organization dept = depts.get(i);

            // 该系的学生总数
            LambdaQueryWrapper<SysUser> studentW = new LambdaQueryWrapper<>();
            studentW.like(SysUser::getRoleCodes, "STUDENT").eq(SysUser::getOrgId, dept.getId());
            int totalStudents = userMapper.selectCount(studentW).intValue();

            // 已选题学生数（通过选题表status=1去重）
            LambdaQueryWrapper<ProjectTopic> topicW = new LambdaQueryWrapper<>();
            topicW.eq(ProjectTopic::getDeptId, dept.getId()).in(ProjectTopic::getStatus, 1, 3);
            List<ProjectTopic> deptTopics = topicMapper.selectList(topicW);
            List<Long> topicIds = deptTopics.stream().map(ProjectTopic::getId).toList();

            int selectedStudents = 0;
            if (!topicIds.isEmpty()) {
                LambdaQueryWrapper<StudentSelection> selW = new LambdaQueryWrapper<>();
                selW.in(StudentSelection::getTopicId, topicIds).eq(StudentSelection::getStatus, 1);
                selectedStudents = selectionMapper.selectCount(selW).intValue();
            }

            int unselected = Math.max(0, totalStudents - selectedStudents);
            double completionRate = totalStudents > 0 ? selectedStudents * 100.0 / totalStudents : 0;

            DeptProgressExcelVO vo = new DeptProgressExcelVO();
            vo.setIndex(i + 1);
            vo.setDeptName(dept.getName());
            vo.setTotalStudents(totalStudents);
            vo.setSelectedStudents(selectedStudents);
            vo.setUnselectedStudents(unselected);
            vo.setCompletionRate(String.format("%.1f%%", completionRate));
            excelData.add(vo);
        }

        writeExcel(response, "各系选题进度统计表", "各系选题进度统计.xlsx", excelData, DeptProgressExcelVO.class);
        logExport(currentUser, "各系选题进度统计表", "全院");
    }

    @Override
    public void exportEnterpriseTopic(HttpServletResponse response, String deptCode, SysUser currentUser) throws IOException {
        String role = getUserRole(currentUser);

        // 查询校企协同课题
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectTopic::getIsEnterprise, 1).in(ProjectTopic::getStatus, 1, 3);

        if ("TEACHER".equals(role)) {
            wrapper.eq(ProjectTopic::getTeacherId, getUserId(currentUser));
        } else if ("DEPT_ADMIN".equals(role)) {
            Long deptId = getUserDeptId(currentUser);
            if (deptId != null) {
                wrapper.eq(ProjectTopic::getDeptId, deptId);
            }
        }

        List<ProjectTopic> topics = topicMapper.selectList(wrapper);

        // 构建校企协同报表：课题 + 对应学生
        List<EnterpriseTopicExcelVO> excelData = new ArrayList<>();
        int idx = 1;
        for (ProjectTopic topic : topics) {
            // 查询该课题下已选中的学生
            LambdaQueryWrapper<StudentSelection> selW = new LambdaQueryWrapper<>();
            selW.eq(StudentSelection::getTopicId, topic.getId()).eq(StudentSelection::getStatus, 1);
            List<StudentSelection> selections = selectionMapper.selectList(selW);

            if (selections.isEmpty()) {
                EnterpriseTopicExcelVO vo = new EnterpriseTopicExcelVO();
                vo.setIndex(idx++);
                vo.setTopicName(topic.getTopicName());
                vo.setTeacherName(topic.getTeacherName());
                vo.setEnterpriseName(topic.getEnterpriseName());
                vo.setMajorName(topic.getMajorName());
                vo.setStudentName("-");
                vo.setStudentNo("-");
                excelData.add(vo);
            } else {
                for (StudentSelection s : selections) {
                    EnterpriseTopicExcelVO vo = new EnterpriseTopicExcelVO();
                    vo.setIndex(idx++);
                    vo.setTopicName(topic.getTopicName());
                    vo.setTeacherName(topic.getTeacherName());
                    vo.setEnterpriseName(topic.getEnterpriseName());
                    vo.setMajorName(topic.getMajorName());
                    vo.setStudentName(s.getStudentName());
                    vo.setStudentNo(s.getStudentNo());
                    excelData.add(vo);
                }
            }
        }

        writeExcel(response, "校企协同课题统计表", "校企协同课题统计.xlsx", excelData, EnterpriseTopicExcelVO.class);
        logExport(currentUser, "校企协同课题统计表", getScopeDesc(role, deptCode));
    }

    private void writeExcel(HttpServletResponse response, String sheetName, String fileName,
                            List<?> data, Class<?> clazz) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replaceAll("\\\\+", "%2B");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + encoded);
        EasyExcel.write(response.getOutputStream(), clazz).sheet(sheetName).doWrite(data);
    }

    private String getScopeDesc(String role, String filter) {
        if ("TEACHER".equals(role)) return "本人数据";
        if ("DEPT_ADMIN".equals(role)) return filter != null && !filter.isEmpty() ? "本系+筛选[" + filter + "]" : "本系数据";
        return "全院数据" + (filter != null && !filter.isEmpty() ? " + 筛选[" + filter + "]" : "");
    }
}
