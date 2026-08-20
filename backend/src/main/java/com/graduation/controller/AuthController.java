package com.graduation.controller;

import com.graduation.config.CasProperties;
import com.graduation.config.JwtUtil;
import com.graduation.dto.LoginDTO;
import com.graduation.dto.SwitchRoleDTO;
import com.graduation.entity.SysUser;
import com.graduation.result.R;
import com.graduation.service.CasService;
import com.graduation.service.SysUserService;
import com.graduation.vo.LoginVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final SysUserService sysUserService;
    private final CasService casService;
    private final CasProperties casProperties;

    @PostMapping("/login")
    public R<LoginVO> login(@RequestBody LoginDTO dto, HttpServletResponse response) {
        log.info("Local login requested: username={}", dto.getUsername());
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));
            SysUser user = sysUserService.getByUsername(dto.getUsername());
            if (user == null || user.getStatus() != 1) {
                log.warn("Local login rejected: username={}, reason=user_not_found_or_disabled", dto.getUsername());
                return R.fail("账户不存在或已被禁用");
            }

            // 首次登录默认进入权限最高的角色，后续可在前端手动切换。
            String activeRole = highestRole(user.getRoleCodes());
            String token = jwtUtil.generateToken(user.getUsername(), user.getRoleCodes(), activeRole);
            response.setHeader("Authorization", token);
            response.setHeader("Access-Token-Expire", String.valueOf(jwtUtil.parseToken(token).getExpiration().getTime()));

            LoginVO vo = new LoginVO();
            vo.setToken(token);
            vo.setUserId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setRealName(user.getRealName());
            vo.setRoles(user.getRoleCodes());
            vo.setUserType(activeRole);
            vo.setGrade(user.getGrade());
            vo.setAdvisorId(user.getAdvisorId());
            if (user.getAdvisorId() != null) {
                SysUser advisor = sysUserService.getById(user.getAdvisorId());
                vo.setAdvisorName(advisor != null ? advisor.getRealName() : null);
            }
            log.info("Local login succeeded: username={}", user.getUsername());
            return R.ok(vo);
        } catch (DisabledException e) {
            // Spring Security 在密码校验前会识别禁用账户，单独提示以避免误导用户。
            log.warn("Local login rejected: username={}, reason=user_disabled", dto.getUsername());
            return R.fail("账户已被禁用，请联系管理员启用后再登录");
        } catch (Exception e) {
            log.warn("Local login failed: username={}, reason={}", dto.getUsername(), e.getClass().getSimpleName(), e);
            return R.fail("用户名或密码错误");
        }
    }

    /**
     * CAS 回调接口：接收 ticket，验证后重定向到前端登录页并带上 token
     * CAS 是通过浏览器重定向回来的，所以不能用 JSON 响应
     */
    @GetMapping("/cas-callback")
    public void casCallback(@RequestParam(required = false) String ticket,
                            @RequestParam(required = false) String error,
                            HttpServletResponse response) throws Exception {
        log.info("CAS callback received: ticket={}, error={}", maskTicket(ticket), error);
        if (error != null) {
            log.warn("CAS callback rejected: reason=cas_login_failed, error={}", error);
            redirect(response, "cas_login_failed", null);
            return;
        }

        if (ticket == null || ticket.isBlank()) {
            log.warn("CAS callback rejected: reason=no_ticket");
            redirect(response, "no_ticket", null);
            return;
        }

        try {
            CasService.CasUserInfo casUserInfo = casService.validateTicket(ticket);
            if (!casUserInfo.isSuccess()) {
                log.warn("CAS ticket validation failed: ticket={}, errorCode={}, message={}",
                        maskTicket(ticket), casUserInfo.getErrorCode(), casUserInfo.getErrorMessage());
                redirect(response, casUserInfo.getErrorCode(), null);
                return;
            }

            log.info("CAS ticket validation succeeded: ticket={}, candidates={}",
                    maskTicket(ticket), candidates(casUserInfo));
            SysUser user = findLocalUser(casUserInfo);
            if (user == null) {
                log.warn("CAS local user not found: ticket={}, candidates={}",
                        maskTicket(ticket), candidates(casUserInfo));
                redirect(response, "user_not_found", firstCandidate(casUserInfo));
                return;
            }
            if (user.getStatus() != 1) {
                log.warn("CAS local user disabled: ticket={}, username={}", maskTicket(ticket), user.getUsername());
                redirect(response, "user_disabled", null);
                return;
            }

            if (casUserInfo.getName() != null && !casUserInfo.getName().isEmpty()) {
                user.setRealName(casUserInfo.getName());
            }
            if (casUserInfo.getEmail() != null && !casUserInfo.getEmail().isEmpty()) {
                user.setEmail(casUserInfo.getEmail());
            }
            if (casUserInfo.getMobile() != null && !casUserInfo.getMobile().isEmpty()) {
                user.setPhone(casUserInfo.getMobile());
            }
            sysUserService.updateById(user);

            String token = jwtUtil.generateToken(user.getUsername(), user.getRoleCodes(), highestRole(user.getRoleCodes()));
            log.info("CAS login succeeded: ticket={}, username={}", maskTicket(ticket), user.getUsername());
            redirect(response, "", token);

        } catch (Exception e) {
            log.error("CAS callback failed unexpectedly: ticket={}", maskTicket(ticket), e);
            redirect(response, "cas_response_invalid", null);
        }
    }

    @GetMapping("/cas/login")
    public void casLogin(HttpServletResponse response) throws Exception {
        String loginUrl = casProperties.getLoginUrl()
                + "?service=" + encode(casProperties.getServiceUrl());
        log.info("CAS login redirect: loginUrl={}, serviceUrl={}", casProperties.getLoginUrl(), casProperties.getServiceUrl());
        response.sendRedirect(loginUrl);
    }

    /**
     * 获取 CAS 注销 URL
     */
    @GetMapping("/cas-logout-url")
    public R<String> getCasLogoutUrl() {
        String serviceUrl = casProperties.getLogoutUrl()
                + "?service=" + encode(casProperties.getFrontendLoginUrl());
        return R.ok(serviceUrl);
    }

    @GetMapping("/info")
    public R<LoginVO> info(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtil.getUsernameFromToken(token);
        SysUser user = sysUserService.getByUsername(username);
        if (user == null) {
            return R.fail("用户不存在");
        }
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRoles(user.getRoleCodes());
        String activeRole = jwtUtil.getActiveRoleFromToken(token);
        vo.setUserType(hasRole(user.getRoleCodes(), activeRole) ? activeRole : highestRole(user.getRoleCodes()));
        vo.setGrade(user.getGrade());
        vo.setAdvisorId(user.getAdvisorId());
        if (user.getAdvisorId() != null) {
            SysUser advisor = sysUserService.getById(user.getAdvisorId());
            vo.setAdvisorName(advisor != null ? advisor.getRealName() : null);
        }
        return R.ok(vo);
    }

    /**
     * 切换当前会话所使用的角色。目标角色必须属于当前登录用户，切换后签发新令牌。
     */
    @PostMapping("/switch-role")
    public R<LoginVO> switchRole(@RequestBody SwitchRoleDTO dto,
                                 @RequestHeader("Authorization") String authHeader,
                                 HttpServletResponse response) {
        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtil.getUsernameFromToken(token);
        SysUser user = sysUserService.getByUsername(username);
        String targetRole = dto == null || dto.getRole() == null ? null : dto.getRole().trim();
        if (user == null || user.getStatus() != 1) {
            return R.fail("账户不存在或已被禁用");
        }
        if (!hasRole(user.getRoleCodes(), targetRole)) {
            return R.fail("无权切换到该角色");
        }

        String newToken = jwtUtil.generateToken(user.getUsername(), user.getRoleCodes(), targetRole);
        response.setHeader("Authorization", newToken);
        response.setHeader("Access-Token-Expire", String.valueOf(jwtUtil.parseToken(newToken).getExpiration().getTime()));

        LoginVO vo = new LoginVO();
        vo.setToken(newToken);
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRoles(user.getRoleCodes());
        vo.setUserType(targetRole);
        vo.setGrade(user.getGrade());
        vo.setAdvisorId(user.getAdvisorId());
        if (user.getAdvisorId() != null) {
            SysUser advisor = sysUserService.getById(user.getAdvisorId());
            vo.setAdvisorName(advisor != null ? advisor.getRealName() : null);
        }
        return R.ok(vo);
    }

    private boolean hasRole(String roleCodes, String role) {
        if (roleCodes == null || roleCodes.isBlank() || role == null || role.isBlank()) {
            return false;
        }
        return Arrays.stream(roleCodes.split(","))
                .map(String::trim)
                .anyMatch(role::equals);
    }

    private String highestRole(String roleCodes) {
        List<String> rolePriority = Arrays.asList("COLLEGE_ADMIN", "DEPT_ADMIN", "TEACHER", "STUDENT");
        if (roleCodes == null || roleCodes.isEmpty()) {
            return null;
        }
        for (String priorityRole : rolePriority) {
            for (String userRole : roleCodes.split(",")) {
                if (priorityRole.equals(userRole.trim())) {
                    return priorityRole;
                }
            }
        }
        return null;
    }

    private SysUser findLocalUser(CasService.CasUserInfo info) {
        for (String candidate : candidates(info)) {
            SysUser user = sysUserService.getByUsername(candidate);
            if (user != null) {
                return user;
            }
        }
        return null;
    }

    private String firstCandidate(CasService.CasUserInfo info) {
        return candidates(info).stream().findFirst().orElse(null);
    }

    private Set<String> candidates(CasService.CasUserInfo info) {
        Set<String> candidates = new LinkedHashSet<>();
        addCandidate(candidates, info.getLocalAccount());
        addCandidate(candidates, info.getStudentNo());
        addCandidate(candidates, info.getXh());
        addCandidate(candidates, info.getStaffNo());
        addCandidate(candidates, info.getGh());
        addCandidate(candidates, info.getAccount());
        addCandidate(candidates, info.getSsoAccount());
        addCandidate(candidates, info.getCasUser());
        return candidates;
    }

    private void addCandidate(Set<String> candidates, String value) {
        if (value != null && !value.isBlank()) {
            candidates.add(value.trim());
        }
    }

    private void redirect(HttpServletResponse response, String error, String account) throws Exception {
        StringBuilder url = new StringBuilder(casProperties.getFrontendLoginUrl());
        if (error != null && !error.isBlank()) {
            url.append("?error=").append(encode(error));
            if (account != null && !account.isBlank()) {
                url.append("&account=").append(encode(account));
            }
        } else {
            url.append("?token=").append(encode(account));
        }
        response.sendRedirect(url.toString());
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String maskTicket(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            return "<empty>";
        }
        return ticket.length() <= 12 ? ticket : ticket.substring(0, 12) + "...";
    }
}
