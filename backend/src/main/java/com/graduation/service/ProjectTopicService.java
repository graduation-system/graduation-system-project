package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.dto.TopicDTO;
import com.graduation.entity.ProjectTopic;
import com.graduation.entity.SysUser;
import com.graduation.result.PageResult;

import java.util.List;

public interface ProjectTopicService extends IService<ProjectTopic> {

    /**
     * 提交课题
     */
    void submitTopic(TopicDTO dto, Long teacherId);

    /**
     * 审核课题
     */
    void reviewTopic(Long id, Long majorId, Integer status, String reason, String rejectAttachmentPath, Long reviewerId);

    /**
     * 获取所有已审核通过的课题（带类型和关键词过滤）
     */
    List<ProjectTopic> getAvailableTopics(String type, String keyword);

    /**
     * 分页获取所有已审核通过的课题（支持多条件查询）
     */
    PageResult<ProjectTopic> getAvailableTopicsPage(String topicName, String targetMajorName, 
            String topicType, Integer isEnterprise, String teacherName, Integer page, Integer size);

    /**
     * 分页获取当前学生可见的已审核课题（按学生专业和年级过滤）。
     */
    PageResult<ProjectTopic> getAvailableTopicsPageForStudent(SysUser student, String topicName,
            String targetMajorName, String topicType, Integer isEnterprise, String teacherName,
            Integer page, Integer size);

    /**
     * 获取指定导师名下已审核通过的课题，可按课题名称或编号检索。
     */
    List<ProjectTopic> getAvailableTopicsByTeacher(Long teacherId, String keyword);

    List<ProjectTopic> getAvailableTopicsByTeacherForStudent(Long teacherId, Long studentId, String keyword);

    /**
     * 根据教师ID查询课题列表
     */
    List<ProjectTopic> getByTeacherId(Long teacherId);

    /**
     * 统计教师的课题数量
     */
    int countByTeacher(Long teacherId);

    /**
     * 撤销课题申报（待审核或不通过状态可撤销）
     */
    void withdrawTopic(Long id, Long teacherId);
}
