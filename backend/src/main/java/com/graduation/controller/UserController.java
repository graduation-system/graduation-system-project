package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.entity.Organization;
import com.graduation.entity.SysUser;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import com.graduation.service.OrganizationService;
import com.graduation.service.SysUserService;
import com.graduation.vo.UserImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
    private final OrganizationService organizationService;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<PageResult<SysUser>> page(@RequestParam(defaultValue = "1") long current,
                                        @RequestParam(defaultValue = "10") long size,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) String className,
                                        @RequestParam(required = false) String grade,
                                        @RequestParam(required = false) String roleCode,
                                        @RequestParam(required = false) Integer status,
                                        @RequestParam(required = false) Long orgId,
                                        @RequestParam(defaultValue = "id") String sortField,
                                        @RequestParam(defaultValue = "descending") String sortOrder) {
        current = Math.max(current, 1);
        size = Math.min(Math.max(size, 1), 100);
        Page<SysUser> page = new Page<>(current, size);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, value).or().like(SysUser::getRealName, value));
        }
        wrapper.like(className != null && !className.isBlank(), SysUser::getClassName, className == null ? null : className.trim())
                .eq(grade != null && !grade.isBlank(), SysUser::getGrade, grade == null ? null : grade.trim())
                .like(roleCode != null && !roleCode.isBlank(), SysUser::getRoleCodes, roleCode)
                .eq(status != null, SysUser::getStatus, status)
                .eq(orgId != null, SysUser::getOrgId, orgId);
        boolean asc = "ascending".equalsIgnoreCase(sortOrder) || "asc".equalsIgnoreCase(sortOrder);
        switch (sortField) {
            case "username" -> wrapper.orderBy(true, asc, SysUser::getUsername);
            case "realName" -> wrapper.orderBy(true, asc, SysUser::getRealName);
            case "grade" -> wrapper.orderBy(true, asc, SysUser::getGrade);
            case "className" -> wrapper.orderBy(true, asc, SysUser::getClassName);
            case "status" -> wrapper.orderBy(true, asc, SysUser::getStatus);
            default -> wrapper.orderBy(true, asc, SysUser::getId);
        }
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
        validateClassName(user);
        if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            return R.fail("请输入密码");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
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
        validateClassName(user);
        return userService.updateById(user) ? R.ok() : R.fail();
    }

    private void validateClassName(SysUser user) {
        String className = user.getClassName();
        if (className == null || className.trim().isEmpty()) {
            return;
        }
        Long orgId = user.getOrgId();
        if (orgId == null) {
            return;
        }
        Organization org = organizationService.getById(orgId);
        if (org == null || !"MAJOR".equals(org.getOrgType())) {
            return;
        }
        String majorClassName = org.getClassName();
        if (majorClassName == null || majorClassName.trim().isEmpty()) {
            throw new IllegalArgumentException("该专业未设置班级，请联系管理员");
        }
        String stored = majorClassName.trim();
        String input = className.trim();
        // 以专业的 class_name 为前缀展开 00~99（如专业是 "2201"，则 2201~2299 都有效）
        if (!input.startsWith(stored)) {
            throw new IllegalArgumentException(
                    "班级不匹配：该专业的班级号段为\"" + stored + "00\" ~ \"" + stored + "99\""
            );
        }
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
    public R<List<SysUser>> list(@RequestParam(required = false) String roleType, Authentication auth) {
        SysUser currentUser = userService.getByUsername(auth.getName());
        return R.ok(scopedUserList(currentUser, roleType));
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

    /**
     * 获取指定专业 + 年级下已有的所有班级列表（供前端下拉框使用）
     */
    @GetMapping("/classNameOptions")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<List<String>> getClassNamesByOrgAndGrade(
            @RequestParam Long orgId,
            @RequestParam(required = false) String grade) {
        List<String> names = userService.getClassNamesByOrgAndGrade(orgId, grade);
        return R.ok(names);
    }

    private List<SysUser> scopedUserList(SysUser currentUser, String roleType) {
        if (currentUser == null || hasRole(currentUser, "COLLEGE_ADMIN") || currentUser.getOrgId() == null) {
            return userService.listByRole(roleType);
        }
        if (roleType != null && !"TEACHER".equals(roleType) && !"STUDENT".equals(roleType)) {
            return List.of();
        }
        Long departmentId = currentUser.getOrgId();
        List<Long> allowedOrgIds = organizationService.list(new LambdaQueryWrapper<Organization>()
                        .eq(Organization::getStatus, 1)
                        .and(wrapper -> wrapper.eq(Organization::getParentId, departmentId)
                                .or().eq(Organization::getId, departmentId)))
                .stream().map(Organization::getId).toList();
        return userService.listByRole(roleType).stream()
                .filter(user -> user.getOrgId() != null && allowedOrgIds.contains(user.getOrgId()))
                .toList();
    }

    private boolean hasRole(SysUser user, String role) {
        if (user == null || user.getRoleCodes() == null) {
            return false;
        }
        return java.util.Arrays.stream(user.getRoleCodes().split(","))
                .map(String::trim)
                .anyMatch(role::equals);
    }
}
