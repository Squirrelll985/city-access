package com.example.sims.service;

import com.example.sims.common.BusinessException;
import com.example.sims.common.PageResult;
import com.example.sims.entity.SysUser;
import com.example.sims.mapper.SysUserMapper;
import com.example.sims.util.PasswordUtil;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 账号管理业务（管理员使用）
 */
@Service
public class UserService {

    private final SysUserMapper userMapper;

    public UserService(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public PageResult<SysUser> page(String keyword, String role, int page, int size) {
        int offset = (page - 1) * size;
        List<SysUser> list = userMapper.search(keyword, role, offset, size);
        long total = userMapper.countSearch(keyword, role);
        return new PageResult<>(total, list, page, size);
    }

    /** 重置密码为系统默认密码，返回重置后的明文供管理员告知学生 */
    public String resetPassword(Integer id) {
        SysUser user = userMapper.findById(id);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        String salt = PasswordUtil.createSalt();
        userMapper.updatePassword(id, PasswordUtil.encrypt(AuthService.DEFAULT_PASSWORD, salt), salt);
        return AuthService.DEFAULT_PASSWORD;
    }

    /** 启用或禁用账号 */
    public void changeStatus(Integer id, Integer status) {
        SysUser user = userMapper.findById(id);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if ("admin".equals(user.getRole()) && status == 0) {
            throw new BusinessException("管理员账号不允许禁用");
        }
        userMapper.updateStatus(id, status);
    }

    public void delete(Integer id, Integer currentUserId) {
        SysUser user = userMapper.findById(id);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if (id.equals(currentUserId)) {
            throw new BusinessException("不能删除当前登录的账号");
        }
        if ("admin".equals(user.getRole())) {
            throw new BusinessException("管理员账号不允许删除");
        }
        userMapper.deleteById(id);
    }
}
