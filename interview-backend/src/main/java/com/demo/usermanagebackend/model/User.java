package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 用户实体，对应数据库 users 表
 */
@Data
@ToString
@TableName("users")
@Schema(description = "用户信息")
public class User {

    @TableId(type = IdType.AUTO)
    @Schema(description = "用户唯一标识", example = "1")
    private Long id;

    @Schema(description = "用户名", example = "admin")
    private String username;

    /**
     * 允许前端传密码进来（注册/修改），但返回 JSON 时不输出密码
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "密码", example = "admin")
    private String password;

    @Schema(description = "邮箱", example = "admin@example.com")
    private String email;

    @Schema(description = "角色：1=管理员，2=普通用户", example = "1")
    private Integer role;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
