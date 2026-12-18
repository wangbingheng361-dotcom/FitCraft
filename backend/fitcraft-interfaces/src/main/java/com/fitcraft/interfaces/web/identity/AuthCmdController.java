package com.fitcraft.interfaces.web.identity;

import com.fitcraft.application.identity.AuthAppService;
import com.fitcraft.application.identity.LoginVo;
import com.fitcraft.application.identity.WeChatLoginCmd;
import com.fitcraft.interfaces.web.auth.BearerTokens;
import com.fitcraft.interfaces.web.auth.PublicApi;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证写接口：微信登录与退出登录.
 *
 * @author wbh.
 * @since 2026/12/15 06:41:50.
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthCmdController {

  /** 认证用例. */
  private final AuthAppService authAppService;

  /**
   * 微信小程序登录，首次登录自动注册.
   *
   * @param cmd 登录入参.
   * @return 会话令牌与用户信息.
   */
  @PublicApi
  @Operation(summary = "微信登录")
  @PostMapping("/wechat-login")
  public Result<LoginVo> loginByWeChat(@Valid @RequestBody WeChatLoginCmd cmd) {
    return Result.success(authAppService.loginByWeChat(cmd));
  }

  /**
   * 退出登录，吊销当前令牌.
   *
   * @param request 当前请求，用于读取令牌.
   * @return 成功响应.
   */
  @Operation(summary = "退出登录")
  @PostMapping("/logout")
  public Result<Void> logout(HttpServletRequest request) {
    BearerTokens.extract(request).ifPresent(authAppService::logout);
    return Result.success();
  }
}
