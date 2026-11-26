package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 操作日志（对应库表 sys_operation_log） */
@Data
@TableName("sys_operation_log")
public class SysLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 操作描述，如 GET /api/college/page */
    private String operation;

    private String method;

    private String path;

    private String ip;

    private Integer statusCode;

    private Long costMs;

    private String errorMsg;

    private LocalDateTime createdAt;
}
