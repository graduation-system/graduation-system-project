package com.graduation.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.graduation.result.R;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class UnifiedExceptionHandler implements AuthenticationEntryPoint, org.springframework.security.web.access.AccessDeniedHandler {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException, ServletException {
        response.setContentType("application/json;charset=UTF-8");
        String msg = "未登录或token已过期";
        Object authErrorMessage = request.getAttribute("authErrorMessage");
        if (authErrorMessage instanceof String message && !message.isBlank()) {
            msg = message;
        } else if (authException instanceof BadCredentialsException) {
            msg = "用户名或密码错误";
        } else if (authException instanceof DisabledException) {
            msg = "账户已被禁用";
        } else if (authException instanceof LockedException) {
            msg = "账户已被锁定";
        } else if (authException instanceof AuthenticationCredentialsNotFoundException) {
            msg = "认证失败:" + authException.getMessage();
        }
        response.setStatus(401);
        response.getWriter().write(new ObjectMapper().writeValueAsString(R.fail(msg)));
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(403);
        response.getWriter().write(new ObjectMapper().writeValueAsString(R.fail("权限不足")));
    }
}
