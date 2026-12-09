package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 题库分页列表项：与 docs/api.md 第 5 条一致
 * records 每项：id,directionId,directionName,category,difficulty,content
 * 列表不返回参考答案，避免学生看到（参考答案走 /api/questions/{id}）
 */
@Data
@Schema(description = "题库列表项")
public class QuestionVO {

    private Long id;
    private Long directionId;
    private String directionName;
    private String category;
    private Integer difficulty;
    private String questionType;
    private String content;
}
