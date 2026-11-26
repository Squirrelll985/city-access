package com.caijinxian.homeservice.config;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.caijinxian.homeservice.entity.User;
import com.caijinxian.homeservice.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 演示数据初始化：保证演示账号 demo / admin 始终可以用 123456 登录。
 * 正式环境应删除本类，改由后台创建账号。
 */
@Component
public class DemoDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final String DEMO_PASSWORD = System.getenv("DEMO_ACCOUNT_PASSWORD");

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;

    public DemoDataInitializer(UserMapper userMapper, BCryptPasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        ensureAccount("demo", "USER", "19900000001");
        ensureAccount("admin", "ADMIN", "19900000002");
    }

    private void ensureAccount(String username, String role, String phone) {
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
        if (user == null) {
            user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(DEMO_PASSWORD));
            user.setPhone(phone);
            user.setRole(role);
            user.setStatus(1);
            user.setCreatedAt(LocalDateTime.now());
            userMapper.insert(user);
            log.info("已创建演示账号：{} / {}（角色 {}）", username, DEMO_PASSWORD, role);
            return;
        }
        if (!passwordEncoder.matches(DEMO_PASSWORD, user.getPassword())) {
            user.setPassword(passwordEncoder.encode(DEMO_PASSWORD));
            user.setStatus(1);
            userMapper.updateById(user);
            log.info("已重置演示账号密码：{} / {}", username, DEMO_PASSWORD);
        }
    }
}
