package com.miaoqu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 轮播图实体类，对应数据表 banner
 */
@Data
@TableName("banner")
public class Banner implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 轮播ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 主标题 */
    private String title;

    /** 副标题 */
    private String subtitle;

    /** 图片 */
    private String image;

    /** 跳转链接 */
    private String link;

    /** 排序 */
    private Integer sort;

    /** 状态 1显示 0隐藏 */
    private Integer status;
}
