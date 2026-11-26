package com.lab.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备列表/详情返回对象，额外携带 categoryName
 */
@Data
public class DeviceVO {

    private Long id;

    private String code;

    private String name;

    private Long categoryId;

    /** 分类名称（联表查询得到） */
    private String categoryName;

    private String location;

    private String image;

    private String description;

    private String status;

    private Integer needApprove;

    private Integer maxHours;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime createTime;
}
