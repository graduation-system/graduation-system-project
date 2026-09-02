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
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/time-node")
@RequiredArgsConstructor
@Slf4j
public class TimeNodeController {

    private static final DateTimeFormatter DISPLAY_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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

    /**
     * 校验当前编辑节点自身及其直接相邻阶段。
     * 不扫描整个阶段链，避免编辑第4阶段时返回第1、2阶段的历史错误。
     */
    private void validateSchedule(TimeNode candidate, Long excludeId) {
        if (candidate.getStartTime() != null && candidate.getEndTime() != null
                && candidate.getEndTime().isBefore(candidate.getStartTime())) {
            throw new IllegalArgumentException("当前节点结束时间不能早于开始时间");
        }
        if (candidate.getNodeCode() == null || !candidate.getNodeCode().matches("^SELECTION_P[1-4].*")) return;

        int currentPhase = phaseNumber(candidate.getNodeCode());
        List<TimeNode> sameGradePhases = timeNodeService.list().stream()
                .filter(node -> excludeId == null || !excludeId.equals(node.getId()))
                .filter(node -> node.getNodeCode() != null && node.getNodeCode().matches("^SELECTION_P[1-4].*"))
                .filter(node -> java.util.Objects.equals(node.getTargetGrade(), candidate.getTargetGrade()))
                .toList();

        TimeNode previous = sameGradePhases.stream()
                .filter(node -> phaseNumber(node.getNodeCode()) == currentPhase - 1)
                .findFirst().orElse(null);
        if (previous != null && previous.getEndTime() != null && candidate.getStartTime() != null
                && candidate.getStartTime().isBefore(previous.getEndTime())) {
            throw new IllegalArgumentException("当前第" + currentPhase + "阶段开始时间不能早于第"
                    + (currentPhase - 1) + "阶段结束时间");
        }

        TimeNode next = sameGradePhases.stream()
                .filter(node -> phaseNumber(node.getNodeCode()) == currentPhase + 1)
                .findFirst().orElse(null);
        if (next != null && candidate.getEndTime() != null && next.getStartTime() != null
                && next.getStartTime().isBefore(candidate.getEndTime())) {
            throw new IllegalArgumentException("当前第" + currentPhase + "阶段结束时间不能晚于第"
                    + (currentPhase + 1) + "阶段开始时间");
        }
    }

    private int phaseNumber(String nodeCode) {
        return Integer.parseInt(nodeCode.replaceFirst("^SELECTION_P([1-4]).*", "$1"));
    }

    private void normalizeNewNode(com.graduation.entity.TimeNode node) {
        String nodeType = node.getNodeName() == null ? "" : node.getNodeName().trim();
        String targetGrade = node.getTargetGrade() == null ? "" : node.getTargetGrade().trim();
        boolean selectionPhase = nodeType.equals("第一阶段") || nodeType.equals("第二阶段")
                || nodeType.equals("第三阶段") || nodeType.equals("第四阶段");
        if (selectionPhase && targetGrade.isEmpty()) {
            throw new IllegalArgumentException("第一至第四阶段必须填写适用年级");
        }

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
                TimeNode node = timeNodeService.getByCodeAndGrade("DOUBLE", actualGrade);
                boolean open = isNodeOpen(node);
                result.put("allowed", open);
                result.put("node", node);
                if (open) {
                    result.put("tip", "双创立项申请当前开放");
                } else if (node == null) {
                    result.put("tip", actualGrade == null || actualGrade.isBlank()
                            ? "未配置双创立项申请时间节点，请联系管理员"
                            : actualGrade + "级暂未配置双创立项申请时间节点，请联系管理员");
                } else if (!Integer.valueOf(1).equals(node.getStatus())) {
                    result.put("tip", "双创立项申请当前未开启，请关注后续通知");
                } else if (node.getStartTime() != null && LocalDateTime.now().isBefore(node.getStartTime())) {
                    result.put("tip", "双创立项申请尚未开始，开放时间：" + formatDisplayTime(node.getStartTime()));
                } else if (node.getEndTime() != null && LocalDateTime.now().isAfter(node.getEndTime())) {
                    result.put("tip", "双创立项申请已结束，截止时间：" + formatDisplayTime(node.getEndTime()));
                } else {
                    result.put("tip", "当前不在双创立项申请时间范围内");
                }
                log.info("[check-action] double_apply -> open={}, grade={}, tip={}", open, actualGrade, result.get("tip"));
                break;
            }
            default:
                result.put("allowed", false);
        }
        return R.ok(result);
    }

    private String formatDisplayTime(LocalDateTime time) {
        return time == null ? "未设置" : time.format(DISPLAY_TIME_FORMAT);
    }

    private boolean isNodeOpen(TimeNode node) {
        if (node == null || !Integer.valueOf(1).equals(node.getStatus())) return false;
        LocalDateTime now = LocalDateTime.now();
        return (node.getStartTime() == null || !now.isBefore(node.getStartTime()))
                && (node.getEndTime() == null || !now.isAfter(node.getEndTime()));
    }

}
