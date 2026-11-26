package com.bs.dao;

import com.bs.entity.User;

import java.util.List;

/**
 * 用户数据访问接口。
 */
public interface UserDao {

    /** 按登录名查询用户 */
    User findByUsername(String username);

    /** 按主键查询用户 */
    User findById(int id);

    /** 新增用户，返回自增主键 */
    int insert(User user);

    /** 修改用户基本资料 */
    int update(User user);

    /** 修改密码摘要与盐值 */
    int updatePassword(int id, String password, String salt);

    /** 修改用户状态：1 启用，0 禁用 */
    int updateStatus(int id, int status);

    /** 修改头像路径 */
    int updateAvatar(int id, String avatar);

    /** 登录名是否已存在 */
    boolean existsUsername(String username);

    /** 分页查询用户，keyword 匹配登录名或姓名，role 为空表示全部角色 */
    List<User> findPage(String keyword, String role, int startIndex, int pageSize);

    /** 统计符合条件的用户数 */
    int count(String keyword, String role);

    /** 访客按姓名或描述搜索用户 */
    List<User> searchByKeyword(String keyword, int limit);

    /** 用户总数 */
    int countAll();
}
