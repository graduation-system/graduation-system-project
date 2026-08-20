package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.dto.QualificationDTO;
import com.graduation.entity.OperationLog;
import com.graduation.entity.Organization;
import com.graduation.entity.SysUser;
import com.graduation.entity.TeacherQualification;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.OrganizationMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.mapper.TeacherQualificationMapper;
import com.graduation.service.TeacherQualificationService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class TeacherQualificationServiceImpl extends ServiceImpl<TeacherQualificationMapper, TeacherQualification> implements TeacherQualificationService {

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;
    private final OrganizationMapper organizationMapper;
    private final TimeNodeService timeNodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitQualification(QualificationDTO dto, Long teacherId) {
        checkTimeNode("QUAL", null, "导师资格申报");

        SysUser teacher = sysUserMapper.selectById(teacherId);
        if (teacher == null) {
            throw new RuntimeException("教师用户不存在");
        }

        List<Long> majorIds = parseMajorIds(dto.getMajorIds());
        if (majorIds.isEmpty()) {
            throw new RuntimeException("请至少选择一个申报专业");
        }
        Map<Long, Organization> majors = getValidMajors(majorIds);

        TeacherQualification qualification = new TeacherQualification();
        qualification.setTeacherId(teacherId);
        qualification.setTeacherName(teacher.getRealName());
        qualification.setTeacherNo(teacher.getUsername());
        qualification.setMajorIds(joinIds(majorIds));
        qualification.setMajorNames(majorIds.stream().map(id -> majors.get(id).getName()).collect(Collectors.joining(",")));
        qualification.setAcademicYear(getCurrentAcademicYear());
        qualification.setResearchDirection(dto.getResearchDirection());
        qualification.setGuidanceHistory(dto.getGuidanceHistory());
        qualification.setResearchAchievements(dto.getResearchAchievements());
        qualification.setAttachmentPath(dto.getAttachmentPath());
        qualification.setStatus(0);
        save(qualification);

        log.info("提交教师资格审核, teacherId={}, qualificationId={}", teacherId, qualification.getId());
        saveOperationLog(teacherId, teacher.getRealName(), "教师资格提交", "提交教师资格审核申请", "TEACHER_QUALIFICATION", qualification.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, Integer status, String reason, String rejectAttachmentPath, Long reviewerId) {
        TeacherQualification qualification = getById(id);
        if (qualification == null) {
            throw new RuntimeException("资格记录不存在");
        }
        if (qualification.getStatus() != 0) {
            throw new RuntimeException("该记录已审核，无法重复操作");
        }

        qualification.setStatus(status);
        qualification.setRejectReason(reason);
        qualification.setRejectAttachmentPath(status == 2 ? rejectAttachmentPath : null);
        qualification.setReviewerId(reviewerId);
        qualification.setReviewTime(LocalDateTime.now());
        updateById(qualification);

        SysUser reviewer = sysUserMapper.selectById(reviewerId);
        String reviewerName = reviewer != null ? reviewer.getRealName() : "系统";
        String actionDesc = status == 1 ? "通过" : "拒绝";
        log.info("审核教师资格, id={}, teacherId={}, status={}", id, qualification.getTeacherId(), status);
        saveOperationLog(reviewerId, reviewerName, "教师资格审核", "教师资格审核" + actionDesc + ": " + StrUtil.nullToEmpty(reason), "TEACHER_QUALIFICATION", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawQualification(Long id, Long teacherId) {
        TeacherQualification qualification = getById(id);
        if (qualification == null) {
            throw new RuntimeException("资格记录不存在");
        }
        if (!teacherId.equals(qualification.getTeacherId())) {
            throw new RuntimeException("无权撤销该资格申报");
        }
        if (qualification.getStatus() != 0) {
            throw new RuntimeException("仅待审核状态的资格申报可以撤销");
        }

        qualification.setStatus(3);
        updateById(qualification);

        SysUser teacher = sysUserMapper.selectById(teacherId);
        log.info("撤销教师资格申报, teacherId={}, qualificationId={}", teacherId, id);
        saveOperationLog(teacherId, teacher != null ? teacher.getRealName() : "教师", "教师资格撤销", "撤销教师资格申报", "TEACHER_QUALIFICATION", id);
    }

    @Override
    public List<TeacherQualification> getByTeacherId(Long teacherId) {
        return baseMapper.selectByTeacherId(teacherId);
    }

    @Override
    public boolean isQualified(Long teacherId, Long majorId) {
        if (majorId == null) {
            return false;
        }
        Organization targetMajor = organizationMapper.selectById(majorId);
        if (targetMajor == null || !"MAJOR".equals(targetMajor.getOrgType())) {
            return false;
        }
        String targetKey = logicalMajorKey(targetMajor);
        List<Long> approvedMajorIds = baseMapper.selectByTeacherId(teacherId).stream()
                .filter(q -> Integer.valueOf(1).equals(q.getStatus()))
                .flatMap(q -> parseMajorIds(q.getMajorIds()).stream())
                .toList();
        if (approvedMajorIds.isEmpty()) {
            return false;
        }
        return organizationMapper.selectBatchIds(approvedMajorIds).stream()
                .filter(org -> "MAJOR".equals(org.getOrgType()))
                .map(this::logicalMajorKey)
                .anyMatch(targetKey::equals);
    }

    private String logicalMajorKey(Organization organization) {
        return String.valueOf(organization.getParentId()) + "|" + organization.getName().trim();
    }

    private Map<Long, Organization> getValidMajors(Collection<Long> majorIds) {
        Map<Long, Organization> majors = organizationMapper.selectBatchIds(majorIds).stream()
                .filter(org -> "MAJOR".equals(org.getOrgType()) && Integer.valueOf(1).equals(org.getStatus()))
                .collect(Collectors.toMap(Organization::getId, Function.identity()));
        if (majors.size() != majorIds.size()) {
            throw new RuntimeException("所选申报专业不存在或已停用");
        }
        return majors;
    }

    private List<Long> parseMajorIds(String rawIds) {
        if (rawIds == null || rawIds.isBlank()) {
            return List.of();
        }
        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        for (String rawId : rawIds.split(",")) {
            if (rawId == null || rawId.isBlank()) {
                continue;
            }
            try {
                ids.add(Long.parseLong(rawId.trim()));
            } catch (NumberFormatException e) {
                throw new RuntimeException("申报专业参数格式不正确");
            }
        }
        return new ArrayList<>(ids);
    }

    private String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private void checkTimeNode(String nodeCode, String grade, String actionName) {
        if (!timeNodeService.isNodeOpen(nodeCode, grade)) {
            LocalDateTime now = LocalDateTime.now();
            var node = timeNodeService.getByCodeAndGrade(nodeCode, grade);
            if (node != null) {
                if (now.isBefore(node.getStartTime())) {
                    throw new RuntimeException(actionName + "尚未开始，预计" + node.getStartTime().toLocalDate() + "开放");
                }
                if (node.getEndTime() != null && now.isAfter(node.getEndTime())) {
                    throw new RuntimeException(actionName + "已截止");
                }
            }
            throw new RuntimeException(actionName + "尚未开放");
        }
    }

    private String getCurrentAcademicYear() {
        LocalDateTime now = LocalDateTime.now();
        int year = now.getYear();
        if (now.getMonthValue() < 9) {
            return (year - 1) + "-" + year;
        }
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
