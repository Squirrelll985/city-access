package com.lab.service;

import com.lab.common.PageResult;
import com.lab.dto.LoginDTO;
import com.lab.dto.PasswordDTO;
import com.lab.dto.ProfileDTO;
import com.lab.dto.RegisterDTO;
import com.lab.entity.SysUser;
import com.lab.vo.LoginVO;
import com.lab.vo.MenuVO;

import java.util.List;

/**
 * 认证与个人中心服务
 */
public interface AuthService {

    /** 注册，角色固定 STUDENT */
    void register(RegisterDTO dto);

    /** 登录，返回 token 与用户信息 */
    LoginVO login(LoginDTO dto);

    /** 当前登录用户信息 */
    SysUser me();

    /** 修改个人资料 */
    SysUser updateProfile(ProfileDTO dto);

    /** 修改密码 */
    void updatePassword(PasswordDTO dto);

    /** 按角色返回菜单树 */
    List<MenuVO> menus();
}
