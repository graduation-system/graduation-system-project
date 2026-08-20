package com.graduation.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.graduation.dto.DoubleInnovationApplyDTO;
import com.graduation.entity.DoubleInnovationApplication;
import com.graduation.entity.SysUser;
import com.graduation.result.R;
import com.graduation.service.DoubleInnovationService;
import com.graduation.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/double-innovation")
@RequiredArgsConstructor
public class DoubleInnovationController {

    private final DoubleInnovationService doubleInnovationService;
    private final SysUserService sysUserService;

    @PostMapping("/apply")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<Void> apply(@RequestBody DoubleInnovationApplyDTO dto, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        if (user == null) {
            return R.fail("用户不存在");
        }
        doubleInnovationService.apply(dto, user);
        return R.ok();
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyAuthority('STUDENT')")
    public R<DoubleInnovationApplication> myApplication(Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        return R.ok(doubleInnovationService.getLatestByStudentId(user.getId()));
    }

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<IPage<DoubleInnovationApplication>> pageList(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer status) {
        return R.ok(doubleInnovationService.pageApplications(current, size, status));
    }

    @PostMapping("/review/{id}/{status}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> review(@PathVariable Long id, @PathVariable Integer status,
                           @RequestParam(required = false) String reason, Authentication auth) {
        SysUser user = sysUserService.getByUsername(auth.getName());
        doubleInnovationService.review(id, status, reason, user.getId());
        return R.ok();
    }
}
