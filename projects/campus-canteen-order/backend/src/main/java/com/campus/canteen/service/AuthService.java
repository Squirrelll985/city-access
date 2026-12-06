package com.campus.canteen.service;

import com.campus.canteen.domain.User;
import com.campus.canteen.dto.LoginResponse;
import com.campus.canteen.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String STAFF_OPENID = "staff_dev_openid";

    private final UserMapper userMapper;

    public LoginResponse login(String code) {
        String openid = resolveOpenid(code);
        User user = userMapper.findByOpenid(openid);
        if (user == null) {
            user = new User();
            user.setOpenid(openid);
            user.setNickname(STAFF_OPENID.equals(openid) ? "食堂管理" : "同学");
            user.setRole(STAFF_OPENID.equals(openid) ? "STAFF" : "USER");
            userMapper.insert(user);
        }
        return new LoginResponse(String.valueOf(user.getId()), user);
    }

    private static String resolveOpenid(String code) {
        if ("dev-staff".equals(code)) {
            return STAFF_OPENID;
        }
        return "wx_" + Integer.toHexString(Objects.hash(code));
    }
}
