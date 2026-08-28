package com.graduation.controller;

import com.graduation.entity.SysUser;
import com.graduation.result.R;
import com.graduation.service.SysUserService;
import com.graduation.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final SysUserService userService;
    private final OrganizationService organizationService;
    private final PasswordEncoder passwordEncoder;

    @GetMapping
    public R<SysUser> getProfile() {
        SysUser user = userService.getCurrentUser();
        if (user == null) {
            return R.fail("用户不存在");
        }
        // 学生个人信息中展示所属专业，但不允许个人修改机构归属。
        if (user.getOrgId() != null) {
            var organization = organizationService.getById(user.getOrgId());
            if (organization != null) {
                String majorName = organization.getName();
                if (organization.getClassName() != null && !organization.getClassName().isBlank()) {
                    majorName += "（" + organization.getClassName() + "班）";
                }
                user.setOrgName(majorName);
            }
        }
        // 不返回密码
        user.setPassword(null);
        return R.ok(user);
    }

    @PutMapping
    public R<Void> updateProfile(@RequestBody SysUser updateUser) {
        SysUser currentUser = userService.getCurrentUser();
        if (currentUser == null) {
            return R.fail("用户不存在");
        }
        currentUser.setRealName(updateUser.getRealName());
        currentUser.setPhone(updateUser.getPhone());
        currentUser.setEmail(updateUser.getEmail());
        currentUser.setGender(updateUser.getGender());
        currentUser.setClassName(updateUser.getClassName());
        currentUser.setUpdateTime(LocalDateTime.now());
        boolean success = userService.updateById(currentUser);
        return success ? R.ok() : R.fail("修改失败");
    }

    @PutMapping("/password")
    public R<Map<String, String>> changePassword(@RequestBody Map<String, String> params) {
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");

        if (oldPassword == null || newPassword == null || oldPassword.isBlank() || newPassword.isBlank()) {
            return R.fail("原密码和新密码不能为空");
        }

        if (newPassword.length() < 6) {
            return R.fail("新密码长度不能少于6位");
        }

        SysUser currentUser = userService.getCurrentUser();
        if (currentUser == null) {
            return R.fail("用户不存在");
        }

        if (!passwordEncoder.matches(oldPassword, currentUser.getPassword())) {
            return R.fail("原密码错误");
        }

        currentUser.setPassword(passwordEncoder.encode(newPassword));
        currentUser.setUpdateTime(LocalDateTime.now());
        boolean success = userService.updateById(currentUser);

        Map<String, String> result = new HashMap<>();
        result.put("message", success ? "密码修改成功" : "密码修改失败");
        return success ? R.ok(result) : R.fail(result.get("message"));
    }
}
