package com.labsafety.qa.category.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategorySaveRequest {

    @NotBlank(message = "请输入分类名称")
    @Size(max = 20, message = "分类名称不能超过20个字")
    private String name;

    private Long parentId = 0L;

    @Size(max = 40, message = "图标标识不能超过40个字符")
    private String icon;

    @Size(max = 255, message = "封面地址过长")
    private String coverUrl;

    @Min(value = 0, message = "排序值不能小于0")
    @Max(value = 9999, message = "排序值不能大于9999")
    private Integer sortNo = 0;

    private Integer enabled = 1;
}
