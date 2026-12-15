package com.fitcraft.application.identity;

/**
 * 登录结果.
 *
 * @param token 会话令牌.
 * @param expiresInSeconds 令牌有效期，单位秒.
 * @param userId 用户 id.
 * @param newUser 是否为本次登录新注册的用户，前端据此进入建档引导.
 * @author wbh.
 * @since 2026/12/15 05:31:18.
 */
public record LoginVo(String token, long expiresInSeconds, Long userId, boolean newUser) {}
