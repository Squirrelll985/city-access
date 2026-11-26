package com.blog.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 缓存服务：优先使用 Redis，Redis 不可用时自动降级为本地缓存，
 * 保证在没有 Redis 的环境下系统仍可运行。
 */
@Component
public class CacheService {

    private static final Logger log = LoggerFactory.getLogger(CacheService.class);

    private static final long REDIS_RETRY_MILLIS = 60_000L;

    private final StringRedisTemplate redis;

    private final Map<String, LocalValue> local = new ConcurrentHashMap<>();

    private volatile long redisRetryAt = 0L;

    public CacheService(ObjectProvider<StringRedisTemplate> provider) {
        this.redis = provider.getIfAvailable();
        if (this.redis == null) {
            log.warn("未配置 Redis，缓存自动降级为本地内存缓存");
        }
    }

    public boolean useRedis() {
        return redis != null && System.currentTimeMillis() >= redisRetryAt;
    }

    public boolean isRedisMode() {
        return useRedis();
    }

    public String get(String key) {
        if (useRedis()) {
            try {
                return redis.opsForValue().get(key);
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
        LocalValue value = alive(key);
        return value == null ? null : value.str;
    }

    public void set(String key, String value, long ttlSeconds) {
        if (useRedis()) {
            try {
                redis.opsForValue().set(key, value);
                if (ttlSeconds > 0) {
                    redis.expire(key, java.time.Duration.ofSeconds(ttlSeconds));
                }
                return;
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
        LocalValue entry = new LocalValue();
        entry.str = value;
        entry.expireAt = ttlSeconds > 0 ? System.currentTimeMillis() + ttlSeconds * 1000 : 0L;
        local.put(key, entry);
    }

    public void delete(String key) {
        if (useRedis()) {
            try {
                redis.delete(key);
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
        local.remove(key);
    }

    public boolean hasKey(String key) {
        if (useRedis()) {
            try {
                Boolean exists = redis.hasKey(key);
                if (Boolean.TRUE.equals(exists)) {
                    return true;
                }
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
        return alive(key) != null;
    }

    public long increment(String key, long ttlSeconds) {
        if (useRedis()) {
            try {
                Long value = redis.opsForValue().increment(key);
                if (value != null && value == 1L && ttlSeconds > 0) {
                    redis.expire(key, java.time.Duration.ofSeconds(ttlSeconds));
                }
                return value == null ? 0L : value;
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
        LocalValue entry = local.computeIfAbsent(key, k -> new LocalValue());
        synchronized (entry) {
            if (entry.counter == null) {
                entry.counter = 0L;
            }
            entry.counter++;
            entry.str = String.valueOf(entry.counter);
            if (ttlSeconds > 0) {
                entry.expireAt = System.currentTimeMillis() + ttlSeconds * 1000;
            }
            return entry.counter;
        }
    }

    public void pfAdd(String key, String... values) {
        if (useRedis()) {
            try {
                redis.opsForHyperLogLog().add(key, values);
                redis.expire(key, java.time.Duration.ofDays(2));
                return;
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
        LocalValue entry = local.computeIfAbsent(key, k -> new LocalValue());
        synchronized (entry) {
            if (entry.set == null) {
                entry.set = new HashSet<>();
            }
            entry.set.addAll(Arrays.asList(values));
            entry.expireAt = System.currentTimeMillis() + 2 * 24 * 3600 * 1000L;
        }
    }

    public long pfCount(String key) {
        if (useRedis()) {
            try {
                Long size = redis.opsForHyperLogLog().size(key);
                return size == null ? 0L : size;
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
        LocalValue entry = alive(key);
        return entry == null || entry.set == null ? 0L : entry.set.size();
    }

    private LocalValue alive(String key) {
        LocalValue value = local.get(key);
        if (value == null) {
            return null;
        }
        if (value.expireAt > 0 && value.expireAt < System.currentTimeMillis()) {
            local.remove(key);
            return null;
        }
        return value;
    }

    private void markRedisDown(Exception e) {
        redisRetryAt = System.currentTimeMillis() + REDIS_RETRY_MILLIS;
        log.warn("Redis 不可用，{} 毫秒内自动降级为本地缓存：{}", REDIS_RETRY_MILLIS, e.getMessage());
    }

    private static class LocalValue {
        private String str;
        private Long counter;
        private Set<String> set;
        private long expireAt;
    }
}
