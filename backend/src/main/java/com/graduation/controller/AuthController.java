package com.graduation.controller;

import com.graduation.config.CasProperties;
import com.graduation.config.JwtUtil;
import com.graduation.dto.LoginDTO;
import com.graduation.entity.SysUser;
import com.graduation.result.R;
import com.graduation.service.CasService;
import com.graduation.service.SysUserService;
import com.graduation.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final SysUserService sysUserService;
    private final CasService casService;
    private final CasProperties casProperties;
    private final RestTemplate restTemplate;

    @GetMapping("/debug-password")
    public R<String> debugPassword(@RequestParam String password) {
        String hash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(password);
        return R.ok(hash);
    }

    @PostMapping("/login")
    public R<LoginVO> login(@RequestBody LoginDTO dto, HttpServletResponse response) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));
            SysUser user = sysUserService.getByUsername(dto.getUsername());
            if (user == null || user.getStatus() != 1) {
                return R.fail("账户不存在或已被禁用");
            }

            // ====== 修改部分 开始 ======
            // 定义权限优先级（从高到低）
            List<String> rolePriority = Arrays.asList("COLLEGE_ADMIN", "DEPT_ADMIN", "TEACHER", "STUDENT");

            String highestRole = null;
            if (user.getRoleCodes() != null && !user.getRoleCodes().isEmpty()) {
                // 按优先级遍历，用户拥有的第一个匹配的角色即为最高权限
                for (String priorityRole : rolePriority) {
                    for (String userRole : user.getRoleCodes().split(",")) {
                        if (priorityRole.equals(userRole.trim())) {
                            highestRole = priorityRole;
                            break; // 找到最高权限，跳出内层循环
                        }
                    }
                    if (highestRole != null) {
                        break; // 已经找到最高权限，跳出外层循环
                    }
                }
            }

            String token = jwtUtil.generateToken(user.getUsername(), user.getRoleCodes());
            response.setHeader("Authorization", token);
            response.setHeader("Access-Token-Expire", String.valueOf(jwtUtil.parseToken(token).getExpiration().getTime()));

            LoginVO vo = new LoginVO();
            vo.setToken(token);
            vo.setUserId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setRealName(user.getRealName());
            vo.setRoles(user.getRoleCodes());
            vo.setUserType(highestRole);
            vo.setGrade(user.getGrade());
            vo.setAdvisorId(user.getAdvisorId());
            if (user.getAdvisorId() != null) {
                SysUser advisor = sysUserService.getById(user.getAdvisorId());
                vo.setAdvisorName(advisor != null ? advisor.getRealName() : null);
            }
            return R.ok(vo);
        } catch (Exception e) {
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
        if (error != null) {
            // CAS 认证失败
            String redirectUrl = "http://localhost:5173/login?error=" + error;
            response.sendRedirect(redirectUrl);
            return;
        }

        if (ticket == null || ticket.isEmpty()) {
            String redirectUrl = "http://localhost:5173/login?error=no_ticket";
            response.sendRedirect(redirectUrl);
            return;
        }

        try {
            // 1. 向 CAS 服务器验证 ticket
            CasService.CasUserInfo casUserInfo = casService.validateTicket(ticket);
            if (!casUserInfo.isSuccess()) {
                response.sendRedirect("http://localhost:5173/login?error=cas_validation_failed");
                return;
            }

            // 2. 根据 CAS 返回的 account（学号/工号）查找本地用户
            String account = casUserInfo.getAccount();
            SysUser user = sysUserService.getByUsername(account);
            if (user == null) {
                response.sendRedirect("http://localhost:5173/login?error=user_not_found&account=" + account);
                return;
            }
            if (user.getStatus() != 1) {
                response.sendRedirect("http://localhost:5173/login?error=user_disabled");
                return;
            }

            // 3. 同步 CAS 返回的用户信息到本地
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

            // 4. 生成 JWT
            String token = generateTokenForUser(user);

            // 5. 重定向到前端登录页，带上 token（前端会存 localStorage 并跳转首页）
            String redirectUrl = "http://localhost:5173/login?token=" + token;
            response.sendRedirect(redirectUrl);

        } catch (Exception e) {
            response.sendRedirect("http://localhost:5173/login?error=cas_exception");
        }
    }

    /**
     * 为用户生成 JWT token 字符串
     */
    private String generateTokenForUser(SysUser user) {
        List<String> rolePriority = Arrays.asList("COLLEGE_ADMIN", "DEPT_ADMIN", "TEACHER", "STUDENT");
        String highestRole = null;
        if (user.getRoleCodes() != null && !user.getRoleCodes().isEmpty()) {
            for (String priorityRole : rolePriority) {
                for (String userRole : user.getRoleCodes().split(",")) {
                    if (priorityRole.equals(userRole.trim())) {
                        highestRole = priorityRole;
                        break;
                    }
                }
                if (highestRole != null) break;
            }
        }
        return jwtUtil.generateToken(user.getUsername(), user.getRoleCodes());
    }

    /**
     * 获取 CAS 注销 URL
     */
    @GetMapping("/cas-logout-url")
    public R<String> getCasLogoutUrl() {
        String serviceUrl = casProperties.getLogoutUrl()
                + "?service=" + getFrontendBaseUrl();
        return R.ok(serviceUrl);
    }

    /**
     * CAS 调试接口：手动传入 ticket，查看 CAS 返回的原始 XML 和解析结果
     * 用于排查 XML 解析问题、了解 CAS 返回的数据结构
     */
    @GetMapping("/cas-debug")
    public Map<String, Object> casDebug(@RequestParam String ticket) {
        Map<String, Object> result = new HashMap<>();

        // 1. 构建请求 URL
        String serviceUrl = getCurrentServiceUrl();
        String encodedService = URLEncoder.encode(serviceUrl, StandardCharsets.UTF_8);
        String serviceValidateUrl = casProperties.getValidateUrl()
                + "?ticket=" + ticket
                + "&service=" + encodedService;
        result.put("requestUrl", serviceValidateUrl);

        // 2. 调用 CAS 服务器，获取原始 XML
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(serviceValidateUrl, String.class);
            String rawXml = response.getBody() != null ? response.getBody() : "(空响应)";
            result.put("rawResponse", rawXml);
            result.put("statusCode", response.getStatusCode().value());

            // 3. 用 CasService 解析
            CasService.CasUserInfo userInfo = casService.validateTicket(ticket, serviceUrl);
            result.put("parsedSuccess", userInfo.isSuccess());
            result.put("parsedAccount", userInfo.getAccount());
            result.put("parsedName", userInfo.getName());
            result.put("parsedEmail", userInfo.getEmail());
            result.put("parsedMobile", userInfo.getMobile());
            result.put("parsedDeptName", userInfo.getDeptName());
            result.put("parsedType", userInfo.getType());
            result.put("parsedTypeName", userInfo.getTypeName());
            result.put("parsedAttributes", userInfo.getAttributes());
            if (!userInfo.isSuccess()) {
                result.put("errorMessage", userInfo.getErrorMessage());
            }
        } catch (Exception e) {
            result.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取当前服务的完整 URL（用于 CAS service 参数）
     */
    private String getCurrentServiceUrl() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            String scheme = req.getScheme();
            String serverName = req.getServerName();
            int serverPort = req.getServerPort();
            String contextPath = req.getContextPath();
            String portStr = (serverPort == 80 || serverPort == 443) ? "" : ":" + serverPort;
            return scheme + "://" + serverName + portStr + contextPath + "/auth/cas-callback";
        }
        return "http://localhost:8080/api/auth/cas-callback";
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
        vo.setGrade(user.getGrade());
        vo.setAdvisorId(user.getAdvisorId());
        return R.ok(vo);
    }

    /**
     * 获取前端基础 URL（用于 CAS service 参数）
     */
    private String getFrontendBaseUrl() {
        return "http://localhost:5173";
    }
}
