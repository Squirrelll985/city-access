package com.readingnotes.dto;

import com.readingnotes.vo.UserVO;

public record LoginResponse(String token, UserVO user) {
}
