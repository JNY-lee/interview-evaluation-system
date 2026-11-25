package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 提交作答入参
 */
@Data
@Schema(description = "提交作答入参")
public class AnswerRequest {

    @Schema(description = "题目 id", example = "2")
    private Long questionId;

    @Schema(description = "作答文本")
    private String answerText;

    @Schema(description = "题号，从 1 开始", example = "2")
    private Integer sequenceNo;

    @Schema(description = "作答用时（秒），当前只记录，不入库")
    private Integer answerSeconds;
}
