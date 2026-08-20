package com.graduation.controller;

import com.graduation.entity.SysUser;
import com.graduation.entity.TimeNode;
import com.graduation.result.R;
import com.graduation.service.SysUserService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/time-node")
@RequiredArgsConstructor
@Slf4j
public class TimeNodeController {

    private final TimeNodeService timeNodeService;
    private final SysUserService sysUserService;

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<com.graduation.result.PageResult<com.graduation.entity.TimeNode>> page(@RequestParam(defaultValue = "1") long current,
                                                                                    @RequestParam(defaultValue = "10") long size,
                                                                                    @RequestParam(required = false) String targetGrade,
                                                                                    @RequestParam(required = false) Integer status) {
        current = Math.max(current, 1);
        size = Math.min(Math.max(size, 1), 100);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.graduation.entity.TimeNode> page = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size);
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.graduation.entity.TimeNode> wrapper = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(targetGrade != null && !targetGrade.isBlank(), com.graduation.entity.TimeNode::getTargetGrade, targetGrade)
                .eq(status != null, com.graduation.entity.TimeNode::getStatus, status)
                .orderByAsc(com.graduation.entity.TimeNode::getStartTime).orderByAsc(com.graduation.entity.TimeNode::getId);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.graduation.entity.TimeNode> result = timeNodeService.page(page, wrapper);
        return R.ok(new com.graduation.result.PageResult<>(result.getTotal(), result.getRecords(), result.getCurrent(), result.getSize()));
    }

    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<List<com.graduation.entity.TimeNode>> list() {
        return R.ok(timeNodeService.list());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<com.graduation.entity.TimeNode> getById(@PathVariable Long id) {
        return R.ok(timeNodeService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> save(@RequestBody com.graduation.entity.TimeNode node) {
        try {
            normalizeNewNode(node);
        } catch (IllegalArgumentException e) {
            return R.fail(e.getMessage());
        }
        if (timeNodeService.getByCode(node.getNodeCode()) != null) {
            return R.fail("节点编号已存在");
        }
        try {
            validateSchedule(node, null);
        } catch (IllegalArgumentException e) {
            return R.fail(e.getMessage());
        }
        // 新增节点默认关闭，管理员确认时间安排无误后再手动开启。
        node.setStatus(0);
        timeNodeService.saveWithExclusivePhase(node);
        return R.ok();
    }

    @PutMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> update(@RequestBody com.graduation.entity.TimeNode node) {
        TimeNode existing = timeNodeService.getById(node.getId());
        if (existing == null) return R.fail("时间节点不存在");
        // 仅切换状态的请求不包含时间字段，直接更新即可；编辑完整时间时校验阶段先后关系。
        if (node.getStartTime() != null || node.getEndTime() != null || node.getTargetGrade() != null) {
            TimeNode merged = mergeNode(existing, node);
            try {
                validateSchedule(merged, merged.getId());
            } catch (IllegalArgumentException e) {
                return R.fail(e.getMessage());
            }
        }
        timeNodeService.update(node);
        return R.ok();
    }


    private TimeNode mergeNode(TimeNode existing, TimeNode request) {
        TimeNode merged = new TimeNode();
        merged.setId(existing.getId());
        merged.setNodeCode(existing.getNodeCode());
        merged.setNodeName(existing.getNodeName());
        merged.setStartTime(request.getStartTime() != null ? request.getStartTime() : existing.getStartTime());
        merged.setEndTime(request.getEndTime() != null ? request.getEndTime() : existing.getEndTime());
        merged.setTargetGrade(request.getTargetGrade() != null ? request.getTargetGrade() : existing.getTargetGrade());
        return merged;
    }

    /** 校验单个时间范围及同一年级第一至四阶段的连续先后关系。 */
    private void validateSchedule(TimeNode candidate, Long excludeId) {
        if (candidate.getStartTime() != null && candidate.getEndTime() != null
                && candidate.getEndTime().isBefore(candidate.getStartTime())) {
            throw new IllegalArgumentException("结束时间不能早于开始时间");
        }
        if (candidate.getNodeCode() == null || !candidate.getNodeCode().matches("^SELECTION_P[1-4].*")) return;

        List<TimeNode> phases = new ArrayList<>(timeNodeService.list());
        phases.removeIf(node -> excludeId != null && excludeId.equals(node.getId()));
        phases.removeIf(node -> node.getNodeCode() == null || !node.getNodeCode().matches("^SELECTION_P[1-4].*")
                || !java.util.Objects.equals(node.getTargetGrade(), candidate.getTargetGrade()));
        phases.add(candidate);
        phases.sort(Comparator.comparingInt(node -> Integer.parseInt(node.getNodeCode().replaceFirst("^SELECTION_P([1-4]).*", "$1"))));

        for (int index = 1; index < phases.size(); index++) {
            TimeNode previous = phases.get(index - 1);
            TimeNode current = phases.get(index);
            int previousPhase = phaseNumber(previous.getNodeCode());
            int currentPhase = phaseNumber(current.getNodeCode());
            if (currentPhase == previousPhase + 1 && previous.getEndTime() != null && current.getStartTime() != null
                    && current.getStartTime().isBefore(previous.getEndTime())) {
                throw new IllegalArgumentException("第" + currentPhase + "阶段开始时间不能早于第" + previousPhase + "阶段结束时间");
            }
        }
    }

    private int phaseNumber(String nodeCode) {
        return Integer.parseInt(nodeCode.replaceFirst("^SELECTION_P([1-4]).*", "$1"));
    }

    private void normalizeNewNode(com.graduation.entity.TimeNode node) {
        String nodeType = node.getNodeName() == null ? "" : node.getNodeName().trim();
        String targetGrade = node.getTargetGrade() == null ? "" : node.getTargetGrade().trim();

        String nodeCode = switch (nodeType) {
            case "第一阶段" -> "SELECTION_P1" + (targetGrade.isEmpty() ? "" : "_" + targetGrade);
            case "第二阶段" -> "SELECTION_P2" + (targetGrade.isEmpty() ? "" : "_" + targetGrade);
            case "第三阶段" -> "SELECTION_P3" + (targetGrade.isEmpty() ? "" : "_" + targetGrade);
            case "第四阶段" -> "SELECTION_P4" + (targetGrade.isEmpty() ? "" : "_" + targetGrade);
            case "双创立项申请" -> "DOUBLE";
            case "公示" -> "PUBLICIZE";
            case "课题申报" -> "TOPIC";
            case "导师资格申报" -> "QUAL";
            default -> throw new IllegalArgumentException("节点名称不合法");
        };

        node.setNodeCode(nodeCode);
        node.setNodeName(targetGrade.isEmpty() ? nodeType : nodeType + "(" + targetGrade + "级)");
        node.setTargetGrade(targetGrade.isEmpty() ? null : targetGrade);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> delete(@PathVariable Long id) {
        timeNodeService.removeById(id);
        return R.ok();
    }

    @GetMapping("/active/{code}")
    public R<Boolean> isActive(@PathVariable String code,
                                @RequestParam(required = false) String grade) {
        return R.ok(timeNodeService.isActive(code, grade));
    }

    /**
     * 检查某个操作是否允许执行（含时间范围校验）
     */
    @GetMapping("/check-action")
    public R<Map<String, Object>> checkAction(
            @RequestParam String action,
            @RequestParam(required = false) String grade,
            Authentication auth) {
        Map<String, Object> result = new HashMap<>();
        SysUser user = sysUserService.getByUsername(auth.getName());
        String actualGrade = grade != null ? grade : (user != null ? user.getGrade() : null);

        log.info("[check-action] action={}, authName={}, userGrade={}, actualGrade={}",
                action, auth.getName(), user != null ? user.getGrade() : null, actualGrade);

        // 先查出该用户所有匹配的节点，看数据库里到底存了什么
        List<TimeNode> allNodes = timeNodeService.list();
        log.info("[check-action] DB中所有节点:");
        for (TimeNode n : allNodes) {
            log.info("  nodeCode={}, nodeName={}, targetGrade={}, status={}, startTime={}, endTime={}",
                    n.getNodeCode(), n.getNodeName(), n.getTargetGrade(), n.getStatus(), n.getStartTime(), n.getEndTime());
        }

        switch (action) {
            case "topic_submit": {
                boolean open = timeNodeService.isNodeOpen("TOPIC", null);
                result.put("allowed", open);
                log.info("[check-action] topic_submit -> isNodeOpen(TOPIC, null)={}", open);
                break;
            }
            case "qual_submit": {
                boolean open = timeNodeService.isNodeOpen("QUAL", null);
                result.put("allowed", open);
                log.info("[check-action] qual_submit -> isNodeOpen(QUAL, null)={}", open);
                break;
            }
            case "selection_phase1": {
                boolean open = timeNodeService.isNodeOpen("SELECTION_P1", actualGrade);
                result.put("allowed", open);
                log.info("[check-action] selection_phase1 -> isNodeOpen(SELECTION_P1, {})={}", actualGrade, open);
                break;
            }
            case "selection_phase2": {
                boolean open = timeNodeService.isNodeOpen("SELECTION_P2", actualGrade);
                result.put("allowed", open);
                log.info("[check-action] selection_phase2 -> isNodeOpen(SELECTION_P2, {})={}", actualGrade, open);
                break;
            }
            case "selection_phase3": {
                boolean open = timeNodeService.isNodeOpen("SELECTION_P3", actualGrade);
                result.put("allowed", open);
                log.info("[check-action] selection_phase3 -> isNodeOpen(SELECTION_P3, {})={}", actualGrade, open);
                break;
            }
            case "selection_phase4": {
                boolean open = timeNodeService.isNodeOpen("SELECTION_P4", actualGrade);
                result.put("allowed", open);
                log.info("[check-action] selection_phase4 -> isNodeOpen(SELECTION_P4, {})={}", actualGrade, open);
                break;
            }
            case "double_apply": {
                boolean open = timeNodeService.isNodeOpen("DOUBLE", actualGrade);
                result.put("allowed", open);
                log.info("[check-action] double_apply -> isNodeOpen(DOUBLE, {})={}", actualGrade, open);
                break;
            }
            default:
                result.put("allowed", false);
        }
        return R.ok(result);
    }
}
