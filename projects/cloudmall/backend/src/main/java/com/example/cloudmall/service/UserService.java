package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cloudmall.common.BizException;
import com.example.cloudmall.common.PageResult;
import com.example.cloudmall.common.JwtUtil;
import com.example.cloudmall.dto.LoginDTO;
import com.example.cloudmall.dto.PasswordDTO;
import com.example.cloudmall.dto.RegisterDTO;
import com.example.cloudmall.entity.User;
import com.example.cloudmall.mapper.UserMapper;
import com.example.cloudmall.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public LoginVO register(RegisterDTO dto) {
        Long count = userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getUsername, dto.getUsername()));
        if (count != null && count > 0) {
            throw new BizException("该账号已被注册");
        }
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(StringUtils.hasText(dto.getNickname()) ? dto.getNickname() : dto.getUsername());
        user.setPhone(dto.getPhone());
        user.setRole(0);
        user.setStatus(1);
        userMapper.insert(user);
        return new LoginVO(jwtUtil.create(user.getId(), user.getUsername(), user.getRole()), user);
    }

    public LoginVO login(LoginDTO dto) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, dto.getUsername()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException("账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BizException("账号已被禁用，请联系管理员");
        }
        return new LoginVO(jwtUtil.create(user.getId(), user.getUsername(), user.getRole()), user);
    }

    public User getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(401, "用户不存在，请重新登录");
        }
        return user;
    }

    public User updateProfile(Long userId, User form) {
        User user = getById(userId);
        if (StringUtils.hasText(form.getNickname())) {
            user.setNickname(form.getNickname());
        }
        user.setAvatar(form.getAvatar());
        user.setPhone(form.getPhone());
        user.setEmail(form.getEmail());
        userMapper.updateById(user);
        return user;
    }

    public void changePassword(Long userId, PasswordDTO dto) {
        User user = getById(userId);
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userMapper.updateById(user);
    }

    public PageResult<User> adminPage(int pageNum, int pageSize, String keyword, Integer role, Integer status) {
        var wrapper = Wrappers.<User>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(q -> q.like(User::getUsername, keyword).or().like(User::getNickname, keyword));
        }
        if (role != null) {
            wrapper.eq(User::getRole, role);
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        wrapper.orderByDesc(User::getId);
        return PageResult.of(userMapper.selectPage(new Page<>(Math.max(pageNum, 1), pageSize), wrapper));
    }

    public void setStatus(Long id, Integer status, Long operatorId) {
        if (id.equals(operatorId)) {
            throw new BizException("不能修改自己的账号状态");
        }
        User user = getById(id);
        user.setStatus(status);
        userMapper.updateById(user);
    }

    public void setRole(Long id, Integer role, Long operatorId) {
        if (id.equals(operatorId)) {
            throw new BizException("不能修改自己的角色");
        }
        if (role == null || role < 0 || role > 2) {
            throw new BizException("角色不合法");
        }
        User user = getById(id);
        user.setRole(role);
        userMapper.updateById(user);
    }

    public void resetPassword(Long id) {
        User user = getById(id);
        user.setPassword(passwordEncoder.encode(System.getenv("DEMO_ACCOUNT_PASSWORD")));
        userMapper.updateById(user);
    }
}
