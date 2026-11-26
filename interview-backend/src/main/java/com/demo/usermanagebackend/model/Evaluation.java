package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 评测结果，对应 evaluation 表（一场会话一条）
 */
@Data
@TableName("evaluation")
public class Evaluation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sessionId;

    /** 总分 0~100 */
    private BigDecimal totalScore;

    private String summary;

    /** 改进建议，换行分隔 */
    private String suggestions;

    private LocalDateTime createdAt;
}
