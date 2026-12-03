package com.kami.exam.security;

import org.springframework.stereotype.Service;

/** 控制器只依赖本类；具体落到 Redis 还是内存由 exam.token.store 决定。 */
@Service
public class TokenService {

    private final TokenStore store;

    public TokenService(TokenStore store) {
        this.store = store;
    }

    public void register(String jti, long userId, long ttlMinutes) {
        store.register(jti, userId, ttlMinutes);
    }

    public boolean isActive(String jti, long userId) {
        return store.isActive(jti, userId);
    }

    public void revoke(String jti, long ttlMinutes) {
        store.revoke(jti, ttlMinutes);
    }

    public String storeName() {
        return store.name();
    }
}
