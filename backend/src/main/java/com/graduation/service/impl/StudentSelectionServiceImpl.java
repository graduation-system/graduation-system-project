package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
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
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Async;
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
    private final CacheHelper cacheHelper;
    private final StudentSelectionMapper studentSelectionMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitSelection(Long studentId, SelectionDTO dto) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            throw new RuntimeException("学生用户不存在");
        }

        String currentPhase = getCurrentPhase(studentId);
        dto.setSelectionPhase(currentPhase);

        if ("PHASE4".equals(currentPhase)) {
            throw new RuntimeException("您已进入第四阶段（手动分配阶段），请联系系管理员进行分配");
        }

        String phaseNum = currentPhase.replace("PHASE", "");
        String phaseCode = buildNodeCode("SELECTION_P" + phaseNum, student.getGrade());
        if (!isNodeOpen(phaseCode, student.getGrade())) {
            throw new RuntimeException("当前阶段已关闭，无法提交志愿");
        }

        List<VolunteerDTO> volunteers = dto.getVolunteers();
        if (volunteers == null || volunteers.isEmpty()) {
            throw new RuntimeException("至少选择一个志愿课题");
        }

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
            selection.setStatus(0);
            selections.add(selection);
        }

        saveBatch(selections);

        // 提交后更新涉及课题的已选人数
        for (StudentSelection s : selections) {
            updateSelectedCount(s.getTopicId());
        }

        // 清除该学生缓存 + 对应教师的 candidates 缓存（事务提交后执行）
        cacheHelper.evictAfterCommit("mySelections", String.valueOf(studentId));
        cacheHelper.evictAfterCommit("myPhase", "current_" + studentId);
        cacheHelper.evictAfterCommit("myPhase", "can_" + studentId);
        for (StudentSelection s : selections) {
            if (s.getTeacherId() != null) {
                cacheHelper.evictAfterCommit("candidates", String.valueOf(s.getTeacherId()));
            }
        }

        log.info("学生提交志愿选择, studentId={}, phase={}, count={}", studentId, currentPhase, selections.size());
        saveOperationLog(studentId, student.getRealName(), "志愿选择", "提交" + selections.size() + "个志愿选择(阶段:" + currentPhase + ")", "STUDENT_SELECTION", studentId);
    }

    @Override
    @Cacheable(value = "mySelections", key = "#studentId")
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

        // 检查该学生是否已经被任何导师录取
        int assignedCount = baseMapper.countStudentAssigned(selection.getStudentId());
        if (assignedCount > 0) {
            throw new RuntimeException("该学生已被录取，无法重复确认");
        }

        int currentCount = baseMapper.countByTeacherId(teacherId);
        if (currentCount >= 8) {
            throw new RuntimeException("该教师已达到最大指导学生数量上限(8人)");
        }

        int updated = baseMapper.confirmStudent(studentSelectionId, teacherId);
        if (updated == 0) {
            throw new RuntimeException("该学生已被其他老师录取或状态已变更");
        }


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

        // 只清该学生和该教师的缓存（事务提交后执行）
        Long sid = selection.getStudentId();
        cacheHelper.evictAfterCommit("mySelections", String.valueOf(sid));
        cacheHelper.evictAfterCommit("myPhase", "current_" + sid);
        cacheHelper.evictAfterCommit("myPhase", "can_" + sid);
        cacheHelper.evictAfterCommit("candidates", String.valueOf(teacherId));
        // 课题的已选人数变化，影响可用课题列表
        cacheHelper.clearAfterCommit("availableTopics");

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

        // 只清该学生和该教师的缓存（事务提交后执行）
        Long sid = selection.getStudentId();
        cacheHelper.evictAfterCommit("mySelections", String.valueOf(sid));
        cacheHelper.evictAfterCommit("myPhase", "current_" + sid);
        cacheHelper.evictAfterCommit("myPhase", "can_" + sid);
        cacheHelper.evictAfterCommit("candidates", String.valueOf(teacherId));
        // 课题的已选人数变化，影响可用课题列表
        cacheHelper.clearAfterCommit("availableTopics");

        log.info("教师拒绝学生, studentId={}, teacherId={}", selection.getStudentId(), teacherId);
        saveOperationLog(teacherId, "教师", "拒绝录取", "拒绝学生: " + selection.getStudentName(), "STUDENT_SELECTION", selection.getId());
    }

    @Override
    @Cacheable(value = "candidates", key = "#teacherId")
    public List<StudentSelectionVO> getCandidatesByTeacherId(Long teacherId) {
        List<StudentSelectionVO> list = baseMapper.selectByTeacherIdVO(teacherId);
        for (StudentSelectionVO vo : list) {
            vo.setCurrentPhase(getCurrentPhase(vo.getStudentId()));
        }
        return list;
    }

    @Override
    @Cacheable(value = "myPhase", key = "'current_' + #studentId")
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

        String result = "PHASE4";

        if (isDoubleInnovation || hasAdvisor) {
            String nodeCode = buildNodeCode("SELECTION_P1", grade);
            boolean open = isNodeOpen(nodeCode, grade);
            log.info("getCurrentPhase: PHASE1, nodeCode={}, grade={}, isOpen={}", nodeCode, grade, open);
            result = "PHASE1";
        }

        List<StudentSelection> list = studentSelectionMapper.selectList(new LambdaQueryWrapper<StudentSelection>().eq(StudentSelection::getStudentId, studentId));

        if(list==null || list.isEmpty()) {
            result = "PHASE3";
        }

        List<Integer> statusList = list.stream().map(StudentSelection::getStatus).toList();

        boolean flag = false;
        for (Integer status : statusList) {
            if(status==1){
                flag=true;
                break;
            }
        }

        // 如果存在一条已经被录取的数据就是阶段2
        if (!isDoubleInnovation && !hasAdvisor && flag) {
            String nodeCode = buildNodeCode("SELECTION_P2", grade);
            boolean open = isNodeOpen(nodeCode, grade);
            log.info("getCurrentPhase: PHASE2, nodeCode={}, grade={}, isOpen={}", nodeCode, grade, open);
            result = "PHASE2";
        }

        if(!isDoubleInnovation && !hasAdvisor && !flag) {
            String nodeCode = buildNodeCode("SELECTION_P3", grade);
            boolean open = isNodeOpen(nodeCode, grade);
            log.info("getCurrentPhase: PHASE3, nodeCode={}, grade={}, isOpen={}", nodeCode, grade, open);
            result = "PHASE3";
        }

        return result;
    }

    private String buildNodeCode(String baseCode, String grade) {
        if (StrUtil.isBlank(grade)) {
            return baseCode;
        }
        String codedWithGrade = baseCode + "_" + grade;
        TimeNode node = timeNodeService.getByCodeAndGrade(codedWithGrade, grade);
        if (node != null) {
            return codedWithGrade;
        }
        return baseCode;
    }

    @Override
    @Cacheable(value = "myPhase", key = "'can_' + #studentId")
    public boolean canSelect(Long studentId) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            log.info("[CAN-SELECT] studentId={} NOT FOUND", studentId);
            return false;
        }

        // 如果该学生已经在任何阶段提交过志愿，则不允许继续选题
        LambdaQueryWrapper<StudentSelection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentSelection::getStudentId, studentId);
        long count = count(wrapper);
        log.info("[CAN-SELECT] studentId={}, grade={}, isDoubleInnovation={}, advisorId={}, existingSelectionCount={}",
                studentId, student.getGrade(), student.getIsDoubleInnovation(), student.getAdvisorId(), count);
        if (count > 0) {
            log.info("[CAN-SELECT] studentId={} has {} selections, returning false", studentId, count);
            return false;
        }

        boolean isDoubleInnovation = student.getIsDoubleInnovation() != null && student.getIsDoubleInnovation() == 1;
        boolean hasAdvisor = student.getAdvisorId() != null;
        String grade = student.getGrade();

        // 用 getCurrentPhase 确定学生当前处于哪个阶段
        String phase = getCurrentPhase(studentId);
        log.info("[CAN-SELECT] studentId={}, currentPhase={}", studentId, phase);

        // 根据当前阶段构建对应的节点编码并检查开放状态
        String nodeCode = buildNodeCode("SELECTION_P" + phase.replace("PHASE", ""), grade);
        log.info("[CAN-SELECT] checking node: nodeCode='{}', grade='{}'", nodeCode, grade);
        boolean open = isNodeOpen(nodeCode, grade);
        log.info("[CAN-SELECT] nodeCode='{}', isNodeOpen={}, returning {}", nodeCode, open, open);
        return open;
    }

    private boolean isNodeOpen(String nodeCode, String grade) {
        boolean result = timeNodeService.isNodeOpen(nodeCode, grade);
        log.info("isNodeOpen: nodeCode={}, grade={}, result={}", nodeCode, grade, result);
        return result;
    }

    /**
     * 重新计算指定课题的已选人数（只要学生选了就算，不管status）并更新到 project_topic 表
     */
    @Async("asyncExecutor")
    public void updateSelectedCount(Long topicId) {
        int count = baseMapper.countSelectedStudentsByTopicId(topicId);
        ProjectTopic topic = projectTopicMapper.selectById(topicId);
        log.info("[SELECTED-COUNT-ASYNC] topicId={}, oldCount={}, newCount={}", topicId, topic != null ? topic.getSelectedCount() : "null", count);
        if (topic != null) {
            topic.setSelectedCount(count);
            projectTopicMapper.updateById(topic);
        }
    }

    @Override
    public String getCanSelectReason(Long studentId) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            log.info("[CAN-REASON] studentId={} NOT FOUND", studentId);
            return "closed";
        }

        boolean isDoubleInnovation = student.getIsDoubleInnovation() != null && student.getIsDoubleInnovation() == 1;
        boolean hasAdvisor = student.getAdvisorId() != null;
        String grade = student.getGrade();

        log.info("[CAN-REASON] studentId={}, grade={}, isDoubleInnovation={}, advisorId={}",
                studentId, grade, isDoubleInnovation, hasAdvisor);

        // 检查是否已提交过志愿 → 锁定
        LambdaQueryWrapper<StudentSelection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentSelection::getStudentId, studentId);
        long count = count(wrapper);
        log.info("[CAN-REASON] existingSelectionCount={}", count);
        if (count > 0) {
            log.info("[CAN-REASON] studentId={} has selections, returning 'submitted'", studentId);
            return "submitted";
        }

        // 检查当前阶段对应的时间节点是否开放
        String phase = getCurrentPhase(studentId);
        String nodeCode = buildNodeCode("SELECTION_P" + phase.replace("PHASE", ""), grade);
        log.info("[CAN-REASON] currentPhase={}, checking nodeCode='{}', grade='{}'", phase, nodeCode, grade);
        boolean open = isNodeOpen(nodeCode, grade);
        log.info("[CAN-REASON] nodeCode='{}', isNodeOpen={}, returning {}", nodeCode, open, open ? null : "closed");
        if (!open) {
            return "closed";
        }
        return null;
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
