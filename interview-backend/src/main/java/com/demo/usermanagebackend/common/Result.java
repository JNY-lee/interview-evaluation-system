package com.demo.usermanagebackend.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一返回体：{"code":200,"message":"ok","data":...}
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "统一返回体")
public class Result<T> {

    @Schema(description = "业务状态码：200 成功，400 参数错误，401 未登录，403 无权限，404 不存在，409 冲突，500 异常")
    private Integer code;

    @Schema(description = "提示信息")
    private String message;

    @Schema(description = "业务数据")
    private T data;

    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "ok", data);
    }

    public static <T> Result<T> ok() {
        return new Result<>(200, "ok", null);
    }

    public static <T> Result<T> error(int code, String message) {
        return new Result<>(code, message, null);
    }
}
