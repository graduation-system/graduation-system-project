package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.entity.TimeNode;
import com.graduation.mapper.TimeNodeMapper;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class TimeNodeServiceImpl extends ServiceImpl<TimeNodeMapper, TimeNode> implements TimeNodeService {

    private final CacheHelper cacheHelper;

    @Override
    @Cacheable(value = "timeNode", key = "'code_' + #code", unless = "#result == null")
    public TimeNode getByCode(String code) {
        LambdaQueryWrapper<TimeNode> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TimeNode::getNodeCode, code);
        TimeNode node = getOne(wrapper);
        log.info("查询时间节点, code={}, result={}", code, node != null ? node.getId() : null);
        return node;
    }

    @Override
    @Cacheable(value = "timeNode", key = "'code_grade_' + #code + '_' + (#grade != null ? #grade : 'null')", unless = "#result == null")
    public TimeNode getByCodeAndGrade(String code, String grade) {
        LambdaQueryWrapper<TimeNode> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TimeNode::getNodeCode, code);
        if (StrUtil.isNotBlank(grade)) {
            wrapper.and(w -> w.eq(TimeNode::getTargetGrade, grade)
                    .or()
                    .eq(TimeNode::getTargetGrade, null)
                    .or()
                    .eq(TimeNode::getTargetGrade, ""));
        }
        TimeNode node = getOne(wrapper);
        log.info("[getByCodeAndGrade] code={}, grade={}, wrapper_sql=node_code='{}' AND {}{}, result={}",
                code, grade, code,
                StrUtil.isNotBlank(grade) ? "target_grade='" + grade + "'" : "1=1",
                StrUtil.isNotBlank(grade) ? " (grade非空)" : " (grade为空,查所有)",
                node != null ? node.getId() + "(nodeCode=" + node.getNodeCode() + ")" : "null");
        return node;
    }

    @Override
    @Cacheable(value = "timeNode", key = "'active_' + #code + '_' + (#grade != null ? #grade : 'null')")
    public boolean isActive(String code, String grade) {
        TimeNode node = getByCodeAndGrade(code, grade);
        if (node == null || node.getStatus() == null || node.getStatus() != 1) {
            return false;
        }
        return true;
    }

    @Override
    public boolean isNodeOpen(String nodeCode, String grade) {
        TimeNode node = getByCodeAndGrade(nodeCode, grade);
        if (node == null) {
            return false;
        }
        if (node.getStatus() == null || node.getStatus() != 1) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        if (node.getStartTime() != null && now.isBefore(node.getStartTime())) {
            return false;
        }
        if (node.getEndTime() != null && now.isAfter(node.getEndTime())) {
            return false;
        }
        return true;
    }

    @Override
    public List<TimeNode> getPhaseNodes(String phase, String grade) {
        LambdaQueryWrapper<TimeNode> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(TimeNode::getNodeCode, phase)
               .eq(TimeNode::getStatus, 1);
        if (StrUtil.isNotBlank(grade)) {
            wrapper.eq(TimeNode::getTargetGrade, grade);
        }
        return list(wrapper);
    }

    @Override
    public boolean save(TimeNode entity) {
        // 校验：同一年级的同一 nodeCode 不能重复
        LambdaQueryWrapper<TimeNode> dupCheck = new LambdaQueryWrapper<>();
        dupCheck.eq(TimeNode::getNodeCode, entity.getNodeCode())
                .eq(TimeNode::getTargetGrade, entity.getTargetGrade());
        if (entity.getTargetGrade() != null && entity.getNodeCode() != null) {
            long count = count(dupCheck);
            if (count > 0) {
                log.warn("[DUPLICATE] duplicate nodeCode={} targetGrade={} exists", entity.getNodeCode(), entity.getTargetGrade());
                throw new RuntimeException("该节点编码已存在" + entity.getTargetGrade() + "年级的记录，不能重复新增");
            }
        }
        boolean result = super.save(entity);
        if (result) {
            refreshTimeNodeCachesAfterCommit(entity.getTargetGrade());
        }
        return result;
    }

    @Override
    public boolean updateById(TimeNode entity) {
        TimeNode existing = entity.getId() == null ? null : super.getById(entity.getId());
        boolean result = super.updateById(entity);
        if (result) {
            refreshTimeNodeCachesAfterCommit(existing != null ? existing.getTargetGrade() : entity.getTargetGrade());
            if (entity.getTargetGrade() != null
                    && (existing == null || !entity.getTargetGrade().equals(existing.getTargetGrade()))) {
                cacheHelper.bumpStudentDashboardGradeVersionAfterCommit(entity.getTargetGrade());
            }
        }
        return result;
    }

    @Override
    public boolean removeById(Serializable id) {
        TimeNode existing = getById(id);
        boolean result = super.removeById(id);
        if (result) {
            refreshTimeNodeCachesAfterCommit(existing != null ? existing.getTargetGrade() : null);
        }
        return result;
    }

    /**
     * 保存新节点，如果是 SELECTION_P* 则自动关闭同年级其他阶段
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveWithExclusivePhase(TimeNode node) {
        applyExclusivePhase(node);
        boolean result = super.save(node);
        if (result) {
            refreshTimeNodeCachesAfterCommit(node.getTargetGrade());
        }
    }

    /**
     * 更新节点：如果 status 改为开启且是 SELECTION_P* 类型，自动关闭同年级其他阶段
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(TimeNode node) {
        TimeNode persisted = node.getId() == null ? null : getById(node.getId());
        if (node.getStatus() != null && node.getStatus() == 1) {
            // 从数据库查已有记录的 nodeCode 和 targetGrade，不信任前端传入的脏数据
            TimeNode existing = getById(node.getId());
            if (existing != null && existing.getTargetGrade() != null
                    && existing.getNodeCode() != null
                    && existing.getNodeCode().matches("^SELECTION_P\\d.*")) {
                LambdaQueryWrapper<TimeNode> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(TimeNode::getTargetGrade, existing.getTargetGrade())
                       .likeRight(TimeNode::getNodeCode, "SELECTION_P")
                       .ne(TimeNode::getId, node.getId());
                List<TimeNode> others = list(wrapper);
                for (TimeNode other : others) {
                    if (other.getStatus() != null && other.getStatus() == 1) {
                        other.setStatus(0);
                        updateById(other);
                        log.info("[EXCLUSIVE] closed node {} for grade {}", other.getNodeCode(), existing.getTargetGrade());
                    }
                }
            }
        }
        boolean result = super.updateById(node);
        if (result) {
            refreshTimeNodeCachesAfterCommit(persisted != null ? persisted.getTargetGrade() : node.getTargetGrade());
            if (node.getTargetGrade() != null
                    && (persisted == null || !node.getTargetGrade().equals(persisted.getTargetGrade()))) {
                cacheHelper.bumpStudentDashboardGradeVersionAfterCommit(node.getTargetGrade());
            }
        }
    }

    /**
     * 新增节点时如果是 SELECTION_P*，自动关闭同年级其他已开启的阶段
     */
    private void applyExclusivePhase(TimeNode node) {
        String nodeCode = node.getNodeCode();
        if (nodeCode != null && nodeCode.matches("^SELECTION_P\\d.*") && node.getTargetGrade() != null) {
            LambdaQueryWrapper<TimeNode> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TimeNode::getTargetGrade, node.getTargetGrade())
                   .likeRight(TimeNode::getNodeCode, "SELECTION_P")
                   .eq(TimeNode::getStatus, 1);
            List<TimeNode> others = list(wrapper);
            for (TimeNode other : others) {
                other.setStatus(0);
                updateById(other);
                log.info("[EXCLUSIVE] closed node {} for grade {}", other.getNodeCode(), node.getTargetGrade());
            }
        }
    }

    private void refreshTimeNodeCachesAfterCommit(String grade) {
        cacheHelper.clearAfterCommit("timeNode");
        cacheHelper.clearAfterCommit("myPhase");
        cacheHelper.clearAfterCommit("candidates");
        cacheHelper.bumpStudentDashboardGradeVersionAfterCommit(grade);
    }

}
