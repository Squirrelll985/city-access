package com.smv.sales.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.smv.sales.common.PageResult;
import com.smv.sales.dto.PasswordDTO;
import com.smv.sales.entity.SysUser;

import java.util.Map;

/**
 * 用户服务
 */
public interface UserService extends IService<SysUser> {

    PageResult<Map<String, Object>> pageUsers(Integer pageNum, Integer pageSize, String keyword, String role, Integer status);

    SysUser getInfo(Long userId);

    void updateInfo(Long userId, SysUser user);

    void changePassword(Long userId, PasswordDTO dto);

    void resetPassword(Long userId, String password);

    void changeStatus(Long userId, Integer status);

    void removeUser(Long userId);

    Map<String, Object> adminSave(SysUser user);
}
