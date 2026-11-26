package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 追问规则，对应 question_followup 表
 */
@Data
@TableName("question_followup")
public class QuestionFollowup {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long questionId;

    /** 触发关键词，答案里包含它就要追问 */
    private String triggerKeyword;

    private String followupContent;
}
