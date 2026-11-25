package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "结束面试返回")
public class FinishVO {

    private Long sessionId;

    @Schema(description = "2 已结束 / 3 已评分")
    private Integer status;

    @Schema(description = "总分，评分完成后才有值")
    private BigDecimal totalScore;

    @Schema(description = "报告 id，评分完成后才有值")
    private Long reportId;
}
