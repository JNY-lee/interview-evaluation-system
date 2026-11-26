package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 评测报告，对应 docs/api.md 第 16 条
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "面试评测报告")
public class ReportVO {

    private Long sessionId;

    @Schema(description = "总分 0~100")
    private BigDecimal totalScore;

    @Schema(description = "总体评价")
    private String summary;

    @Schema(description = "改进建议列表")
    private List<String> suggestions;

    @Schema(description = "五项指标明细，前端雷达图直接读这个数组")
    private List<ReportItemVO> items;

    @Schema(description = "关键问题")
    private List<KeyIssueVO> keyIssues;
}
