package com.campus.trade.bootstrap;

import com.campus.trade.entity.User;
import com.campus.trade.repository.UserRepository;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 演示：密码 123456；u001 管理员、u002 商家、其余 USER。
 */
@Component
@Order(Integer.MAX_VALUE)
public class DemoAuthBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public DemoAuthBootstrap(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<User> all = userRepository.findAll();
        boolean changed = false;
        for (User u : all) {
            if (u.getPwd() == null || u.getPwd().isBlank()) {
                u.setPwd(encoder.encode("123456"));
                changed = true;
            }
            String targetRole =
                    switch (u.getUserId()) {
                        case "u001" -> "ADMIN";
                        case "u002" -> "MERCHANT";
                        default -> "USER";
                    };
            if (!targetRole.equals(u.getRole())) {
                u.setRole(targetRole);
                changed = true;
            }
        }
        if (changed) {
            userRepository.saveAll(all);
        }
    }
}
