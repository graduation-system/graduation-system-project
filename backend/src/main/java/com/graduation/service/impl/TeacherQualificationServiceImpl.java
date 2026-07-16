package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.dto.QualificationDTO;
import com.graduation.entity.OperationLog;
import com.graduation.entity.SysUser;
import com.graduation.entity.TeacherQualification;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.mapper.TeacherQualificationMapper;
import com.graduation.service.TeacherQualificationService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class TeacherQualificationServiceImpl extends ServiceImpl<TeacherQualificationMapper, TeacherQualification> implements TeacherQualificationService {

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;
    private final TimeNodeService timeNodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitQualification(QualificationDTO dto, Long teacherId) {
        // 时间校验：导师资格申报阶段
        checkTimeNode("QUAL_START", "QUAL_END", null, "导师资格申报");

        SysUser teacher = sysUserMapper.selectById(teacherId);
        if (teacher == null) {
            throw new RuntimeException("教师用户不存在");
        }

        // 检查是否已有待审或已通过记录
        LambdaQueryWrapper<TeacherQualification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeacherQualification::getTeacherId, teacherId);
        wrapper.in(TeacherQualification::getStatus, 0, 1);
        TeacherQualification existing = getOne(wrapper);
        if (existing != null) {
            throw new RuntimeException("您已有待审核或已通过的资格申请，请勿重复提交");
        }

        TeacherQualification qualification = new TeacherQualification();
        qualification.setTeacherId(teacherId);
        qualification.setTeacherName(teacher.getRealName());
        qualification.setTeacherNo(teacher.getUsername());
        qualification.setMajorId(dto.getMajorId());
        qualification.setMajorName("");
        qualification.setAcademicYear(getCurrentAcademicYear());
        qualification.setResearchDirection(dto.getResearchDirection());
        qualification.setGuidanceHistory(dto.getGuidanceHistory());
        qualification.setResearchAchievements(dto.getResearchAchievements());
        qualification.setAttachmentPath(dto.getAttachmentPath());
        qualification.setStatus(0); // 待审核
        save(qualification);

        log.info("提交教师资格审核, teacherId={}, qualificationId={}", teacherId, qualification.getId());
        saveOperationLog(teacherId, teacher.getRealName(), "教师资格提交", "提交教师资格审核申请", "TEACHER_QUALIFICATION", qualification.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, Integer status, String reason, Long reviewerId) {
        TeacherQualification qualification = getById(id);
        if (qualification == null) {
            throw new RuntimeException("资格记录不存在");
        }
        if (qualification.getStatus() != 0) {
            throw new RuntimeException("该记录已审核，无法重复操作");
        }

        qualification.setStatus(status);
        qualification.setRejectReason(reason);
        qualification.setReviewerId(reviewerId);
        qualification.setReviewTime(LocalDateTime.now());
        updateById(qualification);

        SysUser reviewer = sysUserMapper.selectById(reviewerId);
        String reviewerName = reviewer != null ? reviewer.getRealName() : "系统";
        String actionDesc = status == 1 ? "通过" : "拒绝";
        log.info("审核教师资格, id={}, status={}, reviewer={}", id, status, reviewerName);
        saveOperationLog(reviewerId, reviewerName, "教师资格审核", "教师资格" + actionDesc + ": " + StrUtil.nullToEmpty(reason), "TEACHER_QUALIFICATION", id);
    }

    @Override
    public List<TeacherQualification> getByTeacherId(Long teacherId) {
        return baseMapper.selectByTeacherId(teacherId);
    }

    @Override
    public boolean isQualified(Long teacherId, Long majorId) {
        List<TeacherQualification> qualifications = baseMapper.selectByTeacherId(teacherId);
        return qualifications.stream()
                .anyMatch(q -> q.getStatus() == 1 && majorId != null && q.getMajorId().equals(majorId));
    }

    private void checkTimeNode(String startCode, String endCode, String grade, String actionName) {
        if (!timeNodeService.isNodeOpen(startCode, grade)) {
            LocalDateTime startTime = getStartTime(startCode, grade);
            if (startTime != null && LocalDateTime.now().isBefore(startTime)) {
                throw new RuntimeException(actionName + "尚未开始，预计" + startTime.toLocalDate() + "开放");
            }
            throw new RuntimeException(actionName + "尚未开放");
        }
        if (!timeNodeService.isNodeOpen(endCode, grade)) {
            LocalDateTime endTime = getEndTime(endCode, grade);
            if (endTime != null && LocalDateTime.now().isAfter(endTime)) {
                throw new RuntimeException(actionName + "已截止");
            }
        }
    }

    private LocalDateTime getStartTime(String nodeCode, String grade) {
        var node = timeNodeService.getByCodeAndGrade(nodeCode, grade);
        return node != null ? node.getStartTime() : null;
    }

    private LocalDateTime getEndTime(String nodeCode, String grade) {
        var node = timeNodeService.getByCodeAndGrade(nodeCode, grade);
        return node != null ? node.getEndTime() : null;
    }

    private String getCurrentAcademicYear() {
        int year = LocalDateTime.now().getYear();
        return year + "-" + (year + 1);
    }

    private void saveOperationLog(Long userId, String userName, String type, String desc, String targetType, Long targetId) {
        OperationLog logEntry = new OperationLog();
        logEntry.setUserId(userId);
        logEntry.setUserName(userName);
        logEntry.setOperationType(type);
        logEntry.setOperationDesc(desc);
        logEntry.setTargetType(targetType);
        logEntry.setTargetId(targetId);
        logEntry.setCreateTime(LocalDateTime.now());
        operationLogMapper.insert(logEntry);
    }
}
