package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 面试题目简要信息（不含参考答案，避免泄题）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "面试题目")
public class QuestionBrief {

    private Long id;
    private Integer sequenceNo;
    private String content;
    private Integer difficulty;
    private String questionType;
    private List<String> options;
}
