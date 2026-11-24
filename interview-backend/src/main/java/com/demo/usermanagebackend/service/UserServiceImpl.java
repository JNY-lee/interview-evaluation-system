package com.demo.usermanagebackend.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.demo.usermanagebackend.mapper.UserMapper;
import com.demo.usermanagebackend.model.User;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
}
