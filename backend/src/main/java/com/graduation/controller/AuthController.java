package com.graduation.controller;

import com.graduation.config.CasProperties;
import com.graduation.config.JwtUtil;
import com.graduation.dto.LoginDTO;
import com.graduation.dto.SwitchRoleDTO;
import com.graduation.entity.OperationLog;
import com.graduation.entity.Organization;
import com.graduation.entity.SysUser;
import com.graduation.mapper.OperationLogMapper;
import com.graduation.result.R;
import com.graduation.service.CasService;
import com.graduation.service.OrganizationService;
import com.graduation.service.SysUserService;
import com.graduation.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    private final OperationLogMapper operationLogMapper;
    private final OrganizationService organizationService;

    /** 统一认证返回的组织名称形如「软件工程2402」：前缀为专业名，末 4 位为班级号。 */
    private static final Pattern CLASS_SUFFIX = Pattern.compile("^(.*?)(\\d{4})$");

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
                            HttpServletRequest request,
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

            log.info("CAS ticket validation succeeded: ticket={}, candidates={}, clientIp={}",
                    maskTicket(ticket), candidates(casUserInfo), resolveClientIp(request));
            // 记录统一认证接口返回的用户信息，便于核对属性映射与排查开户问题。
            log.info("CAS returned user info: ticket={}, {}", maskTicket(ticket), describeCasUser(casUserInfo));
            SysUser user = findLocalUser(casUserInfo);
            if (user == null) {
                // 统一账号首次登录：系统内查无此人时自动开户（JIT provisioning），
                // 建号后继续走正常登录流程（同步资料 + 签发 JWT）。
                user = createLocalUserFromCas(casUserInfo);
                if (user == null) {
                    log.warn("CAS local user not found and auto-create skipped: ticket={}, candidates={}",
                            maskTicket(ticket), candidates(casUserInfo));
                    redirect(response, "user_not_found", firstCandidate(casUserInfo));
                    return;
                }
                log.info("CAS auto-provisioned local user: ticket={}, username={}, role={}",
                        maskTicket(ticket), user.getUsername(), user.getRoleCodes());
                // 自动开户属于敏感操作，落审计日志，便于管理员追溯。
                recordAutoProvisionLog(user, casUserInfo, request);
            }
            if (user.getStatus() != 1) {
                log.warn("CAS local user disabled: ticket={}, username={}", maskTicket(ticket), user.getUsername());
                redirect(response, "user_disabled", null);
                return;
            }

            // 系统内已有该用户时以系统信息为准：只补空字段，不覆盖管理员维护的姓名/邮箱/手机/角色。
            if (isBlank(user.getRealName()) && !isBlank(casUserInfo.getName())) {
                user.setRealName(casUserInfo.getName());
            }
            if (isBlank(user.getEmail()) && !isBlank(casUserInfo.getEmail())) {
                user.setEmail(casUserInfo.getEmail());
            }
            if (isBlank(user.getPhone()) && !isBlank(casUserInfo.getMobile())) {
                user.setPhone(casUserInfo.getMobile());
            }
            // 老用户：只补全专业/班级/年级等空缺信息，不覆盖管理员已维护的数据。
            applyCasOrganization(user, casUserInfo,
                    hasRole(user.getRoleCodes(), "STUDENT") ? "STUDENT" : "TEACHER");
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

    /**
     * 统一账号首次登录自动开户（JIT provisioning）。
     * <p>用户名取哈工大统一认证返回的 accountName（学号/工号）；
     * 角色按 identityTypeCode / identityTypeName 推断（S02 或「学生」=学生，教师类=教师）；
     * 专业/班级/年级尝试用 organizationName 自动匹配本地机构，匹配不到则留空由管理员补全。</p>
     *
     * @return 新建（或并发场景下已存在）的本地用户；无法确定用户名时返回 null
     */
    private SysUser createLocalUserFromCas(CasService.CasUserInfo info) {
        String username = firstCandidate(info);
        if (isBlank(username)) {
            return null;
        }
        // 并发场景下可能已被另一次登录创建，先复查一次，避免重复插入。
        SysUser existing = sysUserService.getByUsername(username);
        if (existing != null) {
            return existing;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        // 统一账号用户不走本地密码登录，这里放一个随机密码占位，避免空密码。
        user.setPassword(new BCryptPasswordEncoder().encode(UUID.randomUUID().toString()));
        user.setRealName(isBlank(info.getName()) ? username : info.getName());
        user.setEmail(info.getEmail());
        user.setPhone(info.getMobile());
        String role = resolveCasRole(info);
        user.setRoleCodes(role);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        // 用统一认证返回的组织信息尽可能补全专业/班级/年级，匹配不到的部分留给管理员补。
        applyCasOrganization(user, info, role);
        try {
            boolean saved = sysUserService.save(user);
            return saved ? user : null;
        } catch (DuplicateKeyException e) {
            // 并发创建冲突：回查已存在的用户继续登录。
            return sysUserService.getByUsername(username);
        }
    }

    /**
     * 用统一认证返回的组织信息补全本地专业/班级/年级。
     * <p>学生：组织名形如「软件工程2402」，末 4 位为班级号（2402），前两位推年级（2024），
     * 剩下的「软件工程」到 organization(MAJOR) 里匹配；教师：组织名按系名匹配 organization(DEPT)。
     * 匹配不到的字段留空，由管理员在用户管理中补全。</p>
     */
    private void applyCasOrganization(SysUser user, CasService.CasUserInfo info, String role) {
        String organizationName = info.getOrganizationName();
        if (isBlank(organizationName)) {
            log.info("统一认证未返回组织信息，专业/班级留空待管理员补全: accountName={}", info.getAccountName());
            return;
        }
        String rawName = organizationName.trim();

        if ("STUDENT".equals(role)) {
            Matcher matcher = CLASS_SUFFIX.matcher(rawName);
            if (!matcher.matches()) {
                log.info("统一认证组织名称不含班级号，专业/班级留空: organizationName={}", rawName);
                return;
            }
            String majorName = matcher.group(1).trim();
            String classCode = matcher.group(2);
            // 已有机构（管理员维护过）时完全不动，避免覆盖。
            if (user.getOrgId() != null) {
                return;
            }
            Organization major = findMajor(majorName, classCode);
            if (major != null) {
                user.setOrgId(major.getId());
                user.setOrgType("MAJOR");
                log.info("统一认证补全专业成功: organizationName={}, majorId={}, majorName={}, classCode={}, grade={}",
                        rawName, major.getId(), major.getName(), classCode, "20" + classCode.substring(0, 2));
            } else {
                // 不自动建档：本地没有该专业时机构留空，等管理员在「组织机构」里建好同名专业，
                // 该学生下次统一登录会自动挂上（只有 orgId 为空时才会走到这里）。
                log.info("未匹配到专业，机构留空待管理员补全: organizationName={}, majorName={}, classCode={}, 建议专业名={}, 班级号段={}",
                        rawName, majorName, classCode, majorName, classCode);
            }
            // 班级/年级由 CAS 组织名可直接解析，即使专业没匹配上也先写入；
            // orgId 为空时 UserController.validateClassName 会直接跳过号段校验，不会产生冲突。
            if (isBlank(user.getClassName())) {
                user.setClassName(classCode);
            }
            if (isBlank(user.getGrade())) {
                user.setGrade("20" + classCode.substring(0, 2));
            }
            return;
        }

        if (user.getOrgId() != null) {
            return;
        }
        Organization dept = findDept(rawName);
        if (dept != null) {
            user.setOrgId(dept.getId());
            user.setOrgType("DEPT");
            log.info("统一认证补全系部成功: organizationName={}, deptId={}, deptName={}",
                    rawName, dept.getId(), dept.getName());
        } else {
            log.info("未匹配到系部，机构留空待管理员补全: organizationName={}", rawName);
        }
    }

    /**
     * 在 organization(MAJOR) 中按「专业名 + 班级号」匹配。
     * <p>专业名必须<b>完全相等</b>：统一认证返回「计算机科学与技术」时，
     * 只能命中同名的专业，绝不能因为包含关系命中「计算机科学与技术（科技学院）」这类独立学院专业。
     * 另外同名专业在表里按班级号段分成多行（class_name=2301/2302…），
     * 因此还要求班级号与 class_name 完全一致、或以其为前缀（与 {@code UserController.validateClassName} 规则一致）。</p>
     */
    private Organization findMajor(String majorName, String classCode) {
        List<Organization> majors = organizationService.lambdaQuery()
                .eq(Organization::getOrgType, "MAJOR")
                .list();
        Organization prefixMatch = null;
        for (Organization major : majors) {
            // 专业名精确匹配，杜绝「计算机科学与技术」误挂到「计算机科学与技术（科技学院）」
            if (!majorName.equals(major.getName() == null ? "" : major.getName().trim())) {
                continue;
            }
            String majorClassName = major.getClassName() == null ? "" : major.getClassName().trim();
            if (classCode.equals(majorClassName)) {
                return major;
            }
            if (!majorClassName.isEmpty() && classCode.startsWith(majorClassName) && prefixMatch == null) {
                prefixMatch = major;
            }
        }
        return prefixMatch;
    }

    /**
     * 在 organization(DEPT) 中按系部名匹配。
     * <p>系名通常是「专业名 + 系」，所以除了完全相等，也接受「专业名 + 系」这种写法。</p>
     */
    private Organization findDept(String casOrgName) {
        List<Organization> depts = organizationService.lambdaQuery()
                .eq(Organization::getOrgType, "DEPT")
                .list();
        for (Organization dept : depts) {
            String deptName = dept.getName() == null ? "" : dept.getName().trim();
            if (casOrgName.equals(deptName) || (casOrgName + "系").equals(deptName)) {
                return dept;
            }
        }
        return null;
    }

    /**
     * 依据哈工大统一认证返回的身份类型编码推断角色。
     * <p>规则：identityTypeCode 为 S02（学生）判为学生，其余一律判为教师；
     * 只有在 CAS 未返回编码时，才退回按身份名称判断。
     * 系统中的既有用户不会被改角色——已有用户一律以系统内的角色为准。</p>
     */
    private String resolveCasRole(CasService.CasUserInfo info) {
        String code = isBlank(info.getIdentityTypeCode()) ? "" : info.getIdentityTypeCode().trim().toUpperCase();
        String typeName = info.getIdentityTypeName() == null ? "" : info.getIdentityTypeName().trim();

        if ("S02".equals(code)) {
            return "STUDENT";
        }
        if (!code.isEmpty()) {
            // 非 S02 统一按教师处理（含教职工、外聘等）。
            // 若名称看起来像学生，说明编码与名称不一致，留一条告警便于核对。
            if (containsAny(typeName, "学生", "本科生", "研究生", "专科生", "博士生", "硕士生")) {
                log.warn("统一认证身份编码与名称不一致，按编码判定为教师: identityTypeCode={}, identityTypeName={}, accountName={}",
                        info.getIdentityTypeCode(), info.getIdentityTypeName(), info.getAccountName());
            }
            return "TEACHER";
        }

        // 兜底：CAS 未返回 identityTypeCode 时按名称判断
        if (containsAny(typeName, "学生", "本科生", "研究生", "专科生", "博士生", "硕士生")) {
            return "STUDENT";
        }
        log.warn("统一认证未返回身份编码且名称无法识别，按教师处理: identityTypeName={}, accountName={}",
                info.getIdentityTypeName(), info.getAccountName());
        return "TEACHER";
    }

    private boolean containsAny(String text, String... keywords) {
        if (isBlank(text)) {
            return false;
        }
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private Set<String> candidates(CasService.CasUserInfo info) {
        Set<String> candidates = new LinkedHashSet<>();
        // 哈工大统一认证：accountName 就是学号/工号，系统 sys_user.username 存的正是它。
        addCandidate(candidates, info.getAccountName());
        addCandidate(candidates, info.getCasUser());
        addCandidate(candidates, info.getLocalAccount());
        addCandidate(candidates, info.getStudentNo());
        addCandidate(candidates, info.getXh());
        addCandidate(candidates, info.getStaffNo());
        addCandidate(candidates, info.getGh());
        addCandidate(candidates, info.getAccount());
        addCandidate(candidates, info.getSsoAccount());
        return candidates;
    }

    private void addCandidate(Set<String> candidates, String value) {
        if (value != null && !value.isBlank()) {
            candidates.add(value.trim());
        }
    }

    /**
     * 把统一认证接口返回的用户信息拼成一行日志文本，便于核对属性映射、排查开户问题。
     * <p>身份证、手机号等敏感字段做脱敏处理，其余字段原样记录。</p>
     */
    private String describeCasUser(CasService.CasUserInfo info) {
        StringBuilder builder = new StringBuilder();
        appendField(builder, "casUser", info.getCasUser());
        appendField(builder, "accountName", info.getAccountName());
        appendField(builder, "userName", info.getUserName());
        appendField(builder, "name", info.getName());
        appendField(builder, "identityTypeCode", info.getIdentityTypeCode());
        appendField(builder, "identityTypeName", info.getIdentityTypeName());
        appendField(builder, "organizationName", info.getOrganizationName());
        appendField(builder, "organizationCode", info.getOrganizationCode());
        appendField(builder, "organizationId", info.getOrganizationId());
        appendField(builder, "casUserId", info.getCasUserId());
        appendField(builder, "account", info.getAccount());
        appendField(builder, "ssoAccount", info.getSsoAccount());
        appendField(builder, "localAccount", info.getLocalAccount());
        appendField(builder, "studentNo", info.getStudentNo());
        appendField(builder, "XH", info.getXh());
        appendField(builder, "staffNo", info.getStaffNo());
        appendField(builder, "GH", info.getGh());
        appendField(builder, "XM", info.getXm());
        appendField(builder, "email", info.getEmail());
        appendField(builder, "mobile", maskPhone(info.getMobile()));
        appendField(builder, "SJC", maskPhone(info.getSjc()));
        appendField(builder, "deptCode", info.getDeptCode());
        appendField(builder, "deptName", info.getDeptName());
        appendField(builder, "type", info.getType());
        appendField(builder, "typeCode", info.getTypeCode());
        appendField(builder, "typeName", info.getTypeName());
        appendField(builder, "tel", maskPhone(info.getTel()));
        appendField(builder, "idCard", maskIdCard(info.getIdCard()));
        if (!info.getAttributes().isEmpty()) {
            appendField(builder, "attributeKeys", info.getAttributes().keySet().toString());
        }
        return builder.length() == 0 ? "<no attributes>" : builder.toString();
    }

    private void appendField(StringBuilder builder, String name, String value) {
        if (isBlank(value)) {
            return;
        }
        if (builder.length() > 0) {
            builder.append(", ");
        }
        builder.append(name).append('=').append(value);
    }

    /** 手机号/电话脱敏：保留前 3 位与后 4 位。 */
    private String maskPhone(String value) {
        if (isBlank(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() <= 8) {
            return "****";
        }
        return trimmed.substring(0, 3) + "****" + trimmed.substring(trimmed.length() - 4);
    }

    /** 身份证脱敏：仅保留前 4 位与后 2 位。 */
    private String maskIdCard(String value) {
        if (isBlank(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() <= 8) {
            return "****";
        }
        return trimmed.substring(0, 4) + "**********" + trimmed.substring(trimmed.length() - 2);
    }

    /**
     * 记录统一账号首次登录自动开户的审计日志（operation_log）。
     * <p>审计失败不会影响登录流程。</p>
     */
    private void recordAutoProvisionLog(SysUser user, CasService.CasUserInfo info, HttpServletRequest request) {
        OperationLog entry = new OperationLog();
        entry.setUserId(user.getId());
        entry.setUserName(isBlank(user.getRealName()) ? user.getUsername() : user.getRealName());
        entry.setOperationType("自动开户");
        entry.setOperationDesc("统一账号首次登录自动创建账号，角色=" + user.getRoleCodes()
                + "；认证中心返回：" + describeCasUser(info));
        entry.setTargetType("USER");
        entry.setTargetId(user.getId());
        entry.setIpAddress(resolveClientIp(request));
        entry.setCreateTime(LocalDateTime.now());
        try {
            operationLogMapper.insert(entry);
        } catch (Exception e) {
            log.warn("记录统一账号自动开户日志失败: username={}, reason={}", user.getUsername(), e.getMessage());
        }
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        return realIp == null || realIp.isBlank() ? request.getRemoteAddr() : realIp;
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
