package com.fitcraft.infrastructure.persistence.identity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * user_session 表映射；created_at/updated_at 由数据库默认值维护，不在此映射.
 *
 * @author wbh.
 * @since 2026/12/18 00:47:31.
 */
@Getter
@Setter
@Table("user_session")
public class UserSessionRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 会话令牌的 SHA-256 摘要（小写十六进制），唯一键；令牌原文不落库. */
  private String tokenHash;

  /** 会话所属的用户 id. */
  private Long userId;

  /** 过期时刻，晚于当前时间的会话才有效. */
  private Instant expiresAt;
}
