package com.campus.trade.security;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class SessionRegistry {

    private final Map<String, AuthUser> sessions = new ConcurrentHashMap<>();

    public String createSession(AuthUser user) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, user);
        return token;
    }

    public Optional<AuthUser> resolve(String bearerToken) {
        if (bearerToken == null || bearerToken.isBlank()) {
            return Optional.empty();
        }
        String t = bearerToken.startsWith("Bearer ") ? bearerToken.substring(7).trim() : bearerToken.trim();
        return Optional.ofNullable(sessions.get(t));
    }

    public void invalidate(String bearerToken) {
        if (bearerToken == null || bearerToken.isBlank()) {
            return;
        }
        String t = bearerToken.startsWith("Bearer ") ? bearerToken.substring(7).trim() : bearerToken.trim();
        sessions.remove(t);
    }
}
