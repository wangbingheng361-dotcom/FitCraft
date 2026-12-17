package com.fitcraft.application.identity;

import java.util.Optional;

/**
 * 会话存储出站端口：签发、解析与吊销登录令牌，实现位于 infrastructure（MySQL user_session 表）.
 *
 * @author wbh.
 * @since 2026/12/15 05:31:18.
 */
public interface SessionStore {

  /**
   * 为用户签发新会话.
   *
   * @param userId 用户 id.
   * @return 会话凭证.
   */
  SessionTicket create(Long userId);

  /**
   * 解析令牌对应的用户.
   *
   * @param token 会话令牌.
   * @return 用户 id；令牌不存在或已过期时为空.
   */
  Optional<Long> findUserId(String token);

  /**
   * 吊销令牌，令牌不存在时静默忽略.
   *
   * @param token 会话令牌.
   */
  void revoke(String token);
}
