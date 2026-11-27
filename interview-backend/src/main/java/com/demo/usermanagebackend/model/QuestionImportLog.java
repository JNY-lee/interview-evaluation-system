package com.demo.usermanagebackend.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 批量导入记录，对应 question_import_log 表
 */
@Data
@TableName("question_import_log")
@Schema(description = "批量导入记录")
public class QuestionImportLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "操作人用户 id")
    private Long operatorId;

    @Schema(description = "导入文件名")
    private String fileName;

    @Schema(description = "成功导入条数")
    private Integer importCount;

    private LocalDateTime createdAt;
}
