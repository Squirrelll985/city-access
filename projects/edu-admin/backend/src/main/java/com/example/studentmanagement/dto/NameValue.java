package com.example.studentmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 图表通用数据项：名称 + 数量（不用 value，避免与 H2 保留字冲突）。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NameValue {
    private String name;
    private Long amount;
}
