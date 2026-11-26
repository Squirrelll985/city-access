package com.caijinxian.homeservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** 数据库保存 BCrypt 密文，任何接口都不返回该字段 */
    @JsonIgnore
    private String password;

    private String phone;

    /** USER / ADMIN */
    private String role;

    private Integer status;

    private LocalDateTime createdAt;
}
