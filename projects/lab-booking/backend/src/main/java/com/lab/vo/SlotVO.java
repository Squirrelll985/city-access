package com.lab.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单个时段，例如 { start:"08:00", end:"10:00", status:"APPROVED" }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SlotVO {

    private String start;

    private String end;

    /** 占用时段才有状态；空闲时段不输出该字段 */
    private String status;
}
