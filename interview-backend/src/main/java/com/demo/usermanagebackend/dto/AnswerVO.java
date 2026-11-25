package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "提交作答返回")
public class AnswerVO {

    private boolean saved;

    @Schema(description = "命中追问关键词时才有值，否则为 null")
    private FollowUpVO followUp;

    @Schema(description = "下一题的 id，已是最后一题则为 null")
    private Long nextQuestionId;
}
