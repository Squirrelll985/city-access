package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.common.BizException;
import com.lab.dto.LoginDTO;
import com.lab.dto.PasswordDTO;
import com.lab.dto.ProfileDTO;
import com.lab.dto.RegisterDTO;
import com.lab.entity.SysUser;
import com.lab.mapper.SysUserMapper;
import com.lab.security.JwtUtil;
import com.lab.security.UserContext;
import com.lab.service.AuthService;
import com.lab.vo.LoginVO;
import com.lab.vo.MenuVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 认证与个人中心实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    public void register(RegisterDTO dto) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (exists != null && exists > 0) {
            throw new BizException("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        // 密码使用 BCrypt 加密后入库，数据库中不保存明文
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setStudentNo(dto.getStudentNo());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setRole("STUDENT");
        user.setCreditScore(100);
        user.setStatus(1);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册时由唯一索引兜底
            throw new BizException("用户名已存在");
        }
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException("账号已被禁用，请联系管理员");
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        log.info("用户 {} 登录成功", user.getUsername());
        return new LoginVO(token, user);
    }

    @Override
    public SysUser me() {
        SysUser user = userMapper.selectById(UserContext.requireUserId());
        if (user == null) {
            throw new BizException(401, "用户不存在，请重新登录");
        }
        return user;
    }

    @Override
    public SysUser updateProfile(ProfileDTO dto) {
        Long userId = UserContext.requireUserId();
        SysUser update = new SysUser();
        update.setId(userId);
        update.setRealName(dto.getRealName());
        update.setPhone(dto.getPhone());
        update.setEmail(dto.getEmail());
        update.setAvatar(dto.getAvatar());
        userMapper.updateById(update);
        return userMapper.selectById(userId);
    }

    @Override
    public void updatePassword(PasswordDTO dto) {
        Long userId = UserContext.requireUserId();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在，请重新登录");
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
            throw new BizException("新密码不能与原密码相同");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userMapper.updateById(update);
    }

    @Override
    public List<MenuVO> menus() {
        String role = UserContext.getRole();
        if ("ADMIN".equals(role)) {
            return adminMenus();
        }
        return studentMenus();
    }

    /** 学生菜单 */
    private List<MenuVO> studentMenus() {
        List<MenuVO> menus = new ArrayList<>();
        menus.add(menu(1L, "/dashboard", "Dashboard", "首页", "HomeFilled"));
        menus.add(menu(2L, "/devices", "Devices", "设备预约", "Monitor"));
        menus.add(menu(3L, "/my-reservations", "MyReservations", "我的预约", "Calendar"));
        menus.add(menu(4L, "/consumables", "Consumables", "耗材领用", "Box"));
        menus.add(menu(5L, "/notices", "Notices", "我的消息", "Bell"));
        return menus;
    }

    /** 管理员菜单 */
    private List<MenuVO> adminMenus() {
        List<MenuVO> menus = new ArrayList<>();
        menus.add(menu(1L, "/dashboard", "Dashboard", "首页", "HomeFilled"));
        menus.add(menu(2L, "/admin/devices", "AdminDevices", "设备管理", "Monitor"));
        menus.add(menu(3L, "/admin/categories", "AdminCategories", "分类管理", "Setting"));
        menus.add(menu(4L, "/admin/reservations", "AdminReservations", "预约审核", "Tickets"));
        menus.add(menu(5L, "/admin/consumables", "AdminConsumables", "耗材管理", "Box"));
        menus.add(menu(6L, "/admin/records", "AdminRecords", "领用审核", "Files"));
        menus.add(menu(7L, "/admin/users", "AdminUsers", "用户管理", "User"));
        menus.add(menu(8L, "/admin/stats", "AdminStats", "数据统计", "DataAnalysis"));
        return menus;
    }

    private MenuVO menu(Long id, String path, String name, String title, String icon) {
        MenuVO menu = new MenuVO();
        menu.setId(id);
        menu.setPath(path);
        menu.setName(name);
        menu.setTitle(title);
        menu.setIcon(icon);
        return menu;
    }
}
