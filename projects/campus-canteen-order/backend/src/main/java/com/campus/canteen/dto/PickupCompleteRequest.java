package com.campus.canteen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PickupCompleteRequest {
    @NotBlank(message = "取餐码不能为空")
    private String code;
}
