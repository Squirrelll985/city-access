package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 轮播图片配置 */
@Data
@TableName("banner_config")
public class BannerConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String imageUrl;

    private String title;

    private String subtitle;

    private String linkUrl;

    private Integer sort;

    private Integer enabled;

    private LocalDateTime createdAt;
}
