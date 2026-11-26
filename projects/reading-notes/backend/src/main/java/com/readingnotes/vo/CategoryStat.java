package com.readingnotes.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分类统计（使用普通 JavaBean，便于 MyBatis 直接映射）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryStat {
    private String name;
    private long value;
}
