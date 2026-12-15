package com.fitcraft.interfaces.web.auth;

import com.fitcraft.application.identity.AuthAppService;
import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.CommonErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 鉴权拦截器：除 {@link PublicApi} 标记的接口外，要求请求携带有效会话令牌.
 *
 * <p>当前用户 id 写入请求属性而不是 ThreadLocal，请求结束即随请求对象回收，无串号风险.
 *
 * @author wbh.
 * @since 2026/12/15 06:33:05.
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

  /** 认证用例，解析令牌对应的用户. */
  private final AuthAppService authAppService;

  /**
   * 校验令牌并写入当前用户 id.
   *
   * @param request 当前请求.
   * @param response 当前响应.
   * @param handler 目标处理器.
   * @return 校验通过返回 true.
   * @throws BusinessException 令牌缺失或失效时，错误码为 UNAUTHORIZED.
   */
  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    if (!(handler instanceof HandlerMethod method) || isPublic(method)) {
      return true;
    }
    Long userId =
        BearerTokens.extract(request)
            .flatMap(authAppService::resolveUserId)
            .orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED));
    request.setAttribute(CurrentUser.REQUEST_ATTRIBUTE, userId);
    return true;
  }

  /**
   * 判断接口是否公开（方法或所在控制器带有 {@link PublicApi}）.
   *
   * @param method 目标处理方法.
   * @return 公开接口返回 true.
   */
  private static boolean isPublic(HandlerMethod method) {
    return method.hasMethodAnnotation(PublicApi.class)
        || method.getBeanType().isAnnotationPresent(PublicApi.class);
  }
}
