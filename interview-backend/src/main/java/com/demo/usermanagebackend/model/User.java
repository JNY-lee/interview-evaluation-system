package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体，对应数据库 sys_user 表
 */
@Data
@TableName("sys_user")
@Schema(description = "用户信息")
public class User {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键", example = "1")
    private Long id;

    @Schema(description = "登录名", example = "student01")
    private String username;

    /**
     * 允许前端传密码进来（登录），但返回 JSON 时不输出密码
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "密码", example = "123456")
    private String password;

    @Schema(description = "姓名", example = "林小舟")
    private String realName;

    @Schema(description = "角色：1 教师/管理员，2 学生", example = "2")
    private Integer role;

    @Schema(description = "状态：1 在读/正常，0 已毕业/停用", example = "1")
    private Integer status;

    @Schema(description = "班级", example = "26演示软件1班")
    private String className;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
