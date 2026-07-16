package com.graduation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.dto.DoubleInnovationApplyDTO;
import com.graduation.entity.DoubleInnovationApplication;
import com.graduation.entity.SysUser;
import com.graduation.mapper.DoubleInnovationApplicationMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.service.DoubleInnovationService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class DoubleInnovationServiceImpl extends ServiceImpl<DoubleInnovationApplicationMapper,DoubleInnovationApplication> implements DoubleInnovationService {

    private final DoubleInnovationApplicationMapper applicationMapper;
    private final SysUserMapper sysUserMapper;
    private final TimeNodeService timeNodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void apply(DoubleInnovationApplyDTO dto, SysUser student) {
        // 时间校验：双创立项申请阶段
        checkTimeNode("DOUBLE_START", "DOUBLE_END", student.getGrade(), "双创立项申请");

        // 检查是否已有待审或已通过记录
        LambdaQueryWrapper<DoubleInnovationApplication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DoubleInnovationApplication::getStudentId, student.getId());
        wrapper.in(DoubleInnovationApplication::getStatus, 0, 1);
        DoubleInnovationApplication existing = applicationMapper.selectOne(wrapper);
        if (existing != null) {
            throw new RuntimeException("您已有待审核或已通过的双创申请，请勿重复提交");
        }

        DoubleInnovationApplication app = new DoubleInnovationApplication();
        app.setStudentId(student.getId());
        app.setStudentName(student.getRealName());
        app.setStudentNo(student.getUsername());
        app.setGrade(student.getGrade());
        app.setReason(dto.getReason());
        app.setAchievements(dto.getAchievements());
        app.setAttachmentPath(dto.getAttachmentPath());
        app.setStatus(0); // 待审核
        applicationMapper.insert(app);

        log.info("提交双创立项申请, studentId={}, appId={}", student.getId(), app.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, Integer status, String reason, Long reviewerId) {
        DoubleInnovationApplication app = applicationMapper.selectById(id);
        if (app == null) {
            throw new RuntimeException("申请记录不存在");
        }
        if (app.getStatus() != 0) {
            throw new RuntimeException("该记录已审核，无法重复操作");
        }

        app.setStatus(status);
        app.setReviewerId(reviewerId);
        app.setReviewTime(LocalDateTime.now());
        applicationMapper.updateById(app);

        if (status == 1) {
            SysUser user = sysUserMapper.selectById(app.getStudentId());
            if (user != null) {
                user.setIsDoubleInnovation(1);
                sysUserMapper.updateById(user);
            }
        }

        log.info("审核双创立项, appId={}, status={}", id, status);
    }

    @Override
    public List<DoubleInnovationApplication> listByStatus(Integer status) {
        LambdaQueryWrapper<DoubleInnovationApplication> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(DoubleInnovationApplication::getStatus, status);
        wrapper.orderByDesc(DoubleInnovationApplication::getCreateTime);
        return applicationMapper.selectList(wrapper);
    }

    @Override
    public DoubleInnovationApplication getPendingByStudentId(Long studentId) {
        LambdaQueryWrapper<DoubleInnovationApplication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DoubleInnovationApplication::getStudentId, studentId);
        wrapper.eq(DoubleInnovationApplication::getStatus, 0);
        return applicationMapper.selectOne(wrapper);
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
}
