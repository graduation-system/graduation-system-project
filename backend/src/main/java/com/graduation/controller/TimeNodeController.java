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
                                                                                    @RequestParam(defaultValue = "10") long size) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.graduation.entity.TimeNode> page = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size);
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.graduation.entity.TimeNode> wrapper = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.orderByDesc(com.graduation.entity.TimeNode::getId);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.graduation.entity.TimeNode> result = timeNodeService.page(page, wrapper);
        return R.ok(new com.graduation.result.PageResult<>(result.getTotal(), result.getRecords(), current, size));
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
        node.setStatus(1);
        timeNodeService.saveWithExclusivePhase(node);
        return R.ok();
    }

    @PutMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> update(@RequestBody com.graduation.entity.TimeNode node) {
        timeNodeService.update(node);
        return R.ok();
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
