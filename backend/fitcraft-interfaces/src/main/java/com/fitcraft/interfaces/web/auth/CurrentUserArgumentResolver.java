package com.fitcraft.interfaces.web.auth;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.CommonErrorCode;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * 为 {@link CurrentUser} 标记的 {@code Long} 参数注入当前用户 id.
 *
 * @author wbh.
 * @since 2026/12/15 06:33:05.
 */
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

  /**
   * 判断参数是否由本解析器处理.
   *
   * @param parameter 方法参数.
   * @return 带 {@link CurrentUser} 且类型为 Long 时返回 true.
   */
  @Override
  public boolean supportsParameter(MethodParameter parameter) {
    return parameter.hasParameterAnnotation(CurrentUser.class)
        && Long.class.equals(parameter.getParameterType());
  }

  /**
   * 读取拦截器写入的当前用户 id.
   *
   * @param parameter 方法参数.
   * @param mavContainer 模型容器.
   * @param webRequest 当前请求.
   * @param binderFactory 数据绑定工厂.
   * @return 当前用户 id.
   * @throws BusinessException 公开接口误用本注解、拿不到用户 id 时.
   */
  @Override
  public Object resolveArgument(
      MethodParameter parameter,
      ModelAndViewContainer mavContainer,
      NativeWebRequest webRequest,
      WebDataBinderFactory binderFactory) {
    Object userId =
        webRequest.getAttribute(CurrentUser.REQUEST_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
    if (userId == null) {
      throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
    }
    return userId;
  }
}
