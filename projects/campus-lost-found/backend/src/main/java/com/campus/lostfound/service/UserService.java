package com.campus.lostfound.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.lostfound.dto.RegisterDTO;
import com.campus.lostfound.entity.User;

/**
 * 用户服务
 */
public interface UserService extends IService<User> {

    /**
     * 登录校验，成功返回用户，失败返回 null
     */
    User login(String username, String password);

    /**
     * 注册新用户
     */
    User register(RegisterDTO dto);

    /**
     * 修改个人资料（真实姓名、手机号）
     */
    void updateProfile(Long userId, User user);

    /**
     * 修改密码
     */
    void changePassword(Long userId, String oldPassword, String newPassword);
}
