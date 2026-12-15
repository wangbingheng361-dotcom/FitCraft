package com.fitcraft.interfaces.web.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fitcraft.application.identity.AuthAppService;
import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.CommonErrorCode;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.method.HandlerMethod;

/**
 * {@link AuthInterceptor} 鉴权边界测试.
 *
 * @author wbh.
 * @since 2026/12/15 06:46:13.
 */
@ExtendWith(MockitoExtension.class)
class AuthInterceptorTest {

  /** 认证用例. */
  @Mock private AuthAppService authAppService;

  /** 被测拦截器. */
  private AuthInterceptor interceptor;

  /** 当前请求. */
  private MockHttpServletRequest request;

  /** 组装被测拦截器与空请求. */
  @BeforeEach
  void setUp() {
    interceptor = new AuthInterceptor(authAppService);
    request = new MockHttpServletRequest();
  }

  /** 公开接口不校验令牌. */
  @Test
  void preHandle_publicApi_passesWithoutToken() {
    boolean passed =
        interceptor.preHandle(request, new MockHttpServletResponse(), handler("publicEndpoint"));

    assertThat(passed).isTrue();
    verifyNoInteractions(authAppService);
  }

  /** 受保护接口缺少令牌时返回 UNAUTHORIZED. */
  @Test
  void preHandle_missingToken_throwsUnauthorized() {
    HandlerMethod handler = handler("protectedEndpoint");

    assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), handler))
        .isInstanceOf(BusinessException.class)
        .extracting(e -> ((BusinessException) e).getErrorCode())
        .isEqualTo(CommonErrorCode.UNAUTHORIZED);
  }

  /** 令牌已过期时返回 UNAUTHORIZED. */
  @Test
  void preHandle_expiredToken_throwsUnauthorized() {
    request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer expired");
    when(authAppService.resolveUserId("expired")).thenReturn(Optional.empty());
    HandlerMethod handler = handler("protectedEndpoint");

    assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), handler))
        .isInstanceOf(BusinessException.class);
  }

  /** 有效令牌放行并把用户 id 写入请求属性. */
  @Test
  void preHandle_validToken_setsCurrentUser() {
    request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-1");
    when(authAppService.resolveUserId("token-1")).thenReturn(Optional.of(42L));

    boolean passed =
        interceptor.preHandle(request, new MockHttpServletResponse(), handler("protectedEndpoint"));

    assertThat(passed).isTrue();
    assertThat(request.getAttribute(CurrentUser.REQUEST_ATTRIBUTE)).isEqualTo(42L);
  }

  /** 非 Bearer 方案的请求头视为没有令牌. */
  @Test
  void extract_basicScheme_returnsEmpty() {
    request.addHeader(HttpHeaders.AUTHORIZATION, "Basic dXNlcjpwYXNz");

    assertThat(BearerTokens.extract(request)).isEmpty();
  }

  /**
   * 取测试控制器上的处理方法.
   *
   * @param methodName 方法名.
   * @return 处理方法.
   */
  private static HandlerMethod handler(String methodName) {
    Method method = ReflectionUtils.findMethod(SampleController.class, methodName);
    return new HandlerMethod(new SampleController(), Objects.requireNonNull(method));
  }

  /**
   * 测试用控制器：一个公开接口、一个受保护接口.
   *
   * @author wbh.
   * @since 2026/12/15 06:46:13.
   */
  static class SampleController {

    /** 公开接口. */
    @PublicApi
    public void publicEndpoint() {
      // 只用于提供方法签名，测试不会调用
    }

    /** 受保护接口. */
    public void protectedEndpoint() {
      // 只用于提供方法签名，测试不会调用
    }
  }
}
