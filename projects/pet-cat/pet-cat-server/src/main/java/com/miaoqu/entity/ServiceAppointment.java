package com.miaoqu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 服务预约实体类，对应数据表 service_appointment
 */
@Data
@TableName("service_appointment")
public class ServiceAppointment implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 预约ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 预约单号 */
    private String orderNo;

    /** 用户ID */
    private Long userId;

    /** 服务ID */
    private Long serviceId;

    /** 宠物昵称 */
    private String petName;

    /** 宠物类型 */
    private String petType;

    /** 预约日期 */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate appointDate;

    /** 预约时段 */
    private String appointTime;

    /** 联系电话 */
    private String phone;

    /** 备注 */
    private String remark;

    /** 服务费用 */
    private BigDecimal price;

    /** 状态 0待确认 1已确认 2已完成 3已取消 */
    private Integer status;

    /** 提交时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 服务名称（非数据库字段） */
    @TableField(exist = false)
    private String serviceName;

    /** 服务封面（非数据库字段） */
    @TableField(exist = false)
    private String serviceCover;
}
