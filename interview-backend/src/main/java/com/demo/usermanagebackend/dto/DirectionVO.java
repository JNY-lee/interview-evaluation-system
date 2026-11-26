package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 岗位方向返回：与 docs/api.md 第 3 条一致
 * [{"id":1,"name":"Java 后端开发","description":"...","roundCount":2,"questionCount":10}]
 */
@Data
@Schema(description = "岗位方向")
public class DirectionVO {

    private Long id;
    private String name;
    private String description;
    private Integer roundCount;
    private Long questionCount;
}
