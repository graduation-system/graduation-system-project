package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.entity.OperationLog;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/operation-log")
@RequiredArgsConstructor
public class OperationLogController {

    private static final Map<String, com.baomidou.mybatisplus.core.toolkit.support.SFunction<OperationLog, ?>> SORT_FIELDS = Map.of(
            "createTime", OperationLog::getCreateTime,
            "userName", OperationLog::getUserName,
            "operationType", OperationLog::getOperationType,
            "targetType", OperationLog::getTargetType,
            "id", OperationLog::getId
    );

    private final OperationLogMapper operationLogMapper;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('COLLEGE_ADMIN')")
    public R<PageResult<OperationLog>> page(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String userName,
                                             @RequestParam(required = false) Long userId,
                                             @RequestParam(required = false) String operationType,
                                             @RequestParam(required = false) String targetType,
                                             @RequestParam(required = false) Long targetId,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
                                             @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
                                             @RequestParam(defaultValue = "createTime") String sortBy,
                                             @RequestParam(defaultValue = "desc") String sortOrder) {
        current = Math.max(current, 1);
        size = Math.min(Math.max(size, 1), 100);

        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(userName != null && !userName.isBlank(), OperationLog::getUserName, userName)
                .eq(userId != null, OperationLog::getUserId, userId)
                .like(operationType != null && !operationType.isBlank(), OperationLog::getOperationType, operationType)
                .eq(targetType != null && !targetType.isBlank(), OperationLog::getTargetType, targetType)
                .eq(targetId != null, OperationLog::getTargetId, targetId)
                .and(keyword != null && !keyword.isBlank(), query -> query
                        .like(OperationLog::getOperationDesc, keyword)
                        .or()
                        .like(OperationLog::getOperationType, keyword)
                        .or()
                        .like(OperationLog::getTargetType, keyword))
                .ge(startTime != null, OperationLog::getCreateTime, startTime)
                .le(endTime != null, OperationLog::getCreateTime, endTime);

        var sortField = SORT_FIELDS.getOrDefault(sortBy, OperationLog::getCreateTime);
        wrapper.orderBy(true, !"asc".equalsIgnoreCase(sortOrder), sortField)
                .orderByDesc(OperationLog::getId);

        Page<OperationLog> result = operationLogMapper.selectPage(new Page<>(current, size), wrapper);
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), result.getCurrent(), result.getSize()));
    }
}
