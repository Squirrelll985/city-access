package com.lab.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 创建预约请求
 */
@Data
public class ReservationDTO {

    @NotNull(message = "请选择预约设备")
    private Long deviceId;

    @NotNull(message = "请选择预约日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate reserveDate;

    /** 开始时间，前端传 HH:mm（同时兼容 HH:mm:ss） */
    @NotNull(message = "请选择开始时间")
    @JsonFormat(pattern = "HH:mm[:ss]")
    private LocalTime startTime;

    /** 结束时间，前端传 HH:mm（同时兼容 HH:mm:ss） */
    @NotNull(message = "请选择结束时间")
    @JsonFormat(pattern = "HH:mm[:ss]")
    private LocalTime endTime;

    @Size(max = 255, message = "用途说明不能超过 255 个字符")
    private String purpose;

    @Size(max = 255, message = "附件地址不能超过 255 个字符")
    private String attachment;
}
