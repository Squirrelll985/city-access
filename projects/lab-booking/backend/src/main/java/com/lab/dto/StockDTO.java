package com.lab.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员出入库请求
 */
@Data
public class StockDTO {

    /** IN 入库 / OUT 出库 */
    @NotBlank(message = "请选择出入库类型")
    @Pattern(regexp = "IN|OUT", message = "出入库类型只能是 IN 或 OUT")
    private String type;

    @NotNull(message = "请输入数量")
    @Min(value = 1, message = "数量必须大于 0")
    private Integer quantity;

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
