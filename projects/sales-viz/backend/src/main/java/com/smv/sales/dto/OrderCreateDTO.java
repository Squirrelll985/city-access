package com.smv.sales.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 下单参数
 */
@Data
public class OrderCreateDTO {

    private List<OrderProductDTO> items;

    @NotBlank(message = "请填写收货人")
    private String receiverName;

    @NotBlank(message = "请填写联系电话")
    private String receiverPhone;

    @NotBlank(message = "请填写收货地址")
    private String receiverAddress;

    private String remark;

    /** 1 微信 2 支付宝 3 银行卡 */
    private Integer payType;

    @Data
    public static class OrderProductDTO {
        private Long productId;
        private Integer quantity;
    }
}
