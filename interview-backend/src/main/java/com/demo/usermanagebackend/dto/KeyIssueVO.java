package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 关键问题：得分偏低的题目，报告里单独列出
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "关键问题")
public class KeyIssueVO {

    private Long questionId;

    @Schema(description = "问题描述，例如「HashMap 扩容机制未提及」")
    private String issue;

    @Schema(description = "该题得分（满分 20）")
    private BigDecimal score;
}
