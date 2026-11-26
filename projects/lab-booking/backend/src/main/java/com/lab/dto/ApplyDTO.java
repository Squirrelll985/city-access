package com.lab.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学生耗材领用申请
 */
@Data
public class ApplyDTO {

    @NotNull(message = "请选择耗材")
    private Long consumableId;

    @NotNull(message = "请输入领用数量")
    @Min(value = 1, message = "领用数量必须大于 0")
    private Integer quantity;

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
