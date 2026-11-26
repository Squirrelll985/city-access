package com.supermarket.forecast.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 门店表 store。
 */
@Data
@TableName("store")
public class Store {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String storeCode;
    private String storeName;
    private String city;
    private String address;
    private String manager;
    private String phone;
    private BigDecimal area;
    private LocalDate openDate;
    private Integer status;
}
