package com.demo.usermanagebackend.controller;

import com.demo.usermanagebackend.common.Result;
import com.demo.usermanagebackend.dto.LoginRequest;
import com.demo.usermanagebackend.dto.LoginVO;
import com.demo.usermanagebackend.model.User;
import com.demo.usermanagebackend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 认证接口，对应 docs/api.md 第 1、2 条
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "认证", description = "登录与当前用户信息")
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * POST /api/auth/login
     * 成功 200 {"code":200,"message":"ok","data":{"token":...,"userId":...,"username":...,"realName":...,"role":...}}
     * 失败 401 {"code":401,"message":"用户名或密码错误","data":null}
     */
    @Operation(summary = "登录", description = "校验用户名密码，成功返回 JWT 与用户基本信息")
    @PostMapping("/login")
    public ResponseEntity<Result<LoginVO>> login(@RequestBody LoginRequest request) {
        try {
            return ResponseEntity.ok(Result.ok(authService.login(request)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Result.error(401, e.getMessage()));
        }
    }

    /**
     * GET /api/auth/me
     * Header: Authorization: Bearer <token>
     */
    @Operation(summary = "当前登录用户信息", description = "根据请求头里的 Token 返回当前用户")
    @GetMapping("/me")
    public ResponseEntity<Result<Map<String, Object>>> me(
            @RequestAttribute(value = "currentUsername", required = false) String username) {
        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        User user = authService.getByUsername(username);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "用户不存在"));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", user.getId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("role", user.getRole());
        data.put("className", user.getClassName());
        return ResponseEntity.ok(Result.ok(data));
    }
}
