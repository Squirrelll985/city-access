package com.readingnotes.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtUtilTest {

    private JwtUtil newJwtUtil(long expireHours) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("unit-test-secret-key-with-more-than-32-bytes-2026");
        properties.setExpireHours(expireHours);
        properties.setIssuer("reading-notes-test");
        return new JwtUtil(properties);
    }

    @Test
    void createAndParseToken() {
        JwtUtil jwtUtil = newJwtUtil(1);
        String token = jwtUtil.createToken(42L);

        assertEquals(42L, jwtUtil.parseUserId(token));
    }

    @Test
    void rejectsMalformedToken() {
        JwtUtil jwtUtil = newJwtUtil(1);

        assertNull(jwtUtil.parseUserId("not-a-jwt"));
        assertNull(jwtUtil.parseUserId(""));
        assertNull(jwtUtil.parseUserId(null));
    }
}
