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
     * 获取所有已审核通过的课题
     */
    List<ProjectTopic> getApprovedTopics();

    /**
     * 根据教师ID查询课题列表
     */
    List<ProjectTopic> getByTeacherId(Long teacherId);

    /**
     * 统计教师的课题数量
     */
    int countByTeacher(Long teacherId);
}
