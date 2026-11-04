package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.graduation.dto.QualificationDTO;
import com.graduation.entity.OperationLog;
import com.graduation.entity.Organization;
import com.graduation.entity.SysUser;
import com.graduation.entity.TeacherQualification;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.OrganizationMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.mapper.TeacherQualificationMapper;
import com.graduation.mapper.TeacherQualificationMajorReviewMapper;
import com.graduation.entity.TeacherQualificationMajorReview;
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
import java.util.Set;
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
    private final TeacherQualificationMajorReviewMapper qualificationMajorReviewMapper;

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

        // 仅待审核或已通过的专业视为已申报；已撤销、已驳回的专业允许重新申报。
        Set<Long> previouslySubmittedMajorIds = new LinkedHashSet<>();
        for (TeacherQualification previous : getByTeacherId(teacherId)) {
            if (Integer.valueOf(3).equals(previous.getStatus())) {
                continue;
            }
            List<TeacherQualificationMajorReview> previousReviews =
                    qualificationMajorReviewMapper.selectByQualificationId(previous.getId());
            if (!previousReviews.isEmpty()) {
                previousReviews.stream()
                        .filter(review -> Integer.valueOf(0).equals(review.getStatus())
                                || Integer.valueOf(1).equals(review.getStatus()))
                        .map(TeacherQualificationMajorReview::getMajorId)
                        .filter(java.util.Objects::nonNull)
                        .forEach(previouslySubmittedMajorIds::add);
            } else if (Integer.valueOf(0).equals(previous.getStatus())
                    || Integer.valueOf(1).equals(previous.getStatus())) {
                // 兼容没有按专业审核明细的旧记录：待审/通过按主记录中的专业处理。
                previouslySubmittedMajorIds.addAll(parseMajorIds(previous.getMajorIds()));
            }
        }
        List<Long> duplicateMajorIds = majorIds.stream()
                .filter(previouslySubmittedMajorIds::contains)
                .toList();
        if (!duplicateMajorIds.isEmpty()) {
            String duplicateMajorNames = duplicateMajorIds.stream()
                    .map(id -> majors.get(id).getName())
                    .collect(Collectors.joining("、"));
            throw new RuntimeException("以下专业已申报过，不能重复申报：" + duplicateMajorNames);
        }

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
        for (Long majorId : majorIds) { Organization major=majors.get(majorId); TeacherQualificationMajorReview review=new TeacherQualificationMajorReview(); review.setQualificationId(qualification.getId()); review.setTeacherId(teacherId); review.setMajorId(majorId); review.setMajorName(major.getName()); review.setDepartmentId(major.getParentId()); review.setStatus(0); qualificationMajorReviewMapper.insert(review); }

        log.info("提交教师资格审核, teacherId={}, qualificationId={}", teacherId, qualification.getId());
        saveOperationLog(teacherId, teacher.getRealName(), "教师资格提交", "提交教师资格审核申请", "TEACHER_QUALIFICATION", qualification.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, Long majorId, Integer status, String reason, String rejectAttachmentPath, Long reviewerId) {
        if(majorId==null) throw new RuntimeException("请选择要审核的专业"); if(status==null||(status!=1&&status!=2)) throw new RuntimeException("审核状态不正确"); TeacherQualification q=getById(id); if(q==null) throw new RuntimeException("资格记录不存在"); if(q.getStatus()!=null && q.getStatus()==3) throw new RuntimeException("该资格申报已撤销，不能再审核");
        List<TeacherQualificationMajorReview> rs=qualificationMajorReviewMapper.selectByQualificationId(id); TeacherQualificationMajorReview target=rs.stream().filter(r->majorId==null||majorId.equals(r.getMajorId())).findFirst().orElse(null); if(target==null) throw new RuntimeException("该资质不申报此专业");
        SysUser reviewer=sysUserMapper.selectById(reviewerId); boolean college=reviewer!=null&&reviewer.getRoleCodes()!=null&&reviewer.getRoleCodes().contains("COLLEGE_ADMIN"); if(!college&&(reviewer==null||reviewer.getOrgId()==null||!reviewer.getOrgId().equals(target.getDepartmentId()))) throw new RuntimeException("无权审核该专业的资质"); if(target.getStatus()!=0) throw new RuntimeException("该专业已审核，无法重复操作");
        target.setStatus(status); target.setRejectReason(reason); target.setRejectAttachmentPath(status==2?rejectAttachmentPath:null); target.setReviewerId(reviewerId); target.setReviewTime(LocalDateTime.now()); qualificationMajorReviewMapper.updateById(target); refreshQualificationSummary(q); SysUser r=reviewer; saveOperationLog(reviewerId,r!=null?r.getRealName():"系统","教师资格审核","教师资格"+target.getMajorName()+"审核"+(status==1?"通过":"拒绝")+": "+StrUtil.nullToEmpty(reason),"TEACHER_QUALIFICATION",id);
    }
    private void refreshQualificationSummary(TeacherQualification q) { List<TeacherQualificationMajorReview> rs=qualificationMajorReviewMapper.selectByQualificationId(q.getId()); boolean pass=rs.stream().anyMatch(r->r.getStatus()==1), pending=rs.stream().anyMatch(r->r.getStatus()==0), rejected=rs.stream().anyMatch(r->r.getStatus()==2); q.setStatus(pass && (pending || rejected) ? 4 : (pending ? 0 : (pass ? 1 : 2))); q.setRejectReason(rs.stream().filter(r->r.getStatus()==2&&r.getRejectReason()!=null).map(TeacherQualificationMajorReview::getRejectReason).findFirst().orElse(null)); q.setReviewTime(rs.stream().filter(r->r.getReviewTime()!=null).map(TeacherQualificationMajorReview::getReviewTime).max(LocalDateTime::compareTo).orElse(null)); updateById(q); }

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
        if (qualificationMajorReviewMapper.selectCount(new LambdaQueryWrapper<TeacherQualificationMajorReview>()
                .eq(TeacherQualificationMajorReview::getQualificationId, id)
                .eq(TeacherQualificationMajorReview::getStatus, 1)) > 0) {
            throw new RuntimeException("该资质申请已有专业审核通过，不能撤销；请保留已通过专业资格");
        }
        if (qualification.getStatus() != 0 && qualification.getStatus() != 2) {
            throw new RuntimeException("仅待审核或全部不通过状态的资格申报可以撤销");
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
        return qualificationMajorReviewMapper.selectList(new LambdaQueryWrapper<TeacherQualificationMajorReview>()
                        .eq(TeacherQualificationMajorReview::getTeacherId, teacherId)
                        .eq(TeacherQualificationMajorReview::getMajorId, majorId)
                        .eq(TeacherQualificationMajorReview::getStatus, 1))
                .stream()
                // 资格主申请已撤销时，其历史通过明细不得继续作为申报课题的资格。
                .map(TeacherQualificationMajorReview::getQualificationId)
                .map(this::getById)
                .anyMatch(q -> q != null && !Integer.valueOf(3).equals(q.getStatus()));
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
