package com.graduation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduation.entity.Organization;
import com.graduation.result.PageResult;
import com.graduation.result.R;
import com.graduation.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/org")
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationService organizationService;

    @GetMapping("/tree")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<List<Organization>> getTree() {
        List<Organization> all = organizationService.getAllTree();
        return R.ok(all);
    }

    @GetMapping("/majors")
    @PreAuthorize("hasAnyAuthority('TEACHER','COLLEGE_ADMIN','DEPT_ADMIN','STUDENT')")
    public R<List<Organization>> getMajors() {
        return R.ok(organizationService.getMajors());
    }

    @GetMapping("/depts")
    @PreAuthorize("hasAnyAuthority('TEACHER','COLLEGE_ADMIN','DEPT_ADMIN')")
    public R<List<Organization>> getDepts() {
        return R.ok(organizationService.getDepts());
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> save(@RequestBody Organization org) {
        org.setStatus(1);
        organizationService.save(org);
        return R.ok();
    }

    @PutMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> update(@RequestBody Organization org) {
        organizationService.updateById(org);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> delete(@PathVariable Long id) {
        organizationService.removeById(id);
        return R.ok();
    }
}
