package com.fitcraft.infrastructure.session;

import static com.fitcraft.infrastructure.persistence.identity.table.UserSessionRowTableDef.USER_SESSION_ROW;

import com.fitcraft.application.identity.SessionStore;
import com.fitcraft.application.identity.SessionTicket;
import com.fitcraft.infrastructure.persistence.identity.UserSessionMapper;
import com.fitcraft.infrastructure.persistence.identity.UserSessionRow;
import com.mybatisflex.core.query.QueryWrapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 基于 MySQL user_session 表的会话存储.
 *
 * <p>令牌为 32 字节随机数的 base64url 编码；表里只存令牌的 SHA-256 摘要，库数据泄露也无法还原可用令牌.
 *
 * <p>过期判定放在查询条件里，不依赖定时任务；用户再次登录时顺带删除他名下已过期的会话，表的行数随活跃用户数增长.
 *
 * @author wbh.
 * @since 2026/12/18 00:47:31.
 */
@Component
@RequiredArgsConstructor
public class MySqlSessionStore implements SessionStore {

  /** 令牌随机字节数，256 位熵. */
  private static final int TOKEN_BYTES = 32;

  /** 令牌摘要算法. */
  private static final String DIGEST_ALGORITHM = "SHA-256";

  /** 线程安全的强随机数源. */
  private static final SecureRandom RANDOM = new SecureRandom();

  /** user_session Mapper. */
  private final UserSessionMapper userSessionMapper;

  /** 会话配置. */
  private final SessionProperties properties;

  /** 业务时钟，用于计算与判定过期时刻. */
  private final Clock clock;

  /**
   * 为用户签发新会话，并清理该用户已过期的会话.
   *
   * @param userId 用户 id.
   * @return 会话凭证.
   */
  @Override
  public SessionTicket create(Long userId) {
    Instant now = clock.instant();
    userSessionMapper.deleteByQuery(
        QueryWrapper.create()
            .where(USER_SESSION_ROW.USER_ID.eq(userId))
            .and(USER_SESSION_ROW.EXPIRES_AT.le(now)));
    String token = newToken();
    UserSessionRow row = new UserSessionRow();
    row.setTokenHash(hash(token));
    row.setUserId(userId);
    row.setExpiresAt(now.plus(properties.ttl()));
    userSessionMapper.insertSelective(row);
    return new SessionTicket(token, properties.ttl().toSeconds());
  }

  /**
   * 解析令牌对应的用户.
   *
   * @param token 会话令牌.
   * @return 用户 id；令牌不存在或已过期时为空.
   */
  @Override
  public Optional<Long> findUserId(String token) {
    QueryWrapper query =
        QueryWrapper.create()
            .select(USER_SESSION_ROW.USER_ID)
            .where(USER_SESSION_ROW.TOKEN_HASH.eq(hash(token)))
            .and(USER_SESSION_ROW.EXPIRES_AT.gt(clock.instant()));
    return Optional.ofNullable(userSessionMapper.selectOneByQuery(query))
        .map(UserSessionRow::getUserId);
  }

  /**
   * 吊销令牌，令牌不存在时删除 0 行，静默忽略.
   *
   * @param token 会话令牌.
   */
  @Override
  public void revoke(String token) {
    userSessionMapper.deleteByQuery(
        QueryWrapper.create().where(USER_SESSION_ROW.TOKEN_HASH.eq(hash(token))));
  }

  /**
   * 生成新的会话令牌.
   *
   * @return base64url 编码（无填充）的随机令牌.
   */
  private static String newToken() {
    byte[] bytes = new byte[TOKEN_BYTES];
    RANDOM.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  /**
   * 计算令牌的摘要，作为 user_session.token_hash 的取值.
   *
   * @param token 会话令牌.
   * @return 小写十六进制的 SHA-256 摘要，固定 64 个字符.
   * @throws IllegalStateException JDK 缺少 SHA-256 实现时（属于运行环境错误）.
   */
  static String hash(String token) {
    try {
      byte[] digest =
          MessageDigest.getInstance(DIGEST_ALGORITHM)
              .digest(token.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("JDK 缺少 " + DIGEST_ALGORITHM + " 摘要算法", e);
    }
  }
}
