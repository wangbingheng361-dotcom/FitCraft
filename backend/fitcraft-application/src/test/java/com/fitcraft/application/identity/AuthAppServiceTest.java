package com.fitcraft.application.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitcraft.domain.identity.AccountStatus;
import com.fitcraft.domain.identity.IdentityErrorCode;
import com.fitcraft.domain.identity.UserAccount;
import com.fitcraft.domain.identity.UserAccountRepository;
import com.fitcraft.domain.identity.WeChatIdentity;
import com.fitcraft.domain.shared.BusinessException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link AuthAppService} 登录用例测试.
 *
 * @author wbh.
 * @since 2026/12/15 05:49:37.
 */
@ExtendWith(MockitoExtension.class)
class AuthAppServiceTest {

  /** 固定的当前时间. */
  private static final Instant NOW = Instant.parse("2026-12-05T01:00:00Z");

  /** 测试用微信身份. */
  private static final WeChatIdentity IDENTITY = new WeChatIdentity("openid-1", "unionid-1");

  /** 微信登录端口. */
  @Mock private WeChatAuthGateway weChatAuthGateway;

  /** 用户账号仓储. */
  @Mock private UserAccountRepository userAccountRepository;

  /** 会话存储. */
  @Mock private SessionStore sessionStore;

  /** 被测服务. */
  private AuthAppService authAppService;

  /** 组装被测服务并固定时钟. */
  @BeforeEach
  void setUp() {
    authAppService =
        new AuthAppService(
            weChatAuthGateway,
            userAccountRepository,
            sessionStore,
            Clock.fixed(NOW, ZoneOffset.UTC));
    when(weChatAuthGateway.exchangeCode("code-1")).thenReturn(IDENTITY);
  }

  /** openid 首次出现时注册新账号并签发会话. */
  @Test
  void loginByWeChat_firstLogin_registersAndIssuesSession() {
    when(userAccountRepository.findByOpenId("openid-1")).thenReturn(Optional.empty());
    when(userAccountRepository.save(any())).thenReturn(account(10L, AccountStatus.ACTIVE));
    when(sessionStore.create(10L)).thenReturn(new SessionTicket("token-1", 604800L));

    LoginVo result = authAppService.loginByWeChat(new WeChatLoginCmd("code-1"));

    assertThat(result.newUser()).isTrue();
    assertThat(result.userId()).isEqualTo(10L);
    assertThat(result.token()).isEqualTo("token-1");
    ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
    verify(userAccountRepository).save(saved.capture());
    assertThat(saved.getValue().getId()).isNull();
    assertThat(saved.getValue().getLastLoginAt()).isEqualTo(NOW);
  }

  /** 老用户登录刷新登录时间，不重复注册. */
  @Test
  void loginByWeChat_existingUser_recordsLogin() {
    UserAccount existing = account(10L, AccountStatus.ACTIVE);
    when(userAccountRepository.findByOpenId("openid-1")).thenReturn(Optional.of(existing));
    when(userAccountRepository.save(existing)).thenReturn(existing);
    when(sessionStore.create(10L)).thenReturn(new SessionTicket("token-2", 604800L));

    LoginVo result = authAppService.loginByWeChat(new WeChatLoginCmd("code-1"));

    assertThat(result.newUser()).isFalse();
    assertThat(existing.getLastLoginAt()).isEqualTo(NOW);
    assertThat(existing.getUnionId()).isEqualTo("unionid-1");
  }

  /** 停用账号拒绝登录，且不签发会话. */
  @Test
  void loginByWeChat_disabledAccount_throwsAndIssuesNoSession() {
    when(userAccountRepository.findByOpenId("openid-1"))
        .thenReturn(Optional.of(account(10L, AccountStatus.DISABLED)));

    assertThatThrownBy(() -> authAppService.loginByWeChat(new WeChatLoginCmd("code-1")))
        .isInstanceOf(BusinessException.class)
        .extracting(e -> ((BusinessException) e).getErrorCode())
        .isEqualTo(IdentityErrorCode.ACCOUNT_DISABLED);
    verify(sessionStore, never()).create(anyLong());
  }

  /**
   * 构造已持久化、尚未绑定 unionid 的账号.
   *
   * @param id 账号主键.
   * @param status 账号状态.
   * @return 账号.
   */
  private static UserAccount account(Long id, AccountStatus status) {
    return UserAccount.builder().id(id).openId("openid-1").status(status).build();
  }
}
