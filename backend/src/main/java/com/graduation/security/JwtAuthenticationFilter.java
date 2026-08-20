package com.graduation.security;

import com.graduation.config.JwtUtil;
import com.graduation.entity.SysUser;
import com.graduation.service.SysUserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;
    private final SysUserService sysUserService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = authHeader.substring(7);
        if (!jwtUtil.validateToken(token)) {
            filterChain.doFilter(request, response);
            return;
        }
        String username = jwtUtil.getUsernameFromToken(token);
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            SysUser currentUser = sysUserService.getByUsername(username);
            if (currentUser == null) {
                filterChain.doFilter(request, response);
                return;
            }
            if (currentUser.getStatus() != 1) {
                request.setAttribute("authErrorMessage", "账户已被禁用，请联系管理员");
                filterChain.doFilter(request, response);
                return;
            }
            // 身份（角色）变化后，旧令牌里的角色集合与数据库不一致，要求用户重新登录。
            if (!normalizeRoles(jwtUtil.getRolesFromToken(token)).equals(normalizeRoles(currentUser.getRoleCodes()))) {
                request.setAttribute("authErrorMessage", "用户身份已变更，请重新登录后获取新身份");
                filterChain.doFilter(request, response);
                return;
            }
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            String activeRole = jwtUtil.getActiveRoleFromToken(token);
            boolean hasActiveRole = activeRole != null && userDetails.getAuthorities().stream()
                    .anyMatch(authority -> activeRole.equals(authority.getAuthority()));

            // activeRole 存在但已不属于该用户时，不建立认证上下文，避免角色被回收后旧令牌越权。
            if (activeRole != null && !hasActiveRole) {
                filterChain.doFilter(request, response);
                return;
            }

            // 旧令牌没有 activeRole，按原先全部角色授权，避免升级瞬间强制全部用户退出。
            // 新令牌则只授予当前切换中的角色，保证前后端权限视图一致。
            List<SimpleGrantedAuthority> authorities = activeRole != null
                    ? List.of(new SimpleGrantedAuthority(activeRole))
                    : userDetails.getAuthorities().stream()
                            .map(authority -> new SimpleGrantedAuthority(authority.getAuthority()))
                            .toList();
            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    userDetails, null, authorities);
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authToken);
        }
        filterChain.doFilter(request, response);
    }

    private String normalizeRoles(String roles) {
        if (roles == null || roles.isBlank()) return "";
        return String.join(",", new TreeSet<>(Arrays.stream(roles.split(","))
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .toList()));
    }
}
