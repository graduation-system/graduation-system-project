package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.dto.TopicDTO;
import com.graduation.entity.OperationLog;
import com.graduation.entity.Organization;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.SysUser;
import com.graduation.entity.TeacherQualification;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.OrganizationMapper;
import com.graduation.mapper.ProjectTopicMapper;
import com.graduation.mapper.ProjectTopicMajorReviewMapper;
import com.graduation.entity.ProjectTopicMajorReview;
import com.graduation.mapper.SysUserMapper;
import com.graduation.result.PageResult;
import com.graduation.service.ProjectTopicService;
import com.graduation.service.TeacherQualificationService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class ProjectTopicServiceImpl extends ServiceImpl<ProjectTopicMapper, ProjectTopic> implements ProjectTopicService {

    private static final int MAX_TOPICS_PER_TEACHER = 12;
    private static final Set<String> ALLOWED_TOPIC_TYPES = Set.of("DESIGN", "THEORY", "APPLICATION", "OTHER");

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;
    private final OrganizationMapper organizationMapper;
    private final TimeNodeService timeNodeService;
    private final TeacherQualificationService teacherQualificationService;
    private final CacheHelper cacheHelper;
    private final ProjectTopicMajorReviewMapper topicMajorReviewMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitTopic(TopicDTO dto, Long teacherId) {
        checkTimeNode("TOPIC", null, "课题申报");
        validateTopic(dto);

        SysUser teacher = sysUserMapper.selectByIdForUpdate(teacherId);
        if (teacher == null) {
            throw new RuntimeException("教师用户不存在");
        }
        if (!hasRole(teacher, "TEACHER") || !Integer.valueOf(1).equals(teacher.getStatus())) {
            throw new RuntimeException("教师用户未启用或不具备教师角色");
        }

        int currentCount = countByTeacher(teacherId);
        if (currentCount >= MAX_TOPICS_PER_TEACHER) {
            throw new RuntimeException("每位教师最多提交" + MAX_TOPICS_PER_TEACHER + "个课题，当前已达上限");
        }

        List<Long> targetMajorIds = parseMajorIds(dto.getTargetMajorIds());
        if (targetMajorIds.isEmpty()) {
            throw new RuntimeException("请至少选择一个面向专业");
        }
        if (dto.getTargetGrade() == null || dto.getTargetGrade().isBlank()) {
            throw new RuntimeException("请输入面向年级");
        }

        validateTeacherQualifications(teacherId, targetMajorIds);
        Map<Long, Organization> majors = getValidMajors(targetMajorIds);

        ProjectTopic topic = new ProjectTopic();
        topic.setTopicCode("TOPIC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        topic.setTopicName(dto.getTopicName().trim());
        topic.setTargetGrade(dto.getTargetGrade().trim());
        topic.setTargetMajorIds(joinIds(targetMajorIds));
        topic.setTargetMajorNames(targetMajorIds.stream().map(id -> majors.get(id).getName()).collect(Collectors.joining(",")));
        boolean enterprise = Integer.valueOf(1).equals(dto.getIsEnterprise());
        topic.setTopicType(dto.getTopicType().trim());
        topic.setIsEnterprise(enterprise ? 1 : 0);
        topic.setEnterpriseName(enterprise ? dto.getEnterpriseName().trim() : null);
        topic.setEnterpriseAttachmentPath(enterprise ? trimToNull(dto.getEnterpriseAttachmentPath()) : null);
        topic.setAttachmentPath(trimToNull(dto.getAttachmentPath()));
        // abstract_content 在现有数据库中为 NOT NULL，未填写时存空字符串即可，无需改表结构。
        topic.setAbstractContent(dto.getAbstractContent() == null ? "" : dto.getAbstractContent().trim());
        topic.setTechRoute(trimToNull(dto.getTechRoute()));
        topic.setExpectedResult(trimToNull(dto.getExpectedResult()));
        topic.setTeacherId(teacherId);
        topic.setTeacherName(teacher.getRealName());
        topic.setStatus(0);
        topic.setSelectedCount(0);
        save(topic);
        for (Long majorId : targetMajorIds) { Organization major = majors.get(majorId); ProjectTopicMajorReview review = new ProjectTopicMajorReview(); review.setTopicId(topic.getId()); review.setMajorId(majorId); review.setMajorName(major.getName()); review.setDepartmentId(major.getParentId()); review.setStatus(0); topicMajorReviewMapper.insert(review); }

        cacheHelper.clearAfterCommit("availableTopics");

        log.info("提交课题, teacherId={}, topicId={}, topicName={}", teacherId, topic.getId(), topic.getTopicName());
        saveOperationLog(teacherId, teacher.getRealName(), "课题提交", "提交新课题: " + topic.getTopicName(), "PROJECT_TOPIC", topic.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewTopic(Long id, Long majorId, Integer status, String reason, String rejectAttachmentPath, Long reviewerId) {
        if (majorId == null) throw new RuntimeException("请选择要审核的专业");
        if (status == null || (status != 1 && status != 2)) throw new RuntimeException("审核状态不正确");
        SysUser reviewerForRoleCheck = sysUserMapper.selectById(reviewerId);
        if (reviewerForRoleCheck == null
                || !Integer.valueOf(1).equals(reviewerForRoleCheck.getStatus())
                || (!hasRole(reviewerForRoleCheck, "COLLEGE_ADMIN")
                && !hasRole(reviewerForRoleCheck, "DEPT_ADMIN"))) {
            throw new RuntimeException("Reviewer is not an active administrator");
        }
        // 与志愿提交/确认/手动分配共用课题行锁，避免审核状态与选题写入交叉覆盖。
        ProjectTopic topic=baseMapper.selectByIdForUpdate(id); if(topic==null) throw new RuntimeException("课题不存在"); if(topic.getStatus()!=null && topic.getStatus()==3) throw new RuntimeException("该课题已撤销，不能再审核");
        List<ProjectTopicMajorReview> rs=topicMajorReviewMapper.selectByTopicId(id); ProjectTopicMajorReview target=rs.stream().filter(r->majorId==null||majorId.equals(r.getMajorId())).findFirst().orElse(null);
        if(target==null) throw new RuntimeException("该课题不面向此专业"); SysUser reviewer=sysUserMapper.selectById(reviewerId); boolean college=hasRole(reviewer, "COLLEGE_ADMIN");
        if(!college&&(reviewer==null||reviewer.getOrgId()==null||!reviewer.getOrgId().equals(target.getDepartmentId()))) throw new RuntimeException("无权审核该专业的课题"); if(target.getStatus()!=0) throw new RuntimeException("该专业已审核，无法重复操作");
        target.setStatus(status); target.setRejectReason(reason); target.setRejectAttachmentPath(status==2?rejectAttachmentPath:null); target.setReviewerId(reviewerId); target.setReviewTime(LocalDateTime.now()); topicMajorReviewMapper.updateById(target); refreshTopicSummary(topic); cacheHelper.clearAfterCommit("availableTopics");
        saveOperationLog(reviewerId,reviewer!=null?reviewer.getRealName():"系统","课题审核","课题"+target.getMajorName()+"审核"+(status==1?"通过":"拒绝")+": "+StrUtil.nullToEmpty(reason),"PROJECT_TOPIC",id);
    }
    private void refreshTopicSummary(ProjectTopic topic) { List<ProjectTopicMajorReview> rs=topicMajorReviewMapper.selectByTopicId(topic.getId()); boolean pass=rs.stream().anyMatch(r->r.getStatus()==1), pending=rs.stream().anyMatch(r->r.getStatus()==0), rejected=rs.stream().anyMatch(r->r.getStatus()==2); topic.setStatus(pass && (pending || rejected) ? 4 : (pending ? 0 : (pass ? 1 : 2))); topic.setRejectReason(rs.stream().filter(r->r.getStatus()==2&&r.getRejectReason()!=null).map(ProjectTopicMajorReview::getRejectReason).findFirst().orElse(null)); topic.setReviewTime(rs.stream().filter(r->r.getReviewTime()!=null).map(ProjectTopicMajorReview::getReviewTime).max(LocalDateTime::compareTo).orElse(null)); updateById(topic); }

    @Override
    @Cacheable(value = "availableTopics", key = "new org.springframework.cache.interceptor.SimpleKey(#type, #keyword)")
    public List<ProjectTopic> getAvailableTopics(String type, String keyword) {
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ProjectTopic::getStatus, 1, 4).exists("SELECT 1 FROM project_topic_major_review r WHERE r.topic_id = project_topic.id AND r.status = 1");
        if (type != null && !type.isEmpty()) {
            wrapper.eq(ProjectTopic::getTopicType, type);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(ProjectTopic::getTopicName, keyword));
        }
        wrapper.orderByDesc(ProjectTopic::getCreateTime);
        return list(wrapper);
    }

    @Override
    @Cacheable(value = "availableTopics", key = "new org.springframework.cache.interceptor.SimpleKey('teacher', #teacherId, #keyword)")
    public List<ProjectTopic> getAvailableTopicsByTeacher(Long teacherId, String keyword) {
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ProjectTopic::getStatus, 1, 4)
                .eq(ProjectTopic::getTeacherId, teacherId);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(ProjectTopic::getTopicName, keyword)
                    .or().like(ProjectTopic::getTopicCode, keyword));
        }
        wrapper.orderByDesc(ProjectTopic::getCreateTime);
        return list(wrapper);
    }

    private void validateTopic(TopicDTO dto) {
        if (dto == null) throw new RuntimeException("课题申报数据不能为空");
        requireText(dto.getTopicName(), "请输入课题名称");
        requireText(dto.getTargetGrade(), "请输入面向年级");
        requireText(dto.getTopicType(), "请选择课题类型");
        if (dto.getAbstractContent() != null && !dto.getAbstractContent().isBlank()) {
            int abstractLength = dto.getAbstractContent().trim().length();
            if (abstractLength < 200) {
                throw new RuntimeException("研究内容摘要不少于200字");
            }
            if (abstractLength > 500) {
                throw new RuntimeException("研究内容摘要不能超过500字");
            }
        }
        if (!ALLOWED_TOPIC_TYPES.contains(dto.getTopicType().trim())) {
            throw new RuntimeException("课题类型不正确");
        }
        if (dto.getTopicName().trim().length() > 200) {
            throw new RuntimeException("课题名称长度不能超过200个字符");
        }
        if (!dto.getTargetGrade().trim().matches("\\d{4}")) {
            throw new RuntimeException("面向年级格式不正确");
        }
        if (dto.getIsEnterprise() != null && dto.getIsEnterprise() != 0 && dto.getIsEnterprise() != 1) {
            throw new RuntimeException("校企协同标志不正确");
        }
        if (Integer.valueOf(1).equals(dto.getIsEnterprise())) {
            requireText(dto.getEnterpriseName(), "校企协同课题必须填写企业名称");
            if (dto.getEnterpriseName().trim().length() > 200) {
                throw new RuntimeException("企业名称长度不能超过200个字符");
            }
        }
    }

    private void requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new RuntimeException(message);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Override
    public List<ProjectTopic> getAvailableTopicsByTeacherForStudent(Long teacherId, Long studentId, String keyword) {
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ProjectTopic::getStatus, 1, 4)
                .eq(ProjectTopic::getTeacherId, teacherId)
                .apply("NOT EXISTS (SELECT 1 FROM student_selection ss "
                        + "WHERE ss.topic_id = project_topic.id AND ss.status = 1 AND ss.student_id <> {0})", studentId)
                .apply("NOT EXISTS (SELECT 1 FROM mentor_assignment ma "
                        + "WHERE ma.topic_id = project_topic.id AND ma.status IN (1, 2, 3) AND ma.student_id <> {0})", studentId);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(ProjectTopic::getTopicName, keyword)
                    .or().like(ProjectTopic::getTopicCode, keyword));
        }
        wrapper.orderByDesc(ProjectTopic::getCreateTime);
        return list(wrapper);
    }

    @Override
    public PageResult<ProjectTopic> getAvailableTopicsPage(String topicName, String targetMajorName,
                                                            String topicType, Integer isEnterprise, String teacherName,
                                                            Integer page, Integer size) {
        page = page == null ? 1 : Math.max(page, 1);
        size = size == null ? 10 : Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ProjectTopic::getStatus, 1, 4).exists("SELECT 1 FROM project_topic_major_review r WHERE r.topic_id = project_topic.id AND r.status = 1");
        
        if (topicName != null && !topicName.isEmpty()) {
            wrapper.like(ProjectTopic::getTopicName, topicName);
        }
        if (targetMajorName != null && !targetMajorName.isEmpty()) {
            wrapper.like(ProjectTopic::getTargetMajorNames, targetMajorName);
        }
        if (topicType != null && !topicType.isEmpty()) {
            wrapper.eq(ProjectTopic::getTopicType, topicType);
        }
        if (isEnterprise != null) {
            wrapper.eq(ProjectTopic::getIsEnterprise, isEnterprise);
        }
        if (teacherName != null && !teacherName.isEmpty()) {
            wrapper.like(ProjectTopic::getTeacherName, teacherName);
        }
        
        wrapper.orderByDesc(ProjectTopic::getCreateTime);
        
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<ProjectTopic> pageParam = 
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<ProjectTopic> result = page(pageParam, wrapper);
        
        return new PageResult<>(result.getTotal(), result.getRecords(), result.getCurrent(), result.getSize());
    }

    @Override
    public PageResult<ProjectTopic> getAvailableTopicsPageForStudent(SysUser student, String topicName,
                                                                      String targetMajorName, String topicType,
                                                                      Integer isEnterprise, String teacherName,
                                                                      Integer page, Integer size) {
        page = page == null ? 1 : Math.max(page, 1);
        size = size == null ? 10 : Math.min(Math.max(size, 1), 100);
        if (student == null || student.getOrgId() == null || student.getGrade() == null
                || student.getGrade().isBlank()) {
            return new PageResult<>(0L, java.util.Collections.emptyList(), page, size);
        }
        Organization studentMajor = organizationMapper.selectById(student.getOrgId());
        if (studentMajor == null || !"MAJOR".equals(studentMajor.getOrgType())) {
            return new PageResult<>(0L, java.util.Collections.emptyList(), page, size);
        }

        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        // 班级在当前组织表中被建成多个同名 MAJOR 节点；按院系+专业名匹配，避免只对某一个班级可见。
        wrapper.in(ProjectTopic::getStatus, 1, 4)
                // 以已录取记录为准，不能用可能遗留的 selected_count 过滤待审核志愿。
                .notExists("SELECT 1 FROM student_selection ss WHERE ss.topic_id = project_topic.id AND ss.status = 1")
                // New topics are grade-scoped; historical topics without a grade remain compatible.
                .apply("EXISTS (SELECT 1 FROM project_topic_major_review r " +
                        "JOIN organization reviewed_major ON reviewed_major.id = r.major_id " +
                        "WHERE r.topic_id = project_topic.id AND r.status = 1 " +
                        "AND reviewed_major.org_type = 'MAJOR' AND reviewed_major.parent_id = {0} " +
                        "AND TRIM(reviewed_major.name) = {1})",
                        studentMajor.getParentId(), studentMajor.getName().trim())
                .and(w -> w.isNull(ProjectTopic::getTargetGrade)
                        .or().eq(ProjectTopic::getTargetGrade, "")
                        .or().eq(ProjectTopic::getTargetGrade, student.getGrade().trim()));

        if (topicName != null && !topicName.isBlank()) {
            wrapper.like(ProjectTopic::getTopicName, topicName.trim());
        }
        if (targetMajorName != null && !targetMajorName.isBlank()) {
            wrapper.like(ProjectTopic::getTargetMajorNames, targetMajorName.trim());
        }
        if (topicType != null && !topicType.isBlank()) {
            wrapper.eq(ProjectTopic::getTopicType, topicType);
        }
        if (isEnterprise != null) {
            wrapper.eq(ProjectTopic::getIsEnterprise, isEnterprise);
        }
        if (teacherName != null && !teacherName.isBlank()) {
            wrapper.like(ProjectTopic::getTeacherName, teacherName.trim());
        }
        wrapper.orderByDesc(ProjectTopic::getCreateTime);

        Page<ProjectTopic> result = page(new Page<>(page, size), wrapper);
        return new PageResult<>(result.getTotal(), result.getRecords(), result.getCurrent(), result.getSize());
    }

    @Override
    public List<ProjectTopic> getByTeacherId(Long teacherId) {
        return baseMapper.selectByTeacherId(teacherId);
    }

    @Override
    public int countByTeacher(Long teacherId) {
        return baseMapper.countByTeacherId(teacherId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawTopic(Long id, Long teacherId) {
        // 与学生提交/确认/手动分配共用课题行锁，撤销后不会再插入该课题的待确认志愿。
        ProjectTopic topic = baseMapper.selectByIdForUpdate(id);
        if (topic == null) {
            throw new RuntimeException("课题不存在");
        }
        if (!topic.getTeacherId().equals(teacherId)) {
            throw new RuntimeException("无权撤销该课题申报");
        }
        if (topic.getStatus() != 0 && topic.getStatus() != 2) {
            throw new RuntimeException("仅待审核或不通过状态的课题可以撤销申报");
        }
        if (topic.getSelectedCount() != null && topic.getSelectedCount() > 0) {
            throw new RuntimeException("已有学生选择该课题，无法撤销申报");
        }

        topic.setStatus(3);
        updateById(topic);
        cacheHelper.clearAfterCommit("availableTopics");

        SysUser teacher = sysUserMapper.selectById(teacherId);
        log.info("撤销课题申报, id={}, topicName={}, teacher={}", id, topic.getTopicName(), teacher != null ? teacher.getRealName() : "unknown");
        saveOperationLog(teacherId, teacher != null ? teacher.getRealName() : "unknown", "课题撤销", "撤销课题申报: " + topic.getTopicName(), "PROJECT_TOPIC", id);
    }

    private void validateTeacherQualifications(Long teacherId, List<Long> targetMajorIds) {
        boolean allQualified = targetMajorIds.stream()
                .allMatch(majorId -> teacherQualificationService.isQualified(teacherId, majorId));
        if (!allQualified) {
            throw new RuntimeException("面向专业只能选择已审核通过导师资格的专业");
        }
    }

    private Map<Long, Organization> getValidMajors(Collection<Long> majorIds) {
        Map<Long, Organization> majors = organizationMapper.selectBatchIds(majorIds).stream()
                .filter(org -> "MAJOR".equals(org.getOrgType()) && Integer.valueOf(1).equals(org.getStatus()))
                .collect(Collectors.toMap(Organization::getId, Function.identity()));
        if (majors.size() != majorIds.size()) {
            throw new RuntimeException("所选面向专业不存在或已停用");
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
                throw new RuntimeException("面向专业参数格式不正确");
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

    private boolean hasRole(SysUser user, String role) {
        if (user == null || user.getRoleCodes() == null) {
            return false;
        }
        return java.util.Arrays.stream(user.getRoleCodes().split(","))
                .map(String::trim)
                .anyMatch(role::equals);
    }
}
