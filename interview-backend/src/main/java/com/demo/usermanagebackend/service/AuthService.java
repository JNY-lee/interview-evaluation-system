package com.demo.usermanagebackend.service;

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

    public String authenticate(String username, String password) {
        User user = userMapper.selectByUsername(username);
        if (user != null && password != null && password.equals(user.getPassword())) {
            return jwtUtil.generateToken(user);
        }
        throw new IllegalArgumentException("Invalid username or password");
    }
}
