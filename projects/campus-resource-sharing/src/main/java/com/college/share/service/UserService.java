package com.college.share.service;

import com.college.share.common.BizException;
import com.college.share.dto.LoginResponse;
import com.college.share.entity.SysUser;
import com.college.share.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper userMapper;

    public LoginResponse.UserBrief me(long userId) {
        SysUser u = userMapper.findById(userId);
        if (u == null) {
            throw new BizException("用户不存在");
        }
        return new LoginResponse.UserBrief(u.getId(), u.getUsername(), u.getNickname(), u.getSchool());
    }
}
