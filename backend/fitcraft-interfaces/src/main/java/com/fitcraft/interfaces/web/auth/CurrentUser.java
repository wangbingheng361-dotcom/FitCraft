package com.fitcraft.interfaces.web.auth;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记控制器方法参数为当前登录用户 id（{@code Long}），由鉴权拦截器解析令牌后注入.
 *
 * <p>用户 id 只能来自令牌，禁止从请求体或查询参数读取，防止越权访问他人数据.
 *
 * @author wbh.
 * @since 2026/12/15 06:33:05.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface CurrentUser {

  /** 拦截器写入当前用户 id 的请求属性名. */
  String REQUEST_ATTRIBUTE = "fitcraft.currentUserId";
}
