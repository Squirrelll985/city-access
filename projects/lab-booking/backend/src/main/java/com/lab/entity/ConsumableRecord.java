package com.lab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 耗材出入库 / 领用记录表 consumable_record
 */
@Data
@TableName("consumable_record")
public class ConsumableRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 耗材 ID */
    private Long consumableId;

    /** 申请人 / 操作人 ID */
    private Long userId;

    /** 数量 */
    private Integer quantity;

    /** 类型：IN 入库 / OUT 出库 */
    private String type;

    /** 状态：PENDING / APPROVED / REJECTED */
    private String status;

    /** 备注（申请理由） */
    private String remark;

    /** 审批意见 */
    private String auditRemark;

    /** 审批人 ID */
    private Long approveBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime approveTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime createTime;
}
