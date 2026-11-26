package com.labsafety.qa.security;

import com.labsafety.qa.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenBlacklistService {

    private static final Logger log = LoggerFactory.getLogger(TokenBlacklistService.class);
    private final Map<String, Long> memoryBlacklist = new ConcurrentHashMap<>();
    private final StringRedisTemplate redisTemplate;
    private final AppProperties properties;
    private volatile boolean redisHealthy = false;

    public TokenBlacklistService(StringRedisTemplate redisTemplate, AppProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    @PostConstruct
    public void probe() {
        if (!properties.getSecurity().isUseRedisBlacklist()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set("lab:jwt:probe", "1", Duration.ofSeconds(5));
            redisHealthy = true;
            log.info("Redis token blacklist enabled");
        } catch (Exception ex) {
            redisHealthy = false;
            log.warn("Redis unavailable, token blacklist falls back to memory: {}", ex.getMessage());
        }
    }

    public void blacklist(String jti, long expirationMillis) {
        long ttlMillis = Math.max(1000, expirationMillis - System.currentTimeMillis());
        if (properties.getSecurity().isUseRedisBlacklist() && redisHealthy) {
            try {
                redisTemplate.opsForValue().set(key(jti), "1", Duration.ofMillis(ttlMillis));
                return;
            } catch (Exception ex) {
                redisHealthy = false;
                log.warn("Redis write failed, using memory blacklist: {}", ex.getMessage());
            }
        }
        memoryBlacklist.put(jti, expirationMillis);
    }

    public boolean isBlacklisted(String jti) {
        if (jti == null || jti.isBlank()) {
            return false;
        }
        if (properties.getSecurity().isUseRedisBlacklist() && redisHealthy) {
            try {
                if (Boolean.TRUE.equals(redisTemplate.hasKey(key(jti)))) {
                    return true;
                }
            } catch (Exception ex) {
                redisHealthy = false;
            }
        }
        Long expiration = memoryBlacklist.get(jti);
        if (expiration == null) {
            return false;
        }
        if (expiration < System.currentTimeMillis()) {
            memoryBlacklist.remove(jti);
            return false;
        }
        return true;
    }

    private String key(String jti) {
        return "lab:jwt:black:" + jti;
    }
}
