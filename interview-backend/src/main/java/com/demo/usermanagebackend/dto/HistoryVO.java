package com.demo.usermanagebackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 历史记录列表的一行，对应 docs/api.md 第 17 条
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "面试历史记录")
public class HistoryVO {

    private Long sessionId;

    @Schema(description = "岗位方向名称")
    private String directionName;

    private Integer roundNo;

    @Schema(description = "总分，未评分时为 null")
    private BigDecimal totalScore;

    @Schema(description = "开始时间，格式 yyyy-MM-dd HH:mm:ss")
    private String startTime;

    @Schema(description = "1 进行中 / 2 已结束（未评分）/ 3 已评分")
    private Integer status;
}
