package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 失物信息表 tb_lost_item
 */
@Data
@TableName("tb_lost_item")
public class LostItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 失物id */
    @TableId(value = "item_id", type = IdType.AUTO)
    private Long itemId;

    /** 发布用户id */
    private Long userId;

    /** 物品标题 */
    private String title;

    /** 物品类别 */
    private String category;

    /** 丢失地点 */
    private String lostLocation;

    /** 丢失时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate lostDate;

    /** 物品描述 */
    private String description;

    /** 物品图片 */
    private String image;

    /** 状态：待认领 / 已认领 */
    private String status;

    /** 发布时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
