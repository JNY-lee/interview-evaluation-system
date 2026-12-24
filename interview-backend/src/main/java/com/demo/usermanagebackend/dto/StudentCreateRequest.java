package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 教师新增学生入参。
 */
@Data
@Schema(description = "新增学生入参")
public class StudentCreateRequest {

    @Schema(description = "登录名", example = "student06")
    private String username;

    @Schema(description = "初始密码", example = "123456")
    private String password;

    @Schema(description = "姓名", example = "周小北")
    private String realName;

    @Schema(description = "班级", example = "25软件技术4班")
    private String className;
}
