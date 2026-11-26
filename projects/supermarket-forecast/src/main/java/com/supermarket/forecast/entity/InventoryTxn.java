package com.supermarket.forecast.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 出入库流水表 inventory_txn，记录每一次库存变动。
 */
@Data
@TableName("inventory_txn")
public class InventoryTxn {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String txnNo;
    private Long storeId;
    private Long productId;
    private String txnType;
    private Integer qty;
    private Integer beforeQty;
    private Integer afterQty;
    private String bizNo;
    private String operator;
    private String remark;
    private LocalDateTime txnTime;
}
