package com.smv.sales.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smv.sales.common.BizException;
import com.smv.sales.common.PageResult;
import com.smv.sales.dto.PasswordDTO;
import com.smv.sales.entity.SysUser;
import com.smv.sales.mapper.SysUserMapper;
import com.smv.sales.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户服务实现
 */
@Service
public class UserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements UserService {

    @Override
    public PageResult<Map<String, Object>> pageUsers(Integer pageNum, Integer pageSize,
                                                     String keyword, String role, Integer status) {
        LambdaQueryWrapper<SysUser> wrapper = Wrappers.lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getRealName, keyword)
                    .or().like(SysUser::getPhone, keyword));
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(SysUser::getRole, role);
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByDesc(SysUser::getId);
        Page<SysUser> page = this.page(new Page<>(pageNum, pageSize), wrapper);

        List<Map<String, Object>> list = new ArrayList<>();
        for (SysUser u : page.getRecords()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("realName", u.getRealName());
            m.put("phone", u.getPhone());
            m.put("email", u.getEmail());
            m.put("gender", u.getGender());
            m.put("role", u.getRole());
            m.put("points", u.getPoints());
            m.put("memberLevel", u.getMemberLevel());
            m.put("status", u.getStatus());
            m.put("createTime", u.getCreateTime());
            list.add(m);
        }
        return new PageResult<>(page.getTotal(), list);
    }

    @Override
    public SysUser getInfo(Long userId) {
        SysUser user = this.getById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        user.setPassword(null);
        return user;
    }

    @Override
    public void updateInfo(Long userId, SysUser user) {
        SysUser db = this.getById(userId);
        if (db == null) {
            throw new BizException("用户不存在");
        }
        db.setRealName(user.getRealName());
        db.setPhone(user.getPhone());
        db.setEmail(user.getEmail());
        db.setGender(user.getGender());
        db.setAvatar(user.getAvatar());
        this.updateById(db);
    }

    @Override
    public void changePassword(Long userId, PasswordDTO dto) {
        SysUser db = this.getById(userId);
        if (db == null) {
            throw new BizException("用户不存在");
        }
        if (!AuthServiceImpl.md5(dto.getOldPassword()).equals(db.getPassword())) {
            throw new BizException("原密码不正确");
        }
        db.setPassword(AuthServiceImpl.md5(dto.getNewPassword()));
        this.updateById(db);
    }

    @Override
    public void resetPassword(Long userId, String password) {
        if (!StringUtils.hasText(password) || password.length() < 6) {
            throw new BizException("密码长度不能少于6位");
        }
        SysUser db = this.getById(userId);
        if (db == null) {
            throw new BizException("用户不存在");
        }
        db.setPassword(AuthServiceImpl.md5(password));
        this.updateById(db);
    }

    @Override
    public void changeStatus(Long userId, Integer status) {
        SysUser db = this.getById(userId);
        if (db == null) {
            throw new BizException("用户不存在");
        }
        if ("admin".equals(db.getRole())) {
            throw new BizException("管理员账号不允许停用");
        }
        db.setStatus(status);
        this.updateById(db);
    }

    @Override
    public void removeUser(Long userId) {
        SysUser db = this.getById(userId);
        if (db == null) {
            throw new BizException("用户不存在");
        }
        if ("admin".equals(db.getRole())) {
            throw new BizException("管理员账号不允许删除");
        }
        this.removeById(userId);
    }

    @Override
    public Map<String, Object> adminSave(SysUser user) {
        if (user.getId() == null) {
            Long count = this.count(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getUsername, user.getUsername()));
            if (count > 0) {
                throw new BizException("用户名已存在");
            }
            user.setPassword(AuthServiceImpl.md5(
                    StringUtils.hasText(user.getPassword()) ? user.getPassword() : "123456"));
            user.setRole(StringUtils.hasText(user.getRole()) ? user.getRole() : "user");
            user.setStatus(1);
            user.setPoints(0);
            user.setMemberLevel("普通会员");
            user.setCreateTime(LocalDateTime.now());
            user.setUpdateTime(LocalDateTime.now());
            this.save(user);
        } else {
            SysUser db = this.getById(user.getId());
            if (db == null) {
                throw new BizException("用户不存在");
            }
            db.setRealName(user.getRealName());
            db.setPhone(user.getPhone());
            db.setEmail(user.getEmail());
            db.setGender(user.getGender());
            db.setMemberLevel(user.getMemberLevel());
            db.setPoints(user.getPoints());
            this.updateById(db);
        }
        Map<String, Object> res = new HashMap<>();
        res.put("id", user.getId());
        return res;
    }
}
