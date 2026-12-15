package com.fitcraft.domain.identity;

import java.util.Objects;

/**
 * 微信侧身份标识：openid 在本小程序内唯一，unionid 仅在绑定开放平台后返回.
 *
 * @param openId 小程序 openid，必填.
 * @param unionId 开放平台 unionid，可能为 null.
 * @author wbh.
 * @since 2026/12/15 04:44:49.
 */
public record WeChatIdentity(String openId, String unionId) {

  /** 校验 openid 非空. */
  public WeChatIdentity {
    Objects.requireNonNull(openId, "openId");
  }
}
