package com.college.share.domain;

import com.college.share.common.BizException;

import java.util.Arrays;

public enum ActivityType {
    PRESALE("预售/预约"),
    COUPON("优惠券"),
    FLASH_SALE("限时抢购"),
    OTHER("其他");

    private final String label;

    ActivityType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String code() {
        return name();
    }

    public static ActivityType fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException("活动类型不能为空");
        }
        try {
            return ActivityType.valueOf(code.trim());
        } catch (IllegalArgumentException e) {
            throw new BizException("活动类型须为 PRESALE/COUPON/FLASH_SALE/OTHER");
        }
    }

    public static String[] codes() {
        return Arrays.stream(values()).map(Enum::name).toArray(String[]::new);
    }
}
