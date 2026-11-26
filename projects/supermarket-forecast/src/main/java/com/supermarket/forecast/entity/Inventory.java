package com.supermarket.forecast.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 门店库存表 inventory，按门店与商品组合存放当前库存与补货参数。
 */
@Data
@TableName("inventory")
public class Inventory {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long storeId;
    private Long productId;
    private Integer stockQty;
    private Integer safetyStock;
    private Integer reorderPoint;
    private Integer maxStock;
    private LocalDateTime updateTime;
}
