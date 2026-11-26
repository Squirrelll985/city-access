package hq.lastmakeup.design.springboot.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.User;
import hq.lastmakeup.design.springboot.mapper.UserMapper;
import hq.lastmakeup.design.springboot.service.UserService;
import hq.lastmakeup.design.springboot.util.Md5Util;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 用户业务实现。
 * 注册时生成随机盐，密码按 MD5 + 盐加密后入库，绝不保存明文。
 */
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Override
    public User findByUsername(String username) {
        return userMapper.findByUsername(username);
    }

    @Override
    public User findById(Long userId) {
        return userMapper.findById(userId);
    }

    @Override
    public void register(String username, String password, String realName) {
        if (username == null || username.trim().length() < 3) {
            throw new IllegalArgumentException("用户名至少 3 个字符");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("密码至少 6 个字符");
        }
        if (userMapper.findByUsername(username.trim()) != null) {
            throw new IllegalArgumentException("用户名已存在");
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setSalt(Md5Util.randomSalt());
        user.setPassword(Md5Util.encode(password, user.getSalt()));
        user.setRealName(realName);
        user.setRole("OPERATOR");
        user.setStatus(1);
        userMapper.insert(user);
    }

    @Override
    public PageInfo<User> page(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(userMapper.findAll());
    }

    @Override
    public void updateStatus(Long userId, Integer status) {
        userMapper.updateStatus(userId, status);
    }

    @Override
    public long count() {
        return userMapper.count();
    }
}
