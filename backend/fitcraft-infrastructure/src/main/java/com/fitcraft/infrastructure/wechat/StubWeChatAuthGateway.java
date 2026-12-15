package com.fitcraft.infrastructure.wechat;

import com.fitcraft.application.identity.WeChatAuthGateway;
import com.fitcraft.domain.identity.WeChatIdentity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 本地开发用的微信登录桩：不访问微信，按 code 派生固定 openid，便于 H5 预览与联调.
 *
 * <p>同一个 code 始终对应同一个用户。必须同时满足 dev profile 与 stub-enabled=true 才会装配； 非 dev 环境误开 stub-enabled
 * 时两个实现都不装配，启动直接失败，而不是放开任意登录.
 *
 * @author wbh.
 * @since 2026/12/15 06:13:27.
 */
@Slf4j
@Component
@Profile("dev")
@ConditionalOnProperty(prefix = "fitcraft.wechat", name = "stub-enabled", havingValue = "true")
public class StubWeChatAuthGateway implements WeChatAuthGateway {

  /** 桩 openid 前缀，便于在数据库中识别测试账号. */
  private static final String STUB_OPENID_PREFIX = "stub_";

  /** 启动时提示桩已启用，避免误带到非开发环境. */
  public StubWeChatAuthGateway() {
    log.warn("微信登录桩已启用（fitcraft.wechat.stub-enabled=true），仅限本地开发使用");
  }

  /**
   * 按 code 派生 openid.
   *
   * @param code 任意非空字符串，前端 H5 环境传固定的开发 code.
   * @return 派生的微信身份，没有 unionid.
   */
  @Override
  public WeChatIdentity exchangeCode(String code) {
    return new WeChatIdentity(STUB_OPENID_PREFIX + code, null);
  }
}
