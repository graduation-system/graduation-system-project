package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.entity.Organization;

import java.util.List;

public interface OrganizationService extends IService<Organization> {
    Organization getParent(Long orgId);
    List<Organization> getMajors();
    List<Organization> getDepts();
    List<Organization> getAllTree();
}
