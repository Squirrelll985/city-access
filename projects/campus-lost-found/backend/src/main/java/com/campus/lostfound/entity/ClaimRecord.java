package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 认领记录表 tb_claim_record
 */
@Data
@TableName("tb_claim_record")
public class ClaimRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 记录id */
    @TableId(value = "record_id", type = IdType.AUTO)
    private Long recordId;

    /** 失物id（认领失物信息时不为空） */
    private Long lostItemId;

    /** 招领id（认领招领信息时不为空） */
    private Long foundItemId;

    /** 申请人id */
    private Long applicantId;

    /** 认领说明 */
    private String claimDesc;

    /** 状态：待审核 / 已认领 / 已驳回 */
    private String status;

    /** 申请时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime applyTime;

    /** 审核时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime auditTime;
}
