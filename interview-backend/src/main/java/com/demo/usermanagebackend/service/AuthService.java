package com.demo.usermanagebackend.service;

import com.demo.usermanagebackend.dto.LoginRequest;
import com.demo.usermanagebackend.dto.LoginVO;
import com.demo.usermanagebackend.mapper.UserMapper;
import com.demo.usermanagebackend.model.User;
import com.demo.usermanagebackend.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 认证服务：校验用户名密码，通过后签发 JWT
 */
@Service
public class AuthService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 登录：密码错误统一抛 IllegalArgumentException，由 Controller 转成 401
     */
    public LoginVO login(LoginRequest request) {
        String username = request.getUsername();
        String password = request.getPassword();
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("用户名和密码不能为空");
        }
        User user = userMapper.selectByUsername(username.trim());
        if (user == null || !password.equals(user.getPassword())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new IllegalArgumentException("该账号已毕业或已停用，请联系教师");
        }
        String token = jwtUtil.generateToken(user);
        return new LoginVO(token, user.getId(), user.getUsername(), user.getRealName(),
                user.getRole(), user.getClassName());
    }

    /**
     * 根据 Token 里的用户名查当前用户信息
     */
    public User getByUsername(String username) {
        return userMapper.selectByUsername(username);
    }
}
