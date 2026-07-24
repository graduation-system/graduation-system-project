package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.entity.SysUser;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import com.graduation.service.SysUserService;
import com.graduation.vo.UserImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final SysUserService userService;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<PageResult<SysUser>> page(@RequestParam(defaultValue = "1") long current,
                                        @RequestParam(defaultValue = "10") long size,
                                        @RequestParam(required = false) String keyword) {
        Page<SysUser> page = new Page<>(current, size);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword));
        }
        wrapper.orderByDesc(SysUser::getId);
        Page<SysUser> result = userService.page(page, wrapper);
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), current, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<SysUser> getById(@PathVariable Long id) {
        return R.ok(userService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> create(@RequestBody SysUser user) {
        user.setPassword(passwordEncoder.encode(user.getPassword() != null ? user.getPassword() : "admin123"));
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        return userService.save(user) ? R.ok() : R.fail();
    }

    @PutMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> update(@RequestBody SysUser user) {
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            user.setPassword(null);
        }
        return userService.updateById(user) ? R.ok() : R.fail();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> delete(@PathVariable Long id) {
        return userService.removeById(id) ? R.ok() : R.fail();
    }

    @PutMapping("/status/{id}/{status}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> updateStatus(@PathVariable Long id, @PathVariable Integer status) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setStatus(status);
        return userService.updateById(user) ? R.ok() : R.fail();
    }

    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN','DEPT_ADMIN')")
    public R<List<SysUser>> list(@RequestParam(required = false) String roleType) {
        return R.ok(userService.listByRole(roleType));
    }

    @PutMapping("/advisor")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> updateAdvisor(@RequestParam Long userId, @RequestParam(required = false) Long advisorId) {
        return userService.updateAdvisor(userId, advisorId) ? R.ok() : R.fail();
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Map<String, String>> importUsers(@RequestParam("file") MultipartFile file,
                                               @RequestParam("roleType") String roleType) {
        String taskId = userService.startImportTask(file, roleType);
        Map<String, String> result = new HashMap<>();
        result.put("taskId", taskId);
        return R.ok(result);
    }

    @GetMapping("/import/result/{taskId}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<UserImportResultVO> getImportResult(@PathVariable String taskId) {
        UserImportResultVO result = userService.getImportResult(taskId);
        if (result == null) {
            return R.fail("任务不存在或已过期");
        }
        return R.ok(result);
    }

    @GetMapping("/import/template")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public void downloadTemplate(@RequestParam(defaultValue = "STUDENT") String roleType, HttpServletResponse response) throws IOException {
        userService.downloadTemplate(roleType, response);
    }
}
