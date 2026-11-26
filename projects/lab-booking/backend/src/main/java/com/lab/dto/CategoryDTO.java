package com.lab.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 设备分类新增 / 修改请求
 */
@Data
public class CategoryDTO {

    @NotBlank(message = "请输入分类名称")
    @Size(max = 50, message = "分类名称不能超过 50 个字符")
    private String name;

    /** 排序号，不传默认 0 */
    private Integer sort;
}
