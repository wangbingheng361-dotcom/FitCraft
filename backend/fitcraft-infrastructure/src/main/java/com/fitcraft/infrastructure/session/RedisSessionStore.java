package com.fitcraft.infrastructure.session;

import com.fitcraft.application.identity.SessionStore;
import com.fitcraft.application.identity.SessionTicket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 基于 Redis 的会话存储.
 *
 * <p>令牌为 32 字节随机数的 base64url 编码；Redis 中只存令牌的 SHA-256 摘要作为 key，Redis 数据泄露也无法还原可用令牌. key 格式见 {@link
 * #KEY_PREFIX}，value 为用户 id.
 *
 * @author wbh.
 * @since 2026/12/15 06:13:27.
 */
@Component
@RequiredArgsConstructor
public class RedisSessionStore implements SessionStore {

  /** 会话 key 前缀，完整格式 fitcraft:session:{sha256(token)}. */
  static final String KEY_PREFIX = "fitcraft:session:";

  /** 令牌随机字节数，256 位熵. */
  private static final int TOKEN_BYTES = 32;

  /** 令牌摘要算法. */
  private static final String DIGEST_ALGORITHM = "SHA-256";

  /** 线程安全的强随机数源. */
  private static final SecureRandom RANDOM = new SecureRandom();

  /** Redis 字符串操作模板. */
  private final StringRedisTemplate redisTemplate;

  /** 会话配置. */
  private final SessionProperties properties;

  /**
   * 为用户签发新会话.
   *
   * @param userId 用户 id.
   * @return 会话凭证.
   */
  @Override
  public SessionTicket create(Long userId) {
    byte[] bytes = new byte[TOKEN_BYTES];
    RANDOM.nextBytes(bytes);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    redisTemplate.opsForValue().set(key(token), String.valueOf(userId), properties.ttl());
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
    return Optional.ofNullable(redisTemplate.opsForValue().get(key(token))).map(Long::valueOf);
  }

  /**
   * 吊销令牌.
   *
   * @param token 会话令牌.
   */
  @Override
  public void revoke(String token) {
    redisTemplate.delete(key(token));
  }

  /**
   * 计算令牌对应的 Redis key.
   *
   * @param token 会话令牌.
   * @return Redis key.
   * @throws IllegalStateException JDK 缺少 SHA-256 实现时（属于运行环境错误）.
   */
  static String key(String token) {
    try {
      byte[] digest =
          MessageDigest.getInstance(DIGEST_ALGORITHM)
              .digest(token.getBytes(StandardCharsets.UTF_8));
      return KEY_PREFIX + HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("JDK 缺少 " + DIGEST_ALGORITHM + " 摘要算法", e);
    }
  }
}
