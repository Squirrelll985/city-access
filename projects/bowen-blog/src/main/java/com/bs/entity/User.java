package com.bs.entity;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Timestamp;

/**
 * 用户实体类，对应数据表 t_user。
 * 普通用户（USER）可自行注册，管理员（ADMIN）只能由其他管理员添加。
 */
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户编号 */
    private Integer id;
    /** 登录名，唯一 */
    private String username;
    /** 密码摘要（SHA-256 加盐） */
    private String password;
    /** 密码盐值 */
    private String salt;
    /** 真实姓名 */
    private String realName;
    /** 性别：男 / 女 */
    private String sex;
    /** 出生日期 */
    private Date birthday;
    /** 手机号码 */
    private String phone;
    /** 电子邮箱 */
    private String email;
    /** 微信号 */
    private String wechat;
    /** 个人描述 */
    private String description;
    /** 头像相对路径 */
    private String avatar;
    /** 角色：USER 普通用户，ADMIN 管理员 */
    private String role;
    /** 状态：1 正常，0 禁用 */
    private Integer status;
    /** 注册日期 */
    private Timestamp regDate;
    /** 最后修改日期 */
    private Timestamp lastModifyDate;

    /** 非持久化属性：该用户发表的文章数量，用于用户列表展示 */
    private int articleCount;

    public User() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        this.salt = salt;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }

    public Date getBirthday() {
        return birthday;
    }

    public void setBirthday(Date birthday) {
        this.birthday = birthday;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getWechat() {
        return wechat;
    }

    public void setWechat(String wechat) {
        this.wechat = wechat;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Timestamp getRegDate() {
        return regDate;
    }

    public void setRegDate(Timestamp regDate) {
        this.regDate = regDate;
    }

    public Timestamp getLastModifyDate() {
        return lastModifyDate;
    }

    public void setLastModifyDate(Timestamp lastModifyDate) {
        this.lastModifyDate = lastModifyDate;
    }

    public int getArticleCount() {
        return articleCount;
    }

    public void setArticleCount(int articleCount) {
        this.articleCount = articleCount;
    }

    /** 是否为管理员 */
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    /** 是否处于正常状态 */
    public boolean isEnabled() {
        return status != null && status == 1;
    }
}
