package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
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
import com.graduation.entity.TeacherQualification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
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
    private final CacheHelper cacheHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitTopic(TopicDTO dto, Long teacherId) {
        checkTimeNode("TOPIC", null, "课题申报");

        int currentCount = countByTeacher(teacherId);
        if (currentCount >= MAX_TOPICS_PER_TEACHER) {
            throw new RuntimeException("每位教师最多提交" + MAX_TOPICS_PER_TEACHER + "个课题，当前已达上限");
        }

        SysUser teacher = sysUserMapper.selectById(teacherId);
        if (teacher == null) {
            throw new RuntimeException("教师用户不存在");
        }

        // 导师资格校验：教师需至少有一条已通过或待审的资格申请
        if (dto.getMajorId() != null) {
            List<TeacherQualification> quals = teacherQualificationService.getByTeacherId(teacherId);
            boolean hasQual = quals.stream()
                    .anyMatch(q -> q.getStatus() == 1 && q.getMajorId() != null && q.getMajorId().equals(dto.getMajorId()));
            if (!hasQual) {
                throw new RuntimeException("您尚未获得该专业的导师资格，请先提交导师资格申请并通过审核");
            }
        }

        ProjectTopic topic = new ProjectTopic();
        topic.setTopicCode("TOPIC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        topic.setTopicName(dto.getTopicName());
        topic.setMajorId(dto.getMajorId());
        topic.setMajorName(dto.getMajorName() != null ? dto.getMajorName() : "");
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
        topic.setStatus(0);
        topic.setSelectedCount(0);
        save(topic);

        // 课题提交后清空课题相关缓存（所有学生都能看见）
        cacheHelper.clearAfterCommit("availableTopics");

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

        // 审核后清空课题相关缓存
        cacheHelper.clearAfterCommit("availableTopics");

        SysUser reviewer = sysUserMapper.selectById(reviewerId);
        String reviewerName = reviewer != null ? reviewer.getRealName() : "系统";
        String actionDesc = status == 1 ? "通过" : "拒绝";
        log.info("审核课题, id={}, topicName={}, status={}, reviewer={}", id, topic.getTopicName(), status, reviewerName);
        saveOperationLog(reviewerId, reviewerName, "课题审核", "课题审核" + actionDesc + ": " + StrUtil.nullToEmpty(reason), "PROJECT_TOPIC", id);
    }

    @Override
    @Cacheable(value = "availableTopics", key = "{#majorId != null ? #majorId.toString() : 'null', #type != null ? #type : 'null', #keyword != null ? #keyword : 'null'}")
    public List<ProjectTopic> getAvailableTopics(Long majorId, String type, String keyword) {
        LambdaQueryWrapper<ProjectTopic> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectTopic::getStatus, 1);
        if (majorId != null) wrapper.eq(ProjectTopic::getMajorId, majorId);
        if (type != null && !type.isEmpty()) wrapper.eq(ProjectTopic::getTopicType, type);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(ProjectTopic::getTopicName, keyword));
        }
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTopic(Long id, Long teacherId) {
        ProjectTopic topic = getById(id);
        if (topic == null) {
            throw new RuntimeException("课题不存在");
        }
        if (!topic.getTeacherId().equals(teacherId)) {
            throw new RuntimeException("无权删除该课题");
        }
        if (topic.getStatus() != 0) {
            throw new RuntimeException("仅待审核状态的课题可以删除");
        }
        removeById(id);
        cacheHelper.clearAfterCommit("availableTopics");

        SysUser teacher = sysUserMapper.selectById(teacherId);
        log.info("删除课题, id={}, topicName={}, teacher={}", id, topic.getTopicName(), teacher != null ? teacher.getRealName() : "unknown");
        saveOperationLog(teacherId, teacher != null ? teacher.getRealName() : "unknown", "课题删除", "删除课题: " + topic.getTopicName(), "PROJECT_TOPIC", id);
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
}
