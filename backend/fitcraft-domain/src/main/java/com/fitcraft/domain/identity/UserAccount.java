package com.fitcraft.domain.identity;

import com.fitcraft.domain.shared.BusinessException;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 用户账号聚合根：以微信 openid 识别用户，首次登录自动注册.
 *
 * <p>新建账号必须走 {@link #register}；{@code builder()} 只供仓储从持久化数据重建聚合.
 *
 * @author wbh.
 * @since 2026/12/15 04:44:49.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class UserAccount {

  /** 账号主键，未持久化时为 null. */
  private final Long id;

  /** 小程序 openid，与账号一对一. */
  private final String openId;

  /** 开放平台 unionid，未绑定时为 null；后续登录拿到时补齐. */
  private String unionId;

  /** 账号状态. */
  private AccountStatus status;

  /** 最近一次登录时间. */
  private Instant lastLoginAt;

  /**
   * 以微信身份注册新账号，注册即视为完成一次登录.
   *
   * @param identity 微信身份.
   * @param now 当前时间.
   * @return 未持久化的新账号.
   */
  public static UserAccount register(WeChatIdentity identity, Instant now) {
    return new UserAccount(null, identity.openId(), identity.unionId(), AccountStatus.ACTIVE, now);
  }

  /**
   * 记录一次登录：校验账号可用，刷新登录时间，并补齐此前缺失的 unionid.
   *
   * @param identity 本次登录换取的微信身份.
   * @param now 当前时间.
   * @throws BusinessException 账号已停用时.
   */
  public void recordLogin(WeChatIdentity identity, Instant now) {
    if (status == AccountStatus.DISABLED) {
      throw new BusinessException(IdentityErrorCode.ACCOUNT_DISABLED);
    }
    if (unionId == null) {
      unionId = identity.unionId();
    }
    lastLoginAt = now;
  }
}
