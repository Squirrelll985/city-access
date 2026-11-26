package com.lab.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 耗材出入库 / 领用记录返回对象，携带耗材与申请人信息
 */
@Data
public class RecordVO {

    private Long id;

    private Long consumableId;

    /** 耗材名称 */
    private String consumableName;

    /** 规格 */
    private String spec;

    /** 计量单位 */
    private String unit;

    private Long userId;

    /** 申请人姓名 */
    private String userName;

    private Integer quantity;

    /** IN 入库 / OUT 出库 */
    private String type;

    /** PENDING / APPROVED / REJECTED */
    private String status;

    private String remark;

    private String auditRemark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime approveTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime createTime;
}
