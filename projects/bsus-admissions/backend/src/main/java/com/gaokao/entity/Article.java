package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公告资讯表（对应库表 news）
 */
@Data
@TableName("news")
public class Article {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "标题不能为空")
    private String title;

    private String content;

    /** NOTICE 公告 / POLICY 政策 / EMPLOYMENT 就业 / FRAUD 反诈 */
    private String category;

    /** 适用省份，空表示全国 */
    private String province;

    private String author;

    private Integer viewCount;

    private Integer status;

    private LocalDateTime publishTime;
}
