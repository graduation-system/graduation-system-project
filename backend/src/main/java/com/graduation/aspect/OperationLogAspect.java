package com.graduation.aspect;

import com.graduation.entity.OperationLog;
import com.graduation.entity.SysUser;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.result.R;
import com.graduation.service.SysUserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 为没有既有细粒度日志的成功写操作统一补充审计日志。
 * 已存在业务日志的课题、志愿、资格、分配及导出接口不在此重复记录。
 */
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class OperationLogAspect {

    private static final Map<String, String> TARGET_TYPES = Map.of(
            "OrganizationController", "ORGANIZATION",
            "ProfileController", "PROFILE",
            "TimeNodeController", "TIME_NODE",
            "UserController", "USER",
            "DoubleInnovationController", "DOUBLE_INNOVATION",
            "AuthController", "AUTHENTICATION",
            "AssignmentController", "MENTOR_ASSIGNMENT"
    );

    private final OperationLogMapper operationLogMapper;
    private final SysUserService sysUserService;

    @Pointcut("execution(public com.graduation.result.R *(..)) && within(com.graduation.controller..*)")
    public void controllerResultMethod() {
    }

    @AfterReturning(pointcut = "controllerResultMethod()", returning = "result")
    public void recordSuccessfulWrite(JoinPoint joinPoint, R<?> result) {
        if (result == null || result.getCode() == null || result.getCode() != 200) {
            return;
        }
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return;
        }

        HttpServletRequest request = attributes.getRequest();
        if (!isAuditableWrite(request)) {
            return;
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return;
        }
        SysUser user = sysUserService.getByUsername(authentication.getName());
        if (user == null) {
            return;
        }

        String controllerName = joinPoint.getTarget().getClass().getSimpleName();
        String method = request.getMethod();
        OperationLog operationLog = new OperationLog();
        operationLog.setUserId(user.getId());
        operationLog.setUserName(user.getRealName() == null || user.getRealName().isBlank() ? user.getUsername() : user.getRealName());
        operationLog.setOperationType(operationType(method));
        operationLog.setOperationDesc(operationDescription(controllerName, joinPoint.getSignature().getName(), request.getRequestURI()));
        operationLog.setTargetType(TARGET_TYPES.getOrDefault(controllerName, controllerName.replace("Controller", "").toUpperCase()));
        operationLog.setTargetId(resolveTargetId(joinPoint.getArgs(), request));
        operationLog.setIpAddress(resolveClientIp(request));
        operationLog.setCreateTime(LocalDateTime.now());

        try {
            operationLogMapper.insert(operationLog);
        } catch (Exception exception) {
            // 审计失败不能影响已经成功完成的业务操作。
            log.warn("记录统一操作日志失败: {}", exception.getMessage());
        }
    }

    private boolean isAuditableWrite(HttpServletRequest request) {
        String method = request.getMethod();
        if (!(HttpMethod.POST.matches(method) || HttpMethod.PUT.matches(method)
                || HttpMethod.PATCH.matches(method) || HttpMethod.DELETE.matches(method))) {
            return false;
        }
        String uri = request.getRequestURI();
        return !uri.startsWith("/operation-log")
                && !uri.startsWith("/topic")
                && !uri.startsWith("/selection")
                && !uri.startsWith("/qualification")
                && !uri.startsWith("/export")
                && !uri.equals("/assignment/auto-assign")
                && !uri.equals("/assignment/manual");
    }

    private String operationType(String httpMethod) {
        return switch (httpMethod) {
            case "POST" -> "新增/提交";
            case "PUT", "PATCH" -> "修改";
            case "DELETE" -> "删除";
            default -> "操作";
        };
    }

    private String operationDescription(String controllerName, String methodName, String uri) {
        String target = TARGET_TYPES.getOrDefault(controllerName, controllerName.replace("Controller", ""));
        return operationTypeForDescription(uri) + target + "（" + methodName + "）";
    }

    private String operationTypeForDescription(String uri) {
        if (uri == null) return "执行";
        if (uri.contains("/status/")) return "更新状态";
        if (uri.contains("/password")) return "修改密码";
        if (uri.contains("/switch-role")) return "切换角色";
        if (uri.contains("/review/")) return "审核";
        return "执行";
    }

    private Long resolveTargetId(Object[] args, HttpServletRequest request) {
        String[] pathParts = request.getRequestURI().split("/");
        for (int index = pathParts.length - 1; index >= 0; index--) {
            try {
                return Long.valueOf(pathParts[index]);
            } catch (NumberFormatException ignored) {
                // Continue looking for a numeric path variable.
            }
        }
        for (Object arg : args) {
            if (arg == null) continue;
            if (arg instanceof Long id) return id;
            try {
                Field idField = arg.getClass().getDeclaredField("id");
                idField.setAccessible(true);
                Object value = idField.get(arg);
                if (value instanceof Long id) return id;
                if (value instanceof Number number) return number.longValue();
            } catch (NoSuchFieldException | IllegalAccessException ignored) {
                // The argument simply has no directly usable ID.
            }
        }
        return null;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        return realIp == null || realIp.isBlank() ? request.getRemoteAddr() : realIp;
    }
}
