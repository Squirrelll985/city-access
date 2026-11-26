package com.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 访问日志。
 */
@Data
@TableName("t_visit_log")
public class VisitLog {

    @TableId(type = IdType.AUTO)
    private Long logId;

    private Long articleId;

    private Long userId;

    private String ip;

    private String referer;

    private String userAgent;

    private LocalDateTime visitTime;
}
