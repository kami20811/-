package com.kami.exam.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kami.exam.common.BizException;
import com.kami.exam.common.Result;
import com.kami.exam.domain.SysUser;
import com.kami.exam.mapper.SysUserMapper;
import com.kami.exam.security.JwtUtil;
import com.kami.exam.security.TokenService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import io.jsonwebtoken.Claims;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class AuthController {

    private final SysUserMapper users;
    private final PasswordEncoder encoder;
    private final JwtUtil jwt;
    private final TokenService tokens;

    public AuthController(SysUserMapper users, PasswordEncoder encoder, JwtUtil jwt, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.tokens = tokens;
    }

    public record LoginReq(@NotBlank String username, @NotBlank String password) {
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        return Result.ok(Map.of("status", "UP"));
    }

    @PostMapping("/auth/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginReq req) {
        SysUser user = users.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.username()));
        if (user == null || !encoder.matches(req.password(), user.getPassword())) {
            throw new BizException(401, "用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "账号已停用");
        }
        String token = jwt.issue(user.getId(), user.getUsername());
        Claims claims = jwt.parse(token);
        tokens.register(claims.getId(), user.getId(), jwt.ttlMinutes());

        SysUser patch = new SysUser();
        patch.setId(user.getId());
        patch.setLastLoginAt(LocalDateTime.now());
        users.updateById(patch);

        List<String> roles = users.selectRoleCodes(user.getId());
        return Result.ok(Map.of("token", token, "userId", String.valueOf(user.getId()),
                "realName", user.getRealName() == null ? "" : user.getRealName(), "roles", roles));
    }

    @PostMapping("/auth/logout")
    public Result<Void> logout(@RequestHeader("Authorization") String header) {
        Claims claims = jwt.parse(header.substring(7));
        tokens.revoke(claims.getId(), jwt.ttlMinutes());
        return Result.ok();
    }

    @PostMapping("/auth/token/refresh")
    public Result<Map<String, Object>> refresh(Authentication auth) {
        if (auth == null) {
            throw new BizException(401, "未登录或令牌失效");
        }
        long userId = (long) auth.getDetails();
        String token = jwt.issue(userId, auth.getName());
        Claims claims = jwt.parse(token);
        tokens.register(claims.getId(), userId, jwt.ttlMinutes());
        return Result.ok(Map.of("token", token));
    }
}
