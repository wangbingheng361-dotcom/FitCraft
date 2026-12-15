package com.fitcraft.interfaces.web.auth;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.http.HttpHeaders;

/**
 * 从 {@code Authorization: Bearer <token>} 请求头提取会话令牌.
 *
 * @author wbh.
 * @since 2026/12/15 06:33:05.
 */
public final class BearerTokens {

  /** Bearer 认证方案前缀. */
  private static final String BEARER_PREFIX = "Bearer ";

  /** 工具类不允许实例化. */
  private BearerTokens() {}

  /**
   * 提取请求中的令牌.
   *
   * @param request 当前请求.
   * @return 令牌；请求头缺失、方案不是 Bearer 或令牌为空时为空.
   */
  public static Optional<String> extract(HttpServletRequest request) {
    String header = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (header == null || !header.startsWith(BEARER_PREFIX)) {
      return Optional.empty();
    }
    String token = header.substring(BEARER_PREFIX.length()).trim();
    return token.isEmpty() ? Optional.empty() : Optional.of(token);
  }
}
