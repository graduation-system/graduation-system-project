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
        List<Organization> all = organizationService.list();
        return R.ok(all);
    }

    @GetMapping("/majors")
    @PreAuthorize("hasAnyAuthority('TEACHER','COLLEGE_ADMIN','DEPT_ADMIN','STUDENT')")
    public R<List<Organization>> getMajors() {
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Organization::getOrgType, "MAJOR");
        wrapper.eq(Organization::getStatus, 1);
        wrapper.orderByAsc(Organization::getSortOrder);
        return R.ok(organizationService.list(wrapper));
    }

    @GetMapping("/depts")
    @PreAuthorize("hasAnyAuthority('TEACHER','COLLEGE_ADMIN','DEPT_ADMIN')")
    public R<List<Organization>> getDepts() {
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Organization::getOrgType, "DEPT");
        wrapper.eq(Organization::getStatus, 1);
        wrapper.orderByAsc(Organization::getSortOrder);
        return R.ok(organizationService.list(wrapper));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> save(@RequestBody Organization org) {
        org.setStatus(1);
        return organizationService.save(org) ? R.ok() : R.fail();
    }

    @PutMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> update(@RequestBody Organization org) {
        return organizationService.updateById(org) ? R.ok() : R.fail();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> delete(@PathVariable Long id) {
        return organizationService.removeById(id) ? R.ok() : R.fail();
    }
}
