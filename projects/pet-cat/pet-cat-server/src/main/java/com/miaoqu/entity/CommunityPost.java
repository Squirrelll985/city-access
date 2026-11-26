package com.miaoqu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 社区动态实体类，对应数据表 community_post
 */
@Data
@TableName("community_post")
public class CommunityPost implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 动态ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 发布人ID */
    private Long userId;

    /** 正文 */
    private String content;

    /** 图片 */
    private String images;

    /** 点赞数 */
    private Integer likeCount;

    /** 评论数 */
    private Integer commentCount;

    /** 浏览数 */
    private Integer viewCount;

    /** 状态 0待审核 1已发布 2已屏蔽 */
    private Integer status;

    /** 发布时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 昵称（非数据库字段） */
    @TableField(exist = false)
    private String nickname;

    /** 头像（非数据库字段） */
    @TableField(exist = false)
    private String avatar;

    /** 是否已点赞（非数据库字段） */
    @TableField(exist = false)
    private Boolean liked;

    /** 图片列表（非数据库字段） */
    @TableField(exist = false)
    private List<String> imageList;
}
