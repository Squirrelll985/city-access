package com.lab.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 设备使用排行：{ name: "数字示波器", count: 12 }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeviceUsageVO {

    private String name;

    private Long count;
}
