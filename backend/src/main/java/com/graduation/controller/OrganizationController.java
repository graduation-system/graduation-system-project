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
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/org")
@RequiredArgsConstructor
@Slf4j
public class OrganizationController {

    private final OrganizationService organizationService;

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<PageResult<Organization>> page(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String orgType) {
        current = Math.max(current, 1);
        size = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(keyword != null && !keyword.isBlank(), Organization::getName, keyword == null ? null : keyword.trim())
                .eq(orgType != null && !orgType.isBlank(), Organization::getOrgType, orgType)
                .orderByAsc(Organization::getSortOrder).orderByAsc(Organization::getId);
        Page<Organization> result = organizationService.page(new Page<>(current, size), wrapper);
        return R.ok(new PageResult<>(result.getTotal(), result.getRecords(), result.getCurrent(), result.getSize()));
    }

    @GetMapping("/tree")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<List<Organization>> getTree() {
        List<Organization> all = organizationService.getAllTree();
        log.info("[OrgTree] returned {} orgs: {}", all.size(), all.stream().map(o -> o.getName() + "(className=" + o.getClassName() + ")").collect(Collectors.toList()));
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
        return organizationService.save(org) ? R.ok() : R.fail("新增机构失败");
    }

    @PutMapping
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> update(@RequestBody Organization org) {
        return organizationService.updateById(org) ? R.ok() : R.fail("更新机构失败");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('COLLEGE_ADMIN')")
    public R<Void> delete(@PathVariable Long id) {
        organizationService.removeById(id);
        return R.ok();
    }
}
