package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 开始面试入参
 */
@Data
@Schema(description = "开始面试入参")
public class StartRequest {

    @Schema(description = "岗位方向 id", example = "1")
    private Long directionId;

    @Schema(description = "轮次，默认 1", example = "1")
    private Integer roundNo;
}
