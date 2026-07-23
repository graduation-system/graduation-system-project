package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.dto.TopicDTO;
import com.graduation.entity.ProjectTopic;

import java.util.List;

public interface ProjectTopicService extends IService<ProjectTopic> {

    /**
     * 提交课题
     */
    void submitTopic(TopicDTO dto, Long teacherId);

    /**
     * 审核课题
     */
    void reviewTopic(Long id, Integer status, String reason, Long reviewerId);

    /**
     * 获取所有已审核通过的课题（带 majorId/type/keyword 过滤）
     */
    List<ProjectTopic> getAvailableTopics(Long majorId, String type, String keyword);

    /**
     * 根据教师ID查询课题列表
     */
    List<ProjectTopic> getByTeacherId(Long teacherId);

    /**
     * 统计教师的课题数量
     */
    int countByTeacher(Long teacherId);

    /**
     * 删除课题（仅待审核状态可删）
     */
    void deleteTopic(Long id, Long teacherId);
}
