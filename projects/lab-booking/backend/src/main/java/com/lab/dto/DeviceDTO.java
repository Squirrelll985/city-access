package com.lab.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 设备新增 / 修改请求
 */
@Data
public class DeviceDTO {

    @NotBlank(message = "请输入设备编号")
    @Size(max = 50, message = "设备编号不能超过 50 个字符")
    private String code;

    @NotBlank(message = "请输入设备名称")
    @Size(max = 100, message = "设备名称不能超过 100 个字符")
    private String name;

    @NotNull(message = "请选择设备分类")
    private Long categoryId;

    @Size(max = 100, message = "存放地点不能超过 100 个字符")
    private String location;

    @Size(max = 255, message = "图片地址不能超过 255 个字符")
    private String image;

    @Size(max = 500, message = "设备说明不能超过 500 个字符")
    private String description;

    /** AVAILABLE / MAINTENANCE / DISABLED，不传默认 AVAILABLE */
    private String status;

    /** 是否需要审批：1 是 0 否，不传默认 1 */
    private Integer needApprove;

    /** 单次最长预约小时数，不传默认 4 */
    @Min(value = 1, message = "最长预约时长至少 1 小时")
    @Max(value = 24, message = "最长预约时长不能超过 24 小时")
    private Integer maxHours;
}
