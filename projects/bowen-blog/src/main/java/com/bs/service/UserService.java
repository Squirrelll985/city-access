package com.bs.service;

import com.bs.entity.User;
import com.bs.util.PageBean;

import java.util.List;

/**
 * 用户业务接口。
 */
public interface UserService {

    /** 登录校验，成功返回用户对象 */
    User login(String username, String password);

    /** 普通用户注册 */
    void register(User user, String rawPassword);

    /** 按编号查询用户 */
    User findById(int id);

    /** 修改个人资料 */
    void updateInfo(User user);

    /** 修改本人密码 */
    void changePassword(int userId, String oldPassword, String newPassword);

    /** 管理员分页查询用户 */
    PageBean<User> listUsers(String keyword, String role, int pageNo, int pageSize);

    /** 访客按姓名或描述搜索用户 */
    List<User> searchUsers(String keyword);

    /** 管理员添加用户（普通用户或管理员） */
    void addUser(User user, String rawPassword, User operator);

    /** 管理员修改用户资料 */
    void updateUserByAdmin(User user, User operator);

    /** 管理员重置用户密码 */
    void resetPassword(int targetUserId, String newPassword, User operator);

    /** 管理员启用或禁用用户 */
    void changeStatus(int targetUserId, int status, User operator);

    /** 用户总数 */
    int countUsers();
}
