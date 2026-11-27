package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 批量导入结果：与 docs/api.md 第 10 条一致
 * imported / failed / failedRows 为契约字段，errors 附带每行失败原因供页面展示
 */
@Data
@Schema(description = "批量导入结果")
public class ImportResultVO {

    @Schema(description = "成功导入条数", example = "12")
    private int imported;

    @Schema(description = "失败条数", example = "1")
    private int failed;

    @Schema(description = "失败行号（从 1 开始）")
    private List<Integer> failedRows;

    @Schema(description = "失败明细")
    private List<ImportErrorVO> errors;
}
