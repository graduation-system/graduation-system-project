package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.dto.QualificationDTO;
import com.graduation.entity.TeacherQualification;

import java.util.List;

public interface TeacherQualificationService extends IService<TeacherQualification> {

    /**
     * 提交教师资格审核
     */
    void submitQualification(QualificationDTO dto, Long teacherId);

    /**
     * 审核教师资格
     */
    void review(Long id, Long majorId, Integer status, String reason, String rejectAttachmentPath, Long reviewerId);

    /**
     * 撤销资格申报（待审核或不通过状态可撤销）
     */
    void withdrawQualification(Long id, Long teacherId);

    /**
     * 根据教师ID查询资格记录
     */
    List<TeacherQualification> getByTeacherId(Long teacherId);

    /**
     * 判断教师是否有资格指导该专业
     */
    boolean isQualified(Long teacherId, Long majorId);
}
