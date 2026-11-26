package com.demo.usermanagebackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.demo.usermanagebackend.model.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据用户名查找用户（登录校验、/auth/me 用）
     */
    @Select("SELECT * FROM sys_user WHERE username = #{username}")
    User selectByUsername(@Param("username") String username);
}
