package com.campus.community.service;

import com.campus.community.dto.LoginDTO;
import com.campus.community.dto.PasswordDTO;
import com.campus.community.dto.RegisterDTO;
import com.campus.community.vo.LoginVO;
import com.campus.community.vo.UserVO;

public interface AuthService {
    LoginVO login(LoginDTO dto);
    void register(RegisterDTO dto);
    UserVO getProfile();
    void logout();
    void updatePassword(PasswordDTO dto);
    UserVO updateProfile(UserVO vo);
}
