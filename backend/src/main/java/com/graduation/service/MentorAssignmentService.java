package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.entity.MentorAssignment;

import java.util.List;

public interface MentorAssignmentService extends IService<MentorAssignment> {

    /**
     * 自动分配导师（基于志愿匹配）
     */
    void autoAssign();

    /**
     * 手动分配导师
     */
    void manualAssign(Long studentId, Long oldTopicId, Long topicId, Long teacherId, String phase,
                      String adjustReason, Long operatorId, String operatorName);

    /**
     * 根据教师ID查询分配记录
     */
    List<MentorAssignment> getByTeacherId(Long teacherId);

    /**
     * 根据学生ID查询分配记录
     */
    List<MentorAssignment> getByStudentId(Long studentId);

    /**
     * 批量公示后清除缓存
     */
    boolean publicizeBatch(List<MentorAssignment> list);
}
