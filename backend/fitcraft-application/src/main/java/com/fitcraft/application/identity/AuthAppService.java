package com.fitcraft.application.identity;

import com.fitcraft.domain.identity.UserAccount;
import com.fitcraft.domain.identity.UserAccountRepository;
import com.fitcraft.domain.identity.WeChatIdentity;
import com.fitcraft.domain.shared.BusinessException;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 认证用例：微信登录（首次自动注册）、令牌解析与退出登录.
 *
 * <p>登录不开启数据库事务：微信接口是远程调用，不能占着连接等待；账号写入只有一条语句.
 *
 * @author wbh.
 * @since 2026/12/15 05:31:18.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthAppService {

  /** 微信登录端口，用 code 换取 openid. */
  private final WeChatAuthGateway weChatAuthGateway;

  /** 用户账号仓储. */
  private final UserAccountRepository userAccountRepository;

  /** 会话存储，签发与解析令牌. */
  private final SessionStore sessionStore;

  /** 系统时钟，测试时注入固定时钟. */
  private final Clock clock;

  /**
   * 微信登录：openid 已存在则记录登录，否则注册新账号，然后签发会话.
   *
   * @param cmd 登录入参.
   * @return 登录结果.
   * @throws BusinessException code 无效或账号已停用时.
   */
  public LoginVo loginByWeChat(WeChatLoginCmd cmd) {
    WeChatIdentity identity = weChatAuthGateway.exchangeCode(cmd.getCode());
    Instant now = clock.instant();
    Optional<UserAccount> existing = userAccountRepository.findByOpenId(identity.openId());
    UserAccount account = existing.orElseGet(() -> UserAccount.register(identity, now));
    existing.ifPresent(found -> found.recordLogin(identity, now));
    UserAccount saved = userAccountRepository.save(account);
    SessionTicket ticket = sessionStore.create(saved.getId());
    log.info("微信登录成功, userId={}, newUser={}", saved.getId(), existing.isEmpty());
    return new LoginVo(
        ticket.token(), ticket.expiresInSeconds(), saved.getId(), existing.isEmpty());
  }

  /**
   * 解析令牌对应的用户，供接口层鉴权拦截使用.
   *
   * @param token 会话令牌.
   * @return 用户 id；令牌无效或过期时为空.
   */
  public Optional<Long> resolveUserId(String token) {
    return sessionStore.findUserId(token);
  }

  /**
   * 退出登录，吊销当前令牌.
   *
   * @param token 会话令牌.
   */
  public void logout(String token) {
    sessionStore.revoke(token);
  }
}
