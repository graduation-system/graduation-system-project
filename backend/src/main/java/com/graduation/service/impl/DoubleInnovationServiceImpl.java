package com.graduation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.dto.DoubleInnovationApplyDTO;
import com.graduation.entity.DoubleInnovationApplication;
import com.graduation.entity.SysUser;
import com.graduation.mapper.DoubleInnovationApplicationMapper;
import com.graduation.service.DoubleInnovationService;
import com.graduation.service.SysUserService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@RequiredArgsConstructor
@Service
public class DoubleInnovationServiceImpl extends ServiceImpl<DoubleInnovationApplicationMapper,DoubleInnovationApplication> implements DoubleInnovationService {

    private final DoubleInnovationApplicationMapper applicationMapper;
    private final SysUserService sysUserService;
    private final TimeNodeService timeNodeService;
    private final CacheHelper cacheHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void apply(DoubleInnovationApplyDTO dto, SysUser student) {
        // 时间校验：双创立项申请阶段
        checkTimeNode("DOUBLE", student.getGrade(), "双创立项申请");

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
        app.setClassName(student.getClassName());
        app.setReason(dto.getReason());
        app.setAchievements(dto.getAchievements());
        app.setAttachmentPath(dto.getAttachmentPath());
        app.setStatus(0); // 待审核
        applicationMapper.insert(app);
        cacheHelper.bumpStudentDashboardVersionAfterCommit(student.getId());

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

        if (status == null || (status != 1 && status != 2)) {
            throw new RuntimeException("审核状态不合法");
        }
        app.setStatus(status);
        app.setReviewerId(reviewerId);
        app.setReviewComment(reason);
        app.setReviewTime(LocalDateTime.now());
        applicationMapper.updateById(app);

        if (status == 1) {
            // 审核通过后更新学生is_double_innovation字段，这会直接影响 myPhase 缓存
            // 通过 service 层更新以确保缓存清除逻辑生效
            sysUserService.updateDoubleInnovationFlag(app.getStudentId(), 1);
        }

        // 只清该学生的 myPhase 缓存（事务提交后执行）
        cacheHelper.evictAfterCommit("myPhase", "current_" + app.getStudentId());
        cacheHelper.evictAfterCommit("myPhase", "can_" + app.getStudentId());
        cacheHelper.bumpStudentDashboardVersionAfterCommit(app.getStudentId());

        log.info("审核双创立项, appId={}, status={}", id, status);
    }

    @Override
    public IPage<DoubleInnovationApplication> pageApplications(long current, long size, Integer status) {
        long safeCurrent = Math.max(current, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<DoubleInnovationApplication> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(DoubleInnovationApplication::getStatus, status);
        wrapper.orderByDesc(DoubleInnovationApplication::getCreateTime);
        return applicationMapper.selectPage(new Page<>(safeCurrent, safeSize), wrapper);
    }

    @Override
    public DoubleInnovationApplication getLatestByStudentId(Long studentId) {
        LambdaQueryWrapper<DoubleInnovationApplication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DoubleInnovationApplication::getStudentId, studentId);
        wrapper.orderByDesc(DoubleInnovationApplication::getCreateTime).last("LIMIT 1");
        return applicationMapper.selectOne(wrapper);
    }

    private void checkTimeNode(String nodeCode, String grade, String actionName) {
        if (!timeNodeService.isNodeOpen(nodeCode, grade)) {
            LocalDateTime now = LocalDateTime.now();
            var node = timeNodeService.getByCodeAndGrade(nodeCode, grade);
            if (node != null) {
                if (node.getStartTime() != null && now.isBefore(node.getStartTime())) {
                    throw new RuntimeException(actionName + "尚未开始，预计" + node.getStartTime().toLocalDate() + "开放");
                }
                if (node.getEndTime() != null && now.isAfter(node.getEndTime())) {
                    throw new RuntimeException(actionName + "已截止");
                }
            }
            throw new RuntimeException(actionName + "尚未开放");
        }
    }
}
