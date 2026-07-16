package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.entity.SysUser;

public interface SysUserService extends IService<SysUser> {
    SysUser getByUsername(String username);
    SysUser getCurrentUser();
    boolean updateAdvisor(Long userId, Long advisorId);
}
