package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 教师端学生列表项：不返回密码。
 */
@Data
@Schema(description = "学生信息")
public class UserVO {

    private Long id;
    private String username;
    private String realName;
    private Integer role;
    private String className;
    private Integer status;
    private LocalDateTime createdAt;
}
