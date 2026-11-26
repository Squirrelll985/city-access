package com.labsafety.qa.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AskRequest {

    @NotBlank(message = "请输入问题")
    @Size(max = 500, message = "单次问题不能超过500字")
    private String question;
}
