package com.supermarket.forecast.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.common.BizException;
import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.common.PasswordUtil;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.config.LoginUser;
import com.supermarket.forecast.entity.Store;
import com.supermarket.forecast.entity.SysUser;
import com.supermarket.forecast.mapper.StoreMapper;
import com.supermarket.forecast.mapper.SysUserMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户与登录相关业务。
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper userMapper;
    private final StoreMapper storeMapper;

    public LoginUser login(String username, String password, HttpSession session) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null || !PasswordUtil.matches(password, user.getPassword())) {
            throw new BizException("用户名或密码不正确");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException("该账号已被停用，请联系管理员");
        }
        LoginUser loginUser = new LoginUser();
        loginUser.setId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setRealName(user.getRealName());
        loginUser.setRole(user.getRole());
        loginUser.setStoreId(user.getStoreId());
        Long currentStore = user.getStoreId();
        if (currentStore != null) {
            Store store = storeMapper.selectById(currentStore);
            loginUser.setStoreName(store == null ? "" : store.getStoreName());
        } else {
            Store first = storeMapper.selectList(new LambdaQueryWrapper<Store>()
                    .orderByAsc(Store::getId).last("limit 1")).stream().findFirst().orElse(null);
            if (first != null) {
                currentStore = first.getId();
                loginUser.setStoreName(first.getStoreName());
            }
        }
        if (currentStore != null) {
            SessionUtil.switchStore(session, currentStore);
        }
        session.setAttribute(com.supermarket.forecast.config.LoginInterceptor.SESSION_KEY, loginUser);

        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(update);
        return loginUser;
    }

    public PageData<SysUser> page(long pageNum, long pageSize, String kw) {
        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<SysUser>()
                        .and(kw != null && !kw.isBlank(), w -> w.like(SysUser::getUsername, kw)
                                .or().like(SysUser::getRealName, kw))
                        .orderByAsc(SysUser::getId));
        page.getRecords().forEach(u -> u.setPassword(null));
        return PageData.of(page);
    }

    public List<Store> allStores() {
        return storeMapper.selectList(new LambdaQueryWrapper<Store>().orderByAsc(Store::getId));
    }

    @Transactional
    public void save(SysUser user, boolean create) {
        if (create) {
            Long cnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, user.getUsername()));
            if (cnt > 0) {
                throw new BizException("用户名已存在");
            }
            user.setPassword(PasswordUtil.encrypt(
                    user.getPassword() == null || user.getPassword().isBlank() ? "123456" : user.getPassword()));
            user.setCreateTime(LocalDateTime.now());
            user.setStatus(user.getStatus() == null ? 1 : user.getStatus());
            userMapper.insert(user);
        } else {
            SysUser exist = userMapper.selectById(user.getId());
            if (exist == null) {
                throw new BizException("用户不存在");
            }
            user.setPassword(null);
            user.setUsername(null);
            userMapper.updateById(user);
        }
    }

    public void resetPassword(Long id) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setPassword(PasswordUtil.encrypt(System.getenv("DEMO_ACCOUNT_PASSWORD")));
        userMapper.updateById(user);
    }

    public void toggleStatus(Long id) {
        SysUser exist = userMapper.selectById(id);
        if (exist == null) {
            throw new BizException("用户不存在");
        }
        SysUser user = new SysUser();
        user.setId(id);
        user.setStatus(exist.getStatus() != null && exist.getStatus() == 1 ? 0 : 1);
        userMapper.updateById(user);
    }

    public void changePassword(Long userId, String oldPwd, String newPwd) {
        SysUser exist = userMapper.selectById(userId);
        if (exist == null || !PasswordUtil.matches(oldPwd, exist.getPassword())) {
            throw new BizException("原密码不正确");
        }
        if (newPwd == null || newPwd.length() < 6) {
            throw new BizException("新密码长度不能少于 6 位");
        }
        SysUser user = new SysUser();
        user.setId(userId);
        user.setPassword(PasswordUtil.encrypt(newPwd));
        userMapper.updateById(user);
    }
}
