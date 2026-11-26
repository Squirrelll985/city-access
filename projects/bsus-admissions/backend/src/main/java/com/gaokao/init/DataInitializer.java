package com.gaokao.init;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.entity.SysUser;
import com.gaokao.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 首次启动初始化演示账号（用户名 + 密码，密码统一 123456）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        ensureUser("admin", "19900000001", "系统管理员", "ADMIN", null, null, null, null, null);
        ensureUser("teacher", "19900000002", "张老师", "TEACHER", "浙江", null, null, null, "高三(3)班");
        ensureUser("student", "19900000003", "林子婷", "STUDENT", "浙江", 660, 9000, "物理,化学,生物", "高三(3)班");
        ensureUser("parent", "19900000004", "林家长", "PARENT", "浙江", null, null, null, null);
        ensureUser("student2", "19900000005", "张博文", "STUDENT", "浙江", 612, 46000, "物理,化学,地理", "高三(3)班");
        ensureUser("student3", "19900000006", "李文轩", "STUDENT", "浙江", 638, 15000, "物理,化学,生物", "高三(3)班");
        ensureUser("student4", "19900000007", "王雨桐", "STUDENT", "浙江", 628, 24000, "历史,政治,地理", "高三(5)班");
        log.info("演示账号检查完成：admin / teacher / student / parent，密码统一 123456");
    }

    private SysUser ensureUser(String username, String phone, String name, String role, String province,
                               Integer score, Integer rankNo, String subjects, String className) {
        SysUser exists = userMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (exists != null) {
            return exists;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(System.getenv("DEMO_ACCOUNT_PASSWORD")));
        user.setRealName(name);
        user.setPhone(phone);
        user.setRole(role);
        user.setProvince(province);
        user.setScore(score);
        user.setRankNo(rankNo);
        user.setSubjects(subjects);
        user.setClassName(className);
        user.setStatus(1);
        userMapper.insert(user);
        return user;
    }
}
