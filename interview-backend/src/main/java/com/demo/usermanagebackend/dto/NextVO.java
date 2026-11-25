package com.demo.usermanagebackend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "下一题返回")
public class NextVO {

    private QuestionBrief question;

    /**
     * 对外字段名固定为 isLast（前端读 res.data.isLast）。
     * 这里字段本身叫 last，避免 Lombok 生成 isLast() 后被序列化成 "last" 又多出一个重复字段。
     */
    @JsonProperty("isLast")
    @Schema(description = "是否已经是最后一题")
    private boolean last;
}
