package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "开始面试返回")
public class StartVO {

    private Long sessionId;
    private Integer totalQuestions;
    private QuestionBrief firstQuestion;
}
