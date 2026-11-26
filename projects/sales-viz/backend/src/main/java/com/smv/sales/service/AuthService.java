package com.smv.sales.service;

import com.smv.sales.dto.LoginDTO;
import com.smv.sales.dto.RegisterDTO;
import com.smv.sales.vo.LoginVO;

/**
 * 认证服务
 */
public interface AuthService {

    LoginVO login(LoginDTO dto);

    void register(RegisterDTO dto);
}
