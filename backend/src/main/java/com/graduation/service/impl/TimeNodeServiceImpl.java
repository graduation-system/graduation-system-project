package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.entity.TimeNode;
import com.graduation.mapper.TimeNodeMapper;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class TimeNodeServiceImpl extends ServiceImpl<TimeNodeMapper, TimeNode> implements TimeNodeService {

    @Override
    public TimeNode getByCode(String code) {
        LambdaQueryWrapper<TimeNode> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TimeNode::getNodeCode, code);
        TimeNode node = getOne(wrapper);
        log.info("查询时间节点, code={}, result={}", code, node != null ? node.getId() : null);
        return node;
    }

    @Override
    public TimeNode getByCodeAndGrade(String code, String grade) {
        LambdaQueryWrapper<TimeNode> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TimeNode::getNodeCode, code);
        if (StrUtil.isNotBlank(grade)) {
            wrapper.eq(TimeNode::getTargetGrade, grade);
        }
        TimeNode node = getOne(wrapper);
        log.info("查询时间节点(code={}, grade={}), result={}, sql: node_code='{}' AND {}",
                code, grade, node != null ? node.getId() : "null",
                code, StrUtil.isNotBlank(grade) ? "target_grade='" + grade + "'" : "1=1");
        return node;
    }

    @Override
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
        if (node == null || node.getStatus() == null || node.getStatus() != 1) {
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
    public boolean isNodeActive(String nodeCode) {
        TimeNode node = getByCode(nodeCode);
        return node != null && node.getStatus() != null && node.getStatus() == 1;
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
}
