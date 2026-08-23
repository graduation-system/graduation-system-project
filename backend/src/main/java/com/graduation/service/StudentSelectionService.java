package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.dto.SelectionDTO;
import com.graduation.entity.StudentSelection;
import com.graduation.result.PageResult;
import com.graduation.vo.StudentSelectionVO;

import java.util.List;

public interface StudentSelectionService extends IService<StudentSelection> {

    /**
     * 学生提交志愿选择
     */
    void submitSelection(Long studentId, SelectionDTO dto);

    /**
     * 根据学生ID查询选择记录
     */
    List<StudentSelection> getByStudentId(Long studentId);

    /**
     * 分页查询学生的选择记录
     */
    PageResult<StudentSelection> getByStudentIdPage(Long studentId, String topicName, String teacherName,
            String majorName, String selectionPhase, Integer volunteerOrder, Integer status,
            Integer page, Integer size, String sortBy, String sortOrder);

    /**
     * 根据教师ID查询选择记录
     */
    List<StudentSelection> getByTeacherId(Long teacherId);

    /**
     * 根据课题ID查询选择记录
     */
    List<StudentSelection> getByTopicId(Long topicId);

    /**
     * 教师确认录取学生
     */
    void confirmStudent(Long studentSelectionId, Long teacherId);

    /**
     * 教师拒绝学生
     */
    void rejectStudent(Long studentSelectionId, Long teacherId);

    /**
     * 查询某教师课题的候选学生列表
     */
    List<StudentSelectionVO> getCandidatesByTeacherId(Long teacherId);

    /**
     * 分页查询某教师课题的候选学生列表
     */
    PageResult<StudentSelectionVO> getCandidatesByTeacherIdPage(
            Long teacherId, String studentName, String studentNo, String topicName,
            Integer isDoubleInnovation, String selectionPhase,
            Integer page, Integer size, String sortBy, String sortOrder);

    /**
     * 获取学生当前应处的阶段（PHASE1-PHASE4）
     * 规则：
     *   PHASE1: 2021级且(双创学生 OR 已分配过导师)
     *   PHASE2: 2021级且未参与PHASE1
     *   PHASE3: 前两阶段未分配到导师
     *   PHASE4: 仍未解决，进入手动分配
     *   2022级同理，但时间节点不同
     */
    String getCurrentPhase(Long studentId);

    /**
     * 检查学生是否可以选题（有开放阶段且未分配成功）
     */
    boolean canSelect(Long studentId);

    /**
     * 获取选题状态详情，包含锁定原因
     */
    String getCanSelectReason(Long studentId);
}
