package com.miaoqu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 猫咪品种实体类，对应数据表 cat_breed
 */
@Data
@TableName("cat_breed")
public class CatBreed implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 品种ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 品种名称 */
    private String name;

    /** 品种图片 */
    private String cover;

    /** 品种简介 */
    private String intro;

    /** 排序 */
    private Integer sort;
}
