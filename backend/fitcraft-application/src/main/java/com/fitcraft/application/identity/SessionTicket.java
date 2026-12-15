package com.fitcraft.application.identity;

/**
 * 新签发的会话凭证.
 *
 * @param token 会话令牌，客户端放在 Authorization: Bearer 头中.
 * @param expiresInSeconds 有效期，单位秒.
 * @author wbh.
 * @since 2026/12/15 05:31:18.
 */
public record SessionTicket(String token, long expiresInSeconds) {}
