package com.lab.service;

import com.lab.common.PageResult;
import com.lab.entity.SysUser;

/**
 * 用户管理服务（管理员）
 */
public interface UserService {

    /** 用户分页 */
    PageResult<SysUser> page(long page, long size, String keyword, String role);

    /** 启用 / 禁用用户 */
    void updateStatus(Long id, Integer status);

    /** 重置密码为 123456 */
    void resetPassword(Long id);
}
