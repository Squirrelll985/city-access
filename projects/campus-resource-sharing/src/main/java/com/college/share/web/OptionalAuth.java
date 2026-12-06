package com.college.share.web;

import com.college.share.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class OptionalAuth {

    private final JwtService jwtService;

    public Optional<Long> userIdFromHeader(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return Optional.empty();
        }
        return jwtService.tryParseUserId(authorization.substring(7).trim());
    }
}
