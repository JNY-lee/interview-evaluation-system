package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 五项指标明细，对应 evaluation_item 表
 */
@Data
@TableName("evaluation_item")
public class EvaluationItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long evaluationId;

    /** 维度：专业知识/逻辑思维/语言表达/岗位匹配/应变能力 */
    private String dimension;

    /** 该维度得分，满分 20 */
    private BigDecimal score;

    private String reason;
}
