package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 单行导入失败：行号从 1 开始，reason 为可直接展示给教师的原因
 */
@Data
@AllArgsConstructor
@Schema(description = "导入失败明细")
public class ImportErrorVO {

    @Schema(description = "行号（从 1 开始）", example = "3")
    private int row;

    @Schema(description = "失败原因", example = "题干不能为空")
    private String reason;
}
