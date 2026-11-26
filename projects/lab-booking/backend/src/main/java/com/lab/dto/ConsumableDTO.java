package com.lab.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 耗材新增 / 修改请求
 */
@Data
public class ConsumableDTO {

    @NotBlank(message = "请输入耗材名称")
    @Size(max = 100, message = "耗材名称不能超过 100 个字符")
    private String name;

    @Size(max = 100, message = "规格型号不能超过 100 个字符")
    private String spec;

    @Size(max = 20, message = "计量单位不能超过 20 个字符")
    private String unit;

    @NotNull(message = "请输入库存数量")
    @Min(value = 0, message = "库存数量不能为负数")
    private Integer stock;

    @Min(value = 0, message = "预警值不能为负数")
    private Integer warnStock;

    @Size(max = 255, message = "图片地址不能超过 255 个字符")
    private String image;

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
