package com.smv.sales.dto;

import lombok.Data;

/**
 * 订单查询条件
 */
@Data
public class OrderQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String keyword;
    private Integer status;
    private String startDate;
    private String endDate;
}
