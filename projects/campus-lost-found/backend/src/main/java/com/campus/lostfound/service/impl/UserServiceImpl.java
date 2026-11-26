package com.campus.lostfound.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.MD5Util;
import com.campus.lostfound.dto.RegisterDTO;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.mapper.UserMapper;
import com.campus.lostfound.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 用户服务实现
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public User login(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            return null;
        }
        User user = lambdaQuery().eq(User::getUsername, username.trim()).one();
        if (user == null) {
            return null;
        }
        if (!MD5Util.md5(password).equals(user.getPassword())) {
            return null;
        }
        if (user.getDisabled() != null && user.getDisabled() == 1) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }
        return user;
    }

    @Override
    public User register(RegisterDTO dto) {
        if (!StringUtils.hasText(dto.getUsername()) || !StringUtils.hasText(dto.getPassword())) {
            throw new BusinessException("用户名和密码不能为空");
        }
        String username = dto.getUsername().trim();
        long exists = lambdaQuery().eq(User::getUsername, username).count();
        if (exists > 0) {
            throw new BusinessException("用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        // 注册时对密码进行MD5加密后存储
        user.setPassword(MD5Util.md5(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setRole("USER");
        user.setDisabled(0);
        user.setCreateTime(LocalDateTime.now());
        save(user);
        return user;
    }

    @Override
    public void updateProfile(Long userId, User user) {
        User update = new User();
        update.setUserId(userId);
        update.setRealName(user.getRealName());
        update.setPhone(user.getPhone());
        updateById(update);
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        if (!StringUtils.hasText(oldPassword) || !StringUtils.hasText(newPassword)) {
            throw new BusinessException("原密码和新密码不能为空");
        }
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (!MD5Util.md5(oldPassword).equals(user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        User update = new User();
        update.setUserId(userId);
        update.setPassword(MD5Util.md5(newPassword));
        updateById(update);
    }
}
