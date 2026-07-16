package com.graduation.controller;

import com.graduation.config.JwtUtil;
import com.graduation.dto.LoginDTO;
import com.graduation.entity.SysUser;
import com.graduation.result.R;
import com.graduation.service.SysUserService;
import com.graduation.vo.LoginVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final SysUserService sysUserService;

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
            String roles = user.getRoleCodes().split(",")[0];
            String token = jwtUtil.generateToken(user.getUsername(), user.getRoleCodes());
            response.setHeader("Authorization", token);
            response.setHeader("Access-Token-Expire", String.valueOf(jwtUtil.parseToken(token).getExpiration().getTime()));

            LoginVO vo = new LoginVO();
            vo.setToken(token);
            vo.setUserId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setRealName(user.getRealName());
            vo.setRoles(user.getRoleCodes());
            vo.setUserType(roles);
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
}
