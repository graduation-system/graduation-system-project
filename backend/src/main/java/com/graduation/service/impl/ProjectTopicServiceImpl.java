package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.dto.TopicDTO;
import com.graduation.entity.OperationLog;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.SysUser;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.ProjectTopicMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.service.ProjectTopicService;
import com.graduation.service.TeacherQualificationService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@Service
public class ProjectTopicServiceImpl extends ServiceImpl<ProjectTopicMapper, ProjectTopic> implements ProjectTopicService {

    private static final int MAX_TOPICS_PER_TEACHER = 12;

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;
    private final TimeNodeService timeNodeService;
    private final TeacherQualificationService teacherQualificationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitTopic(TopicDTO dto, Long teacherId) {
        // 时间校验：课题申报阶段
        checkTimeNode("TOPIC_START", "TOPIC_END", null, "课题申报");

        // 检查课题数量上限
        int currentCount = countByTeacher(teacherId);
        if (currentCount >= MAX_TOPICS_PER_TEACHER) {
            throw new RuntimeException("每位教师最多提交" + MAX_TOPICS_PER_TEACHER + "个课题，当前已达上限");
        }

        SysUser teacher = sysUserMapper.selectById(teacherId);
        if (teacher == null) {
            throw new RuntimeException("教师用户不存在");
        }

        // 校验导师资格
        if (dto.getMajorId() != null && !teacherQualificationService.isQualified(teacherId, dto.getMajorId())) {
            throw new RuntimeException("您尚未获得该专业的导师资格，请先提交导师资格申请并通过审核");
        }

        ProjectTopic topic = new ProjectTopic();
        topic.setTopicCode("TOPIC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        topic.setTopicName(dto.getTopicName());
        topic.setMajorId(dto.getMajorId());
        topic.setTargetMajorIds(dto.getTargetMajorIds());
        topic.setTopicType(dto.getTopicType());
        topic.setIsEnterprise(dto.getIsEnterprise());
        topic.setEnterpriseName(dto.getEnterpriseName());
        topic.setAbstractContent(dto.getAbstractContent());
        topic.setTechRoute(dto.getTechRoute());
        topic.setExpectedResult(dto.getExpectedResult());
        topic.setDifficultyLevel(dto.getDifficultyLevel());
        topic.setTeacherId(teacherId);
        topic.setTeacherName(teacher.getRealName());
        topic.setStatus(0); // 待审核
        topic.setSelectedCount(0);
        save(topic);

        log.info("提交课题, teacherId={}, topicId={}, topicName={}", teacherId, topic.getId(), topic.getTopicName());
        saveOperationLog(teacherId, teacher.getRealName(), "课题提交", "提交新课题: " + topic.getTopicName(), "PROJECT_TOPIC", topic.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewTopic(Long id, Integer status, String reason, Long reviewerId) {
        ProjectTopic topic = getById(id);
        if (topic == null) {
            throw new RuntimeException("课题不存在");
        }
        if (topic.getStatus() != 0) {
            throw new RuntimeException("该课题已审核，无法重复操作");
        }

        topic.setStatus(status);
        topic.setRejectReason(reason);
        topic.setReviewerId(reviewerId);
        topic.setReviewTime(LocalDateTime.now());
        updateById(topic);

        SysUser reviewer = sysUserMapper.selectById(reviewerId);
        String reviewerName = reviewer != null ? reviewer.getRealName() : "系统";
        String actionDesc = status == 1 ? "通过" : "拒绝";
        log.info("审核课题, id={}, topicName={}, status={}, reviewer={}", id, topic.getTopicName(), status, reviewerName);
        saveOperationLog(reviewerId, reviewerName, "课题审核", "课题审核" + actionDesc + ": " + StrUtil.nullToEmpty(reason), "PROJECT_TOPIC", id);
    }

    @Override
    public List<ProjectTopic> getApprovedTopics() {
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectTopic::getStatus, 1);
        wrapper.orderByDesc(ProjectTopic::getCreateTime);
        return list(wrapper);
    }

    @Override
    public List<ProjectTopic> getByTeacherId(Long teacherId) {
        return baseMapper.selectByTeacherId(teacherId);
    }

    @Override
    public int countByTeacher(Long teacherId) {
        return baseMapper.countByTeacherId(teacherId);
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
