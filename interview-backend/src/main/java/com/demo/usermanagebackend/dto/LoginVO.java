package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录返回：与 docs/api.md 第 1 条一致，另外补上 className（前端首页要显示班级）
 * {"token":"xxx","userId":3,"username":"student01","realName":"张小明","role":2,"className":"25软件技术3班"}
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登录结果")
public class LoginVO {

    private String token;
    private Long userId;
    private String username;
    private String realName;
    private Integer role;
    private String className;
}
