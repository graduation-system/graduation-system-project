package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.entity.Organization;

public interface OrganizationService extends IService<Organization> {
    Organization getParent(Long orgId);
}
