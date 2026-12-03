package com.kami.exam.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Redis 实现：白名单键带 TTL，登出时删白名单并写拒绝名单，已签发的 token 立刻失效。 */
@Component
@ConditionalOnProperty(name = "exam.token.store", havingValue = "redis", matchIfMissing = true)
public class RedisTokenStore implements TokenStore {

    private static final String WHITE = "token:white:";
    private static final String DENY = "token:deny:";

    private final StringRedisTemplate redis;

    public RedisTokenStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void register(String jti, long userId, long ttlMinutes) {
        redis.opsForValue().set(WHITE + jti, String.valueOf(userId), Duration.ofMinutes(ttlMinutes));
    }

    @Override
    public boolean isActive(String jti, long userId) {
        if (Boolean.TRUE.equals(redis.hasKey(DENY + jti))) {
            return false;
        }
        String owner = redis.opsForValue().get(WHITE + jti);
        return owner != null && owner.equals(String.valueOf(userId));
    }

    @Override
    public void revoke(String jti, long ttlMinutes) {
        redis.delete(WHITE + jti);
        redis.opsForValue().set(DENY + jti, "1", Duration.ofMinutes(ttlMinutes));
    }

    @Override
    public String name() {
        return "redis";
    }
}
