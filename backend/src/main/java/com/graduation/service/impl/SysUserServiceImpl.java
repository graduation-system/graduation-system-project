package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.entity.SysUser;
import com.graduation.mapper.SysUserMapper;
import com.graduation.service.SysUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@RequiredArgsConstructor
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    private final CacheHelper cacheHelper;
    private final RedisTemplate<String,String> redisTemplate;

    @Override
    public SysUser getByUsername(String username) {
        if(redisTemplate.opsForValue().get("username:"+username)!=null){
            String sysUserJSON = redisTemplate.opsForValue().get("username:" + username);
            return JSONObject.parseObject(sysUserJSON, SysUser.class);
        }else{
            SysUser sysUser = baseMapper.selectByUsername(username);
            redisTemplate.opsForValue().set("username:"+username,JSONObject.toJSONString(sysUser),15, TimeUnit.DAYS);
            return sysUser;
        }
    }

    @Override
    public SysUser getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || StrUtil.isBlank(auth.getName())) {
            return null;
        }
        return getByUsername(auth.getName());
    }

    @Override
    public boolean updateAdvisor(Long userId, Long advisorId) {
        SysUser user = getById(userId);
        Long oldAdvisorId = user != null ? user.getAdvisorId() : null;
        
        LambdaUpdateWrapper<SysUser> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysUser::getId, userId).set(SysUser::getAdvisorId, advisorId);
        boolean result = update(updateWrapper);
        
        // 修改导师会影响该学生的 myPhase 缓存（事务提交后执行）
        cacheHelper.evictAfterCommit("myPhase", "current_" + userId);
        cacheHelper.evictAfterCommit("myPhase", "can_" + userId);
        // 也影响 userList 缓存（因为列表可能包含导师信息）
        evictUserRoleCacheAfterCommit();
        // 清除旧导师和新导师的候选人缓存
        if (oldAdvisorId != null) {
            cacheHelper.evictAfterCommit("candidates", String.valueOf(oldAdvisorId));
        }
        if (advisorId != null) {
            cacheHelper.evictAfterCommit("candidates", String.valueOf(advisorId));
        }
        return result;
    }

    @Override
    public boolean save(SysUser entity) {
        boolean result = super.save(entity);
        if (result) {
            evictUserRoleCacheAfterCommit();
        }
        return result;
    }

    @Override
    public boolean updateById(SysUser entity) {
        boolean result = super.updateById(entity);
        // 用户信息变更，清除 userList 缓存（事务提交后执行）
        if (result) {
            evictUserRoleCacheAfterCommit();
            // 如果修改了 grade/advisorId/isDoubleInnovation，会影响学生阶段判断
            if (entity.getId() != null) {
                cacheHelper.evictAfterCommit("myPhase", "current_" + entity.getId());
                cacheHelper.evictAfterCommit("myPhase", "can_" + entity.getId());
            }
        }
        return result;
    }

    @Override
    public boolean removeById(Serializable id) {
        boolean result = super.removeById(id);
        if (result) {
            evictUserRoleCacheAfterCommit();
        }
        return result;
    }

    @Override
    public boolean updateDoubleInnovationFlag(Long userId, Integer flag) {
        LambdaUpdateWrapper<SysUser> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysUser::getId, userId).set(SysUser::getIsDoubleInnovation, flag);
        boolean result = update(updateWrapper);
        if (result) {
            evictUserRoleCacheAfterCommit();
            cacheHelper.evictAfterCommit("myPhase", "current_" + userId);
            cacheHelper.evictAfterCommit("myPhase", "can_" + userId);
        }
        return result;
    }

    /**
     * 清除 userList 缓存中所有角色的缓存（按缓存键精确清除）
     */
    private void evictUserRoleCache() {
        cacheHelper.evict("userList", "role_TEACHER");
        cacheHelper.evict("userList", "role_STUDENT");
        cacheHelper.evict("userList", "role_all");
    }

    /**
     * 事务提交后清除 userList 缓存中所有角色的缓存
     */
    private void evictUserRoleCacheAfterCommit() {
        cacheHelper.evictAfterCommit("userList", "role_TEACHER");
        cacheHelper.evictAfterCommit("userList", "role_STUDENT");
        cacheHelper.evictAfterCommit("userList", "role_all");
    }

    /**
     * 查询教师/学生列表（带缓存）
     */
    @Cacheable(value = "userList", key = "'role_' + (#roleType != null ? #roleType : 'all')")
    public List<SysUser> listByRole(String roleType) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getStatus, 1);
        if ("TEACHER".equals(roleType)) {
            wrapper.and(w -> w.like(SysUser::getRoleCodes, "TEACHER"));
        } else if ("STUDENT".equals(roleType)) {
            wrapper.and(w -> w.like(SysUser::getRoleCodes, "STUDENT"));
        }
        wrapper.orderByAsc(SysUser::getId);
        return list(wrapper);
    }
}
