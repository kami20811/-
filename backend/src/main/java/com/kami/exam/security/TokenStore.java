package com.kami.exam.security;

/** 令牌白名单/拒绝名单的存储抽象：默认 Redis，Redis 不可用时切内存实现。 */
public interface TokenStore {

    void register(String jti, long userId, long ttlMinutes);

    boolean isActive(String jti, long userId);

    void revoke(String jti, long ttlMinutes);

    String name();
}
