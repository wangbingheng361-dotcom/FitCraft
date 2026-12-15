package com.fitcraft.domain.identity;

import com.fitcraft.domain.shared.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户与认证上下文的错误码，号段 2xxx.
 *
 * @author wbh.
 * @since 2026/12/15 04:44:49.
 */
@Getter
@AllArgsConstructor
public enum IdentityErrorCode implements ErrorCode {
  /** 微信 code 换取会话失败（code 无效、过期或微信接口异常）. */
  WECHAT_LOGIN_FAILED(2001, "微信登录失败，请重新进入小程序"),
  /** 账号已被停用，禁止登录. */
  ACCOUNT_DISABLED(2002, "账号已停用");

  /** 对外错误码. */
  private final int code;

  /** 默认提示语. */
  private final String defaultMessage;
}
