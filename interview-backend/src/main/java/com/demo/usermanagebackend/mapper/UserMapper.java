package com.demo.usermanagebackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.usermanagebackend.dto.UserVO;
import com.demo.usermanagebackend.model.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据用户名查找用户（登录校验、/auth/me 用）
     */
    @Select("SELECT * FROM sys_user WHERE username = #{username}")
    User selectByUsername(@Param("username") String username);

    /**
     * 教师端学生分页：只查 role=2，不返回密码。
     */
    @Select("<script>" +
            "SELECT id, username, real_name AS realName, role, class_name AS className, status, created_at AS createdAt " +
            "FROM sys_user WHERE role = 2 " +
            "<if test='keyword != null and keyword != \"\"'> AND (username LIKE CONCAT('%', #{keyword}, '%') " +
            "OR real_name LIKE CONCAT('%', #{keyword}, '%')) </if>" +
            "<if test='className != null and className != \"\"'> AND class_name = #{className} </if>" +
            "<if test='status != null'> AND status = #{status} </if>" +
            "ORDER BY id DESC" +
            "</script>")
    IPage<UserVO> selectStudentPage(Page<UserVO> page,
                                    @Param("keyword") String keyword,
                                    @Param("className") String className,
                                    @Param("status") Integer status);

    /**
     * 当前在读学生用到的班级，供班级统计下拉动态展示。
     */
    @Select("SELECT DISTINCT class_name FROM sys_user " +
            "WHERE role = 2 AND status = 1 AND class_name IS NOT NULL AND class_name <> '' " +
            "ORDER BY class_name")
    List<String> selectActiveClasses();
}
