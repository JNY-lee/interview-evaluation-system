package com.demo.usermanagebackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.usermanagebackend.mapper.UserMapper;
import com.demo.usermanagebackend.model.User;
import com.demo.usermanagebackend.service.AuthService;
import com.demo.usermanagebackend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户管理接口
 * 路径前缀 /api/users，与前端 API接口文档.md 完全一致
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "用户管理", description = "用户管理相关的API")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AuthService authService;

    /**
     * 1. 用户注册（无需认证）
     * 成功：201 + "User registered successfully"
     * 用户名重复：409 + "User already exists"
     */
    @Operation(summary = "用户注册", description = "创建新用户")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "注册新用户",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(
                            name = "注册示例",
                            summary = "用户注册请求示例",
                            value = "{\"username\":\"aaa1\",\"password\":\"aaa1\",\"role\":2,\"email\":\"aaa1@qq.com\"}"
                    )
            )
    )
    @ApiResponse(responseCode = "201", description = "注册成功")
    @ApiResponse(responseCode = "409", description = "用户名已存在")
    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody User user) {
        if (user.getUsername() == null || user.getUsername().isBlank()
                || user.getPassword() == null || user.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body("Username and password are required");
        }
        if (userMapper.selectByUsername(user.getUsername()) != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("User already exists");
        }
        // 邮箱是选填的，前端可能传空字符串，转成 null 避免唯一索引冲突
        if (user.getEmail() != null && user.getEmail().isBlank()) {
            user.setEmail(null);
        }
        if (user.getRole() == null) {
            user.setRole(2);
        }
        try {
            boolean saved = userService.save(user);
            if (!saved) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Registration failed");
            }
        } catch (DuplicateKeyException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("User already exists");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body("User registered successfully");
    }

    /**
     * 2. 用户登录（无需认证）
     * 成功：200 + 纯文本 JWT
     * 失败：401 + "Invalid username/password"
     */
    @Operation(summary = "用户登录", description = "校验用户名密码，成功返回 JWT 纯文本")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "登录凭证，包含用户名和密码",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(
                            name = "登录示例",
                            summary = "用户登录请求示例",
                            value = "{\"username\":\"admin\",\"password\":\"admin\"}"
                    )
            )
    )
    @ApiResponse(responseCode = "200", description = "登录成功，返回 JWT Token")
    @ApiResponse(responseCode = "401", description = "用户名或密码错误")
    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody User loginDetails) {
        try {
            String token = authService.authenticate(loginDetails.getUsername(), loginDetails.getPassword());
            return ResponseEntity.ok(token);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid username/password");
        }
    }

    /**
     * 3. 根据用户名获取用户信息（需要认证）
     */
    @Operation(summary = "获取用户信息", description = "根据用户名查询用户详细信息")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "404", description = "用户不存在")
    @GetMapping("/{username}")
    public ResponseEntity<?> getUserInfo(
            @Parameter(name = "username", description = "用户名", required = true) @PathVariable String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        return ResponseEntity.ok(user);
    }

    /**
     * 4. 通过用户 id 更新用户信息（需要认证）
     * 前端 PUT /api/users/，body 里必须带 id
     */
    @Operation(summary = "更新用户信息", description = "根据请求体中的 id 更新用户，返回更新后的用户对象")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "要更新的用户信息，id 必填",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(
                            name = "更新示例",
                            summary = "更新用户请求示例",
                            value = "{\"id\":1,\"username\":\"updatedUser\",\"email\":\"updated@example.com\",\"password\":\"newPassword123\",\"role\":1}"
                    )
            )
    )
    @ApiResponse(responseCode = "200", description = "更新成功，返回最新的 User 对象")
    @ApiResponse(responseCode = "404", description = "用户不存在")
    @PutMapping({"", "/"})
    public ResponseEntity<?> updateUser(@RequestBody User user) {
        if (user.getId() == null) {
            return ResponseEntity.badRequest().body("User id is required");
        }
        User existing = userService.getById(user.getId());
        if (existing == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        // 空邮箱不参与更新，避免把已有邮箱覆盖成空
        if (user.getEmail() != null && user.getEmail().isBlank()) {
            user.setEmail(null);
        }
        try {
            userService.updateById(user);
        } catch (DuplicateKeyException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Username or email already exists");
        }
        return ResponseEntity.ok(userService.getById(user.getId()));
    }

    /**
     * 5. 获取所有用户列表（需要认证）
     * 前端 Admin 页面直接用这个，返回数组
     */
    @Operation(summary = "获取用户列表", description = "查询全部用户，返回 User 数组")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userService.list());
    }

    /**
     * 5-1. 分页获取用户列表（需要认证，作业任务第 4 条）
     * 示例：GET /api/users/page?pageNum=1&pageSize=10
     */
    @Operation(summary = "分页获取用户列表", description = "按页码和每页条数分页查询用户")
    @ApiResponse(responseCode = "200", description = "查询成功，返回分页对象")
    @GetMapping("/page")
    public ResponseEntity<Page<User>> getUsersByPage(
            @Parameter(name = "pageNum", description = "页码，从 1 开始", example = "1")
            @RequestParam(defaultValue = "1") long pageNum,
            @Parameter(name = "pageSize", description = "每页条数", example = "10")
            @RequestParam(defaultValue = "10") long pageSize) {
        Page<User> page = userService.page(new Page<>(pageNum, pageSize));
        return ResponseEntity.ok(page);
    }

    /**
     * 6. 通过 id 删除用户（需要认证）
     */
    @Operation(summary = "删除用户", description = "根据用户 id 删除指定用户")
    @ApiResponse(responseCode = "200", description = "删除成功")
    @ApiResponse(responseCode = "404", description = "用户不存在")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(
            @Parameter(name = "id", description = "用户ID", required = true) @PathVariable Long id) {
        if (!userService.removeById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        return ResponseEntity.ok("User deleted successfully");
    }
}
