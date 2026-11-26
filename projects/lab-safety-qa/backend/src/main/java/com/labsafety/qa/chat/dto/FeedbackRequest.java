package com.labsafety.qa.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class FeedbackRequest {

    @NotNull(message = "缺少消息编号")
    private Long messageId;

    @NotBlank(message = "请选择评价")
    @Pattern(regexp = "UP|DOWN", message = "评价类型不合法")
    private String rating;

    @Size(max = 100, message = "反馈原因过长")
    private String reason;

    @Size(max = 500, message = "补充说明不能超过500字")
    private String comment;
}
