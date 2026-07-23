package com.graduation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.entity.Organization;
import com.graduation.mapper.OrganizationMapper;
import com.graduation.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.List;

@RequiredArgsConstructor
@Service
public class OrganizationServiceImpl extends ServiceImpl<OrganizationMapper, Organization> implements OrganizationService {

    private final CacheHelper cacheHelper;

    @Override
    @Cacheable(value = "organizations", key = "'majors'")
    public List<Organization> getMajors() {
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Organization::getOrgType, "MAJOR");
        wrapper.eq(Organization::getStatus, 1);
        wrapper.orderByAsc(Organization::getSortOrder);
        return list(wrapper);
    }

    @Override
    @Cacheable(value = "organizations", key = "'depts'")
    public List<Organization> getDepts() {
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Organization::getOrgType, "DEPT");
        wrapper.eq(Organization::getStatus, 1);
        wrapper.orderByAsc(Organization::getSortOrder);
        return list(wrapper);
    }

    @Override
    @Cacheable(value = "organizations", key = "'tree'")
    public List<Organization> getAllTree() {
        return list();
    }

    @Override
    public Organization getParent(Long orgId) {
        return getById(orgId);
    }

    @Override
    public boolean save(Organization entity) {
        boolean result = super.save(entity);
        if (result) {
            cacheHelper.clearAfterCommit("organizations");
        }
        return result;
    }

    @Override
    public boolean updateById(Organization entity) {
        boolean result = super.updateById(entity);
        if (result) {
            cacheHelper.clearAfterCommit("organizations");
        }
        return result;
    }

    @Override
    public boolean removeById(Serializable id) {
        boolean result = super.removeById(id);
        if (result) {
            cacheHelper.clearAfterCommit("organizations");
        }
        return result;
    }
}