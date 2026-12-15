package com.fitcraft.infrastructure.persistence.identity;

import com.fitcraft.domain.identity.AccountStatus;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * user_account 表映射；created_at/updated_at 由数据库默认值维护，不在此映射.
 *
 * @author wbh.
 * @since 2026/12/15 05:58:03.
 */
@Getter
@Setter
@Table("user_account")
public class UserAccountRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 小程序 openid，唯一键. */
  private String openId;

  /** 开放平台 unionid. */
  private String unionId;

  /** 账号状态. */
  private AccountStatus status;

  /** 最近登录时间. */
  private Instant lastLoginAt;
}
