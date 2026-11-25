package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 面试会话，对应 interview_session 表
 */
@Data
@TableName("interview_session")
public class InterviewSession {

    /** 会话状态：1 进行中，2 已结束，3 已评分 */
    public static final int STATUS_ONGOING = 1;
    public static final int STATUS_FINISHED = 2;
    public static final int STATUS_EVALUATED = 3;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long directionId;

    private Integer roundNo;

    private Integer status;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private BigDecimal totalScore;
}
