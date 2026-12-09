package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 每场面试的题目计划：记录这场面试按什么顺序抽到了哪些题。
 * 自适应出题时，下一题由上一题得分决定，所以必须把计划落库。
 */
@Data
@TableName("interview_session_question")
@Schema(description = "面试题目计划")
public class InterviewSessionQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sessionId;

    private Long questionId;

    private Integer sequenceNo;

    private Integer targetDifficulty;

    private LocalDateTime createdAt;
}
