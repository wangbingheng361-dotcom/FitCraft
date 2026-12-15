package com.fitcraft.application.identity;

import com.fitcraft.domain.identity.WeChatIdentity;
import com.fitcraft.domain.shared.BusinessException;

/**
 * 微信登录出站端口：用小程序 wx.login 拿到的 code 换取用户身份.
 *
 * <p>生产实现调用 jscode2session；本地开发用桩实现，由配置 {@code fitcraft.wechat.stub-enabled} 切换.
 *
 * @author wbh.
 * @since 2026/12/15 05:31:18.
 */
public interface WeChatAuthGateway {

  /**
   * 用登录 code 换取微信身份；code 只能使用一次，5 分钟内有效.
   *
   * @param code 小程序 wx.login 返回的临时登录凭证.
   * @return 微信身份.
   * @throws BusinessException code 无效或微信接口返回错误时，错误码为 WECHAT_LOGIN_FAILED.
   */
  WeChatIdentity exchangeCode(String code);
}
