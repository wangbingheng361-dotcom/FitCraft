package com.fitcraft.interfaces.web.shared;

import com.fitcraft.interfaces.web.auth.AuthInterceptor;
import com.fitcraft.interfaces.web.auth.CurrentUserArgumentResolver;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 装配：注册鉴权拦截器与当前用户参数解析器.
 *
 * @author wbh.
 * @since 2026/12/15 06:33:05.
 */
@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

  /** 业务接口统一前缀. */
  private static final String API_PATTERN = "/api/**";

  /** 鉴权拦截器. */
  private final AuthInterceptor authInterceptor;

  /**
   * 对全部业务接口启用鉴权拦截.
   *
   * @param registry 拦截器注册表.
   */
  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(authInterceptor).addPathPatterns(API_PATTERN);
  }

  /**
   * 注册当前用户参数解析器.
   *
   * @param resolvers 参数解析器列表.
   */
  @Override
  public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
    resolvers.add(new CurrentUserArgumentResolver());
  }
}
