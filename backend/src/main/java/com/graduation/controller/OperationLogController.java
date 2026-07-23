package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.entity.OperationLog;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/operation-log")
@RequiredArgsConstructor
public class OperationLogController {

    private final OperationLogMapper operationLogMapper;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('COLLEGE_ADMIN')")
    public R<PageResult<OperationLog>> page(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String userName,
                                             @RequestParam(required = false) String operationType) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (userName != null && !userName.isBlank()) {
            wrapper.like(OperationLog::getUserName, userName);
        }
        if (operationType != null && !operationType.isBlank()) {
            wrapper.like(OperationLog::getOperationType, operationType);
        }
        wrapper.orderByDesc(OperationLog::getCreateTime);

        Page<OperationLog> result = operationLogMapper.selectPage(new Page<>(current, size), wrapper);
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), current, size));
    }
}
