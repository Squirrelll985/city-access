package com.miaoqu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 领养申请实体类，对应数据表 cat_adoption
 */
@Data
@TableName("cat_adoption")
public class CatAdoption implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 申请ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 猫咪ID */
    private Long catId;

    /** 申请人ID */
    private Long userId;

    /** 真实姓名 */
    private String realName;

    /** 联系电话 */
    private String phone;

    /** 年龄 */
    private Integer age;

    /** 职业 */
    private String occupation;

    /** 所在城市 */
    private String city;

    /** 详细住址 */
    private String address;

    /** 是否有养宠经验 */
    private Integer hasPetExp;

    /** 家中是否有小孩 */
    private Integer hasChild;

    /** 居住情况 */
    private String houseType;

    /** 领养理由 */
    private String reason;

    /** 状态 0待审核 1已通过 2已驳回 3已取消 */
    private Integer status;

    /** 审核意见 */
    private String auditRemark;

    /** 审核时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime auditTime;

    /** 申请时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 猫咪名字（非数据库字段） */
    @TableField(exist = false)
    private String catName;

    /** 猫咪封面（非数据库字段） */
    @TableField(exist = false)
    private String catCover;

    /** 申请人昵称（非数据库字段） */
    @TableField(exist = false)
    private String nickname;
}
