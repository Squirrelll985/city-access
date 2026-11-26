package com.example.cloudmall.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class ShipDTO {

    @NotBlank(message = "请输入物流单号")
    private String trackingNo;
}
