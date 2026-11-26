package com.miaoqu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import lombok.Data;

/**
 * 服务项目实体类，对应数据表 service_item
 */
@Data
@TableName("service_item")
public class ServiceItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 服务ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 服务名称 */
    private String name;

    /** 类型 1洗护美容 2寄养托养 3上门喂养 4健康体检 */
    private Integer type;

    /** 封面图 */
    private String cover;

    /** 价格 */
    private BigDecimal price;

    /** 服务时长 */
    private String duration;

    /** 简介 */
    private String intro;

    /** 服务详情 */
    private String detail;

    /** 状态 1上架 0下架 */
    private Integer status;
}
