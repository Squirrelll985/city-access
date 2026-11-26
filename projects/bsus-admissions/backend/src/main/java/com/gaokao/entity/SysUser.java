package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表（用户名 + 密码注册，密码 BCrypt 哈希）
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户名（登录账号，唯一） */
    private String username;

    /** 密码不返回给前端 */
    @JsonIgnore
    private String password;

    /** 昵称 */
    @TableField("nickname")
    private String realName;

    private String phone;

    private String avatar;

    /** 角色：STUDENT 学生 / TEACHER 教师 / ADMIN 管理员 / PARENT 家长 */
    @TableField("role_code")
    private String role;

    private String province;

    private Integer score;

    private Integer rankNo;

    /** 选科，逗号分隔 */
    private String subjects;

    /** 班级（教师查看用） */
    private String className;

    /** 家长绑定的考生用户ID */
    private Long bindUserId;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
