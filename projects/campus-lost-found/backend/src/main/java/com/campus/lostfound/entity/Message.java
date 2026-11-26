package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 留言评论表 tb_message
 */
@Data
@TableName("tb_message")
public class Message implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 留言id */
    @TableId(value = "message_id", type = IdType.AUTO)
    private Long messageId;

    /** 留言用户id */
    private Long userId;

    /** 留言类型：lost 失物，found 招领 */
    private String itemType;

    /** 关联信息id */
    private Long itemId;

    /** 留言内容 */
    private String content;

    /** 父留言id，0 表示直接留言 */
    private Long parentId;

    /** 留言时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
