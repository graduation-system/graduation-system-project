package com.graduation.security;

import com.graduation.entity.SysUser;
import com.graduation.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final SysUserService sysUserService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = sysUserService.getByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        String roleCodes = user.getRoleCodes();
        System.out.println("========== DEBUG loadUserByUsername ==========");
        System.out.println("username: " + username);
        System.out.println("roleCodes from DB: [" + roleCodes + "]");
        List<SimpleGrantedAuthority> authorities = Arrays.stream(roleCodes.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
        System.out.println("authorities loaded: " + authorities);
        System.out.println("===============================================");
        return new org.springframework.security.core.userdetails.User(
                user.getUsername(), user.getPassword(), user.getStatus() == 1, true, true, true, authorities);
    }
}
