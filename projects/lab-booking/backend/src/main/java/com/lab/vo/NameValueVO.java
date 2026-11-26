package com.lab.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 通用名称-数值对：用于状态分布、分类分布
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NameValueVO {

    private String name;

    private Long value;
}
