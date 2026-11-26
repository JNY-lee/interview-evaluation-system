package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 岗位方向，对应 job_direction 表
 */
@Data
@TableName("job_direction")
@Schema(description = "岗位方向")
public class JobDirection {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "方向名称", example = "Java 后端开发")
    private String name;

    @Schema(description = "方向说明")
    private String description;

    @Schema(description = "默认轮次数", example = "2")
    private Integer roundCount;

    private LocalDateTime createdAt;
}
