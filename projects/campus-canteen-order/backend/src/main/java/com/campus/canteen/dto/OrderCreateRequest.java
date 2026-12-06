package com.campus.canteen.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class OrderCreateRequest {
    @NotEmpty(message = "购物车为空")
    @Valid
    private List<Line> items;
    private String remark;

    @Data
    public static class Line {
        @NotNull(message = "dishId 不能为空")
        private Long dishId;
        @Min(value = 1, message = "数量至少为 1")
        private int quantity;
    }
}
