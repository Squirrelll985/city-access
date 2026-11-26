package com.campus.lostfound.dto;

import lombok.Data;

/**
 * 认领申请参数
 */
@Data
public class ClaimDTO {

    /** 失物信息id（认领失物时传） */
    private Long lostItemId;

    /** 招领信息id（认领招领时传） */
    private Long foundItemId;

    /** 认领说明 */
    private String claimDesc;
}
