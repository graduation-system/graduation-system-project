package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.entity.SysUser;

import java.util.List;

public interface SysUserService extends IService<SysUser> {
    SysUser getByUsername(String username);
    SysUser getCurrentUser();
    boolean updateAdvisor(Long userId, Long advisorId);
    boolean updateDoubleInnovationFlag(Long userId, Integer flag);
    List<SysUser> listByRole(String roleType);
}
