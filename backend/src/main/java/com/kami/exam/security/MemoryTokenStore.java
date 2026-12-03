package com.kami.exam.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存兜底实现：单实例联调用。语义与 Redis 版一致（白名单 + 拒绝名单 + TTL），
 * 但重启即丢、不能跨实例，只用于本机演示；正式部署切回 redis。
 */
@Component
@ConditionalOnProperty(name = "exam.token.store", havingValue = "memory")
public class MemoryTokenStore implements TokenStore {

    private record Entry(String value, Instant expireAt) {
        boolean expired() {
            return Instant.now().isAfter(expireAt);
        }
    }

    private final Map<String, Entry> white = new ConcurrentHashMap<>();
    private final Map<String, Entry> deny = new ConcurrentHashMap<>();

    @Override
    public void register(String jti, long userId, long ttlMinutes) {
        white.put(jti, new Entry(String.valueOf(userId), Instant.now().plusSeconds(ttlMinutes * 60)));
    }

    @Override
    public boolean isActive(String jti, long userId) {
        Entry denied = deny.get(jti);
        if (denied != null && !denied.expired()) {
            return false;
        }
        Entry e = white.get(jti);
        return e != null && !e.expired() && e.value().equals(String.valueOf(userId));
    }

    @Override
    public void revoke(String jti, long ttlMinutes) {
        white.remove(jti);
        deny.put(jti, new Entry("1", Instant.now().plusSeconds(ttlMinutes * 60)));
    }

    @Override
    public String name() {
        return "memory";
    }
}
