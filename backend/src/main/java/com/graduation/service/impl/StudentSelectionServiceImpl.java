package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.dto.SelectionDTO;
import com.graduation.dto.SelectionDTO.VolunteerDTO;
import com.graduation.entity.*;
import com.graduation.vo.StudentSelectionVO;
import com.graduation.mapper.MentorAssignmentMapper;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.mapper.ProjectTopicMapper;
import com.graduation.mapper.StudentSelectionMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.service.StudentSelectionService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class StudentSelectionServiceImpl extends ServiceImpl<StudentSelectionMapper, StudentSelection> implements StudentSelectionService {

    private final OperationLogMapper operationLogMapper;
    private final MentorAssignmentMapper assignmentMapper;
    private final SysUserMapper sysUserMapper;
    private final ProjectTopicMapper projectTopicMapper;
    private final TimeNodeService timeNodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitSelection(Long studentId, SelectionDTO dto) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            throw new RuntimeException("学生用户不存在");
        }

        // 自动判定学生当前阶段，不允许学生手动指定
        String currentPhase = getCurrentPhase(studentId);
        dto.setSelectionPhase(currentPhase);

        // 第四阶段不允许学生选题
        if ("PHASE4".equals(currentPhase)) {
            throw new RuntimeException("您已进入第四阶段（手动分配阶段），请联系系管理员进行分配");
        }

        // 校验当前阶段的时间窗口是否开放
        String phaseNum = currentPhase.replace("PHASE", "");
        String phaseCode = buildNodeCode("SELECTION_" + phaseNum, student.getGrade());
        if (!isNodeOpen(phaseCode, student.getGrade())) {
            throw new RuntimeException("当前阶段已关闭，无法提交志愿");
        }

        List<VolunteerDTO> volunteers = dto.getVolunteers();
        if (volunteers == null || volunteers.isEmpty()) {
            throw new RuntimeException("至少选择一个志愿课题");
        }

        // 去重并排序
        List<VolunteerDTO> sortedVolunteers = new ArrayList<>(volunteers);
        Collections.sort(sortedVolunteers, (a, b) -> a.getOrder() - b.getOrder());

        List<StudentSelection> selections = new ArrayList<>();
        for (VolunteerDTO vol : sortedVolunteers) {
            ProjectTopic topic = projectTopicMapper.selectById(vol.getTopicId());
            if (topic == null) {
                throw new RuntimeException("课题不存在: id=" + vol.getTopicId());
            }
            if (topic.getStatus() != 1) {
                throw new RuntimeException("课题未审核通过，无法选择: " + topic.getTopicName());
            }

            StudentSelection selection = new StudentSelection();
            selection.setStudentId(studentId);
            selection.setStudentName(student.getRealName());
            selection.setStudentNo(student.getUsername());
            selection.setGrade(student.getGrade());
            selection.setMajorId(topic.getMajorId());
            selection.setMajorName(topic.getMajorName());
            selection.setTopicId(vol.getTopicId());
            selection.setTopicName(topic.getTopicName());
            selection.setTeacherId(topic.getTeacherId());
            selection.setTeacherName(topic.getTeacherName());
            selection.setVolunteerOrder(vol.getOrder());
            selection.setSelectionPhase(currentPhase);
            selection.setStatus(0); // 待确认
            selections.add(selection);
        }

        saveBatch(selections);

        log.info("学生提交志愿选择, studentId={}, phase={}, count={}", studentId, currentPhase, selections.size());
        saveOperationLog(studentId, student.getRealName(), "志愿选择", "提交" + selections.size() + "个志愿选择(阶段:" + currentPhase + ")", "STUDENT_SELECTION", studentId);
    }

    @Override
    public List<StudentSelection> getByStudentId(Long studentId) {
        return baseMapper.selectByStudentId(studentId);
    }

    @Override
    public List<StudentSelection> getByTeacherId(Long teacherId) {
        return baseMapper.selectByTeacherId(teacherId);
    }

    @Override
    public List<StudentSelection> getByTopicId(Long topicId) {
        return baseMapper.selectByTopicId(topicId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmStudent(Long studentSelectionId, Long teacherId) {
        StudentSelection selection = getById(studentSelectionId);
        if (selection == null) {
            throw new RuntimeException("选题记录不存在");
        }
        if (!selection.getTeacherId().equals(teacherId)) {
            throw new RuntimeException("无权操作此记录");
        }
        if (selection.getStatus() != 0) {
            throw new RuntimeException("该学生已处理，无需重复确认");
        }

        int currentCount = baseMapper.countByTeacherId(teacherId);
        if (currentCount >= 8) {
            throw new RuntimeException("该教师已达到最大指导学生数量上限(8人)");
        }

        selection.setStatus(1);
        updateById(selection);

        MentorAssignment assignment = new MentorAssignment();
        assignment.setStudentId(selection.getStudentId());
        assignment.setStudentName(selection.getStudentName());
        assignment.setStudentNo(selection.getStudentNo());
        assignment.setGrade(selection.getGrade());
        assignment.setTopicId(selection.getTopicId());
        assignment.setTopicName(selection.getTopicName());
        assignment.setTeacherId(selection.getTeacherId());
        assignment.setTeacherName(selection.getTeacherName());
        assignment.setAssignmentPhase(selection.getSelectionPhase());
        assignment.setAssignMethod("CONFIRM");
        assignment.setStatus(1);
        assignment.setIsPublicized(0);
        assignmentMapper.insert(assignment);

        log.info("教师确认录取学生, studentId={}, teacherId={}, topicId={}", selection.getStudentId(), teacherId, selection.getTopicId());
        saveOperationLog(teacherId, "教师", "确认录取", "确认录取学生: " + selection.getStudentName(), "STUDENT_SELECTION", selection.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectStudent(Long studentSelectionId, Long teacherId) {
        StudentSelection selection = getById(studentSelectionId);
        if (selection == null) {
            throw new RuntimeException("选题记录不存在");
        }
        if (!selection.getTeacherId().equals(teacherId)) {
            throw new RuntimeException("无权操作此记录");
        }
        if (selection.getStatus() != 0) {
            throw new RuntimeException("该学生已处理，无需重复操作");
        }

        selection.setStatus(2);
        updateById(selection);

        log.info("教师拒绝学生, studentId={}, teacherId={}", selection.getStudentId(), teacherId);
        saveOperationLog(teacherId, "教师", "拒绝录取", "拒绝学生: " + selection.getStudentName(), "STUDENT_SELECTION", selection.getId());
    }

    @Override
    public List<StudentSelectionVO> getCandidatesByTeacherId(Long teacherId) {
        List<StudentSelectionVO> list = baseMapper.selectByTeacherIdVO(teacherId);
        for (StudentSelectionVO vo : list) {
            vo.setCurrentPhase(getCurrentPhase(vo.getStudentId()));
        }
        return list;
    }

    /**
     * 获取学生当前应处的阶段（只看身份，不看时间窗口）
     *   PHASE1: 双创学生 OR 有本科导师的学生
     *   PHASE2: 普通学生（非双创、无导师）
     *   PHASE3: 提交过志愿但未被录取的学生补选
     *   PHASE4: 手动分配阶段
     */
    @Override
    public String getCurrentPhase(Long studentId) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            log.warn("getCurrentPhase: 学生不存在, studentId={}", studentId);
            return "PHASE4";
        }

        boolean isDoubleInnovation = student.getIsDoubleInnovation() != null && student.getIsDoubleInnovation() == 1;
        boolean hasAdvisor = student.getAdvisorId() != null;
        String grade = student.getGrade();

        log.info("getCurrentPhase: studentId={}, grade={}, isDoubleInnovation={}, hasAdvisor={}",
                studentId, grade, isDoubleInnovation, hasAdvisor);

        // PHASE1: 双创学生 OR 有本科导师的学生
        if (isDoubleInnovation || hasAdvisor) {
            String nodeCode = buildNodeCode("SELECTION_P1", grade);
            boolean open = isNodeOpen(nodeCode, grade);
            log.info("getCurrentPhase: PHASE1, nodeCode={}, grade={}, isOpen={}", nodeCode, grade, open);
            return "PHASE1";
        }

        // PHASE2: 普通学生第一轮选题
        if (!isDoubleInnovation && !hasAdvisor) {
            String nodeCode = buildNodeCode("SELECTION_P2", grade);
            boolean open = isNodeOpen(nodeCode, grade);
            log.info("getCurrentPhase: PHASE2, nodeCode={}, grade={}, isOpen={}", nodeCode, grade, open);
            return "PHASE2";
        }

        return "PHASE4";
    }

    /**
     * 构建节点编码，兼容新旧格式：
     *   旧格式：SELECTION_P1 / SELECTION_P2（无年级隔离）
     *   新格式：SELECTION_P1_2021 / SELECTION_P2_2021（按年级隔离）
     */
    private String buildNodeCode(String baseCode, String grade) {
        if (StrUtil.isBlank(grade)) {
            return baseCode;
        }
        // 先尝试新格式（带年级后缀）
        String codedWithGrade = baseCode + "_" + grade;
        TimeNode node = timeNodeService.getByCodeAndGrade(codedWithGrade, grade);
        if (node != null) {
            return codedWithGrade;
        }
        // 降级到旧格式（不带年级）
        return baseCode;
    }

    /**
     * 检查学生是否可以选题（身份 + 时间窗口双重判断）
     */
    @Override
    public boolean canSelect(Long studentId) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            log.warn("canSelect: 学生不存在, studentId={}", studentId);
            return false;
        }

        boolean isDoubleInnovation = student.getIsDoubleInnovation() != null && student.getIsDoubleInnovation() == 1;
        boolean hasAdvisor = student.getAdvisorId() != null;
        String grade = student.getGrade();

        log.info("canSelect: studentId={}, grade={}, isDoubleInnovation={}, hasAdvisor={}",
                studentId, grade, isDoubleInnovation, hasAdvisor);

        String nodeCode;
        if (isDoubleInnovation || hasAdvisor) {
            nodeCode = buildNodeCode("SELECTION_P1", grade);
        } else {
            nodeCode = buildNodeCode("SELECTION_P2", grade);
        }
        boolean open = isNodeOpen(nodeCode, grade);
        log.info("canSelect: nodeCode={}, grade={}, isOpen={}", nodeCode, grade, open);
        return open;
    }

    /**
     * 检查某个阶段的时间节点是否开放
     */
    private boolean isNodeOpen(String nodeCode, String grade) {
        boolean result = timeNodeService.isNodeOpen(nodeCode, grade);
        log.info("isNodeOpen: nodeCode={}, grade={}, result={}", nodeCode, grade, result);
        return result;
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
