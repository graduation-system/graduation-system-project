package com.graduation.controller;

import com.graduation.entity.SysUser;
import com.graduation.result.R;
import com.graduation.service.SysUserService;
import com.graduation.service.TimeNodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/time-node")
@RequiredArgsConstructor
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
        node.setStatus(1);
        return timeNodeService.save(node) ? R.ok() : R.fail();
    }

    @PutMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> update(@RequestBody com.graduation.entity.TimeNode node) {
        return timeNodeService.updateById(node) ? R.ok() : R.fail();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> delete(@PathVariable Long id) {
        return timeNodeService.removeById(id) ? R.ok() : R.fail();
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

        switch (action) {
            case "topic_submit":
                result.put("allowed", timeNodeService.isNodeOpen("TOPIC_START", null));
                break;
            case "qual_submit":
                result.put("allowed", timeNodeService.isNodeOpen("QUAL_START", null));
                break;
            case "selection_phase1":
                result.put("allowed", timeNodeService.isNodeOpen("PHASE1_START", actualGrade));
                break;
            case "selection_phase2":
                result.put("allowed", timeNodeService.isNodeOpen("PHASE2_START", actualGrade));
                break;
            case "selection_phase3":
                result.put("allowed", timeNodeService.isNodeOpen("PHASE3_START", actualGrade));
                break;
            case "selection_phase4":
                result.put("allowed", timeNodeService.isNodeOpen("PHASE4_START", actualGrade));
                break;
            case "double_apply":
                result.put("allowed", timeNodeService.isNodeOpen("DOUBLE_START", actualGrade));
                break;
            default:
                result.put("allowed", false);
        }
        return R.ok(result);
    }
}
