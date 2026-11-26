package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 报告里的单项维度得分，对应 docs/api.md 第 16 条 items 数组
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "五项指标单项得分")
public class ReportItemVO {

    @Schema(description = "维度名", example = "专业知识")
    private String dimension;

    @Schema(description = "该维度得分", example = "17.0")
    private BigDecimal score;

    @Schema(description = "该维度满分", example = "20")
    private Integer fullScore;

    @Schema(description = "评分理由")
    private String reason;
}
