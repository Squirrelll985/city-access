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
 * 待领养猫咪实体类，对应数据表 cat_info
 */
@Data
@TableName("cat_info")
public class CatInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 猫咪ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 猫咪名字 */
    private String name;

    /** 品种ID */
    private Long breedId;

    /** 月龄 */
    private Integer ageMonth;

    /** 性别 1公 2母 */
    private Integer gender;

    /** 毛色 */
    private String color;

    /** 封面图 */
    private String cover;

    /** 轮播图 */
    private String images;

    /** 健康状况 */
    private String healthStatus;

    /** 是否绝育 */
    private Integer sterilized;

    /** 是否已接种疫苗 */
    private Integer vaccinated;

    /** 性格描述 */
    private String catCharacter;

    /** 救助故事 */
    private String story;

    /** 所在城市 */
    private String city;

    /** 状态 0待领养 1审核中 2已领养 3已下架 */
    private Integer status;

    /** 浏览量 */
    private Integer viewCount;

    /** 登记时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 品种名称（非数据库字段） */
    @TableField(exist = false)
    private String breedName;

    /** 是否已收藏（非数据库字段） */
    @TableField(exist = false)
    private Boolean collected;
}
