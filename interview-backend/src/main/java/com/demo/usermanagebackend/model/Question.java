package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 面试题，对应 question 表
 */
@Data
@TableName("question")
@Schema(description = "面试题")
public class Question {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "所属岗位方向 id", example = "1")
    private Long directionId;

    @Schema(description = "题目分类：基础/进阶/场景/综合", example = "基础")
    private String category;

    @Schema(description = "难度：1 易 2 中 3 难", example = "2")
    private Integer difficulty;

    @Schema(description = "题型：SINGLE_CHOICE/MULTIPLE_CHOICE/TRUE_FALSE/SHORT_ANSWER", example = "SINGLE_CHOICE")
    private String questionType;

    @Schema(description = "选择题选项，JSON 数组字符串", example = "[\"A. 数组\",\"B. 链表\"]")
    private String options;

    @Schema(description = "客观题正确答案，如 A / A,C / T", example = "A")
    private String correctAnswer;

    @Schema(description = "题干")
    private String content;

    @Schema(description = "参考答案")
    private String referenceAnswer;

    @Schema(description = "评分要点（关键词，逗号分隔）", example = "数组,链表,时间复杂度")
    private String scorePoints;

    private LocalDateTime createdAt;
}
