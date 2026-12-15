package com.fitcraft.infrastructure.wechat;

import com.fitcraft.application.identity.WeChatAuthGateway;
import com.fitcraft.domain.identity.IdentityErrorCode;
import com.fitcraft.domain.identity.WeChatIdentity;
import com.fitcraft.domain.shared.BusinessException;
import java.net.http.HttpClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/**
 * 调用微信 jscode2session 接口的生产实现.
 *
 * <p>微信该接口返回 {@code text/plain} 的 JSON，因此先取字符串再用 JsonMapper 解析.
 *
 * @author wbh.
 * @since 2026/12/15 06:13:27.
 */
@Slf4j
@Component
@ConditionalOnProperty(
    prefix = "fitcraft.wechat",
    name = "stub-enabled",
    havingValue = "false",
    matchIfMissing = true)
public class WeChatMiniProgramClient implements WeChatAuthGateway {

  /** jscode2session 接口路径. */
  private static final String CODE2SESSION_PATH =
      "/sns/jscode2session?appid={appId}&secret={secret}&js_code={code}"
          + "&grant_type=authorization_code";

  /** 微信配置. */
  private final WeChatProperties properties;

  /** 访问微信接口的 HTTP 客户端. */
  private final RestClient restClient;

  /** JSON 解析器. */
  private final JsonMapper jsonMapper;

  /**
   * 按配置的地址与超时构造客户端.
   *
   * @param properties 微信配置.
   * @param restClientBuilder Spring Boot 预配置的 RestClient 构建器.
   * @param jsonMapper JSON 解析器.
   */
  public WeChatMiniProgramClient(
      WeChatProperties properties, RestClient.Builder restClientBuilder, JsonMapper jsonMapper) {
    this.properties = properties;
    this.jsonMapper = jsonMapper;
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.timeout()).build();
    JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
    requestFactory.setReadTimeout(properties.timeout());
    this.restClient =
        restClientBuilder.baseUrl(properties.baseUrl()).requestFactory(requestFactory).build();
  }

  /**
   * 用登录 code 换取微信身份.
   *
   * @param code 小程序 wx.login 返回的临时登录凭证.
   * @return 微信身份.
   * @throws BusinessException 微信返回错误码或缺少 openid 时.
   */
  @Override
  public WeChatIdentity exchangeCode(String code) {
    String body =
        restClient
            .get()
            .uri(CODE2SESSION_PATH, properties.appId(), properties.appSecret(), code)
            .retrieve()
            .body(String.class);
    Code2SessionResponse response = jsonMapper.readValue(body, Code2SessionResponse.class);
    if (!response.isSuccess()) {
      log.warn("微信 code 换取会话失败, errcode={}, errmsg={}", response.errCode(), response.errMsg());
      throw new BusinessException(IdentityErrorCode.WECHAT_LOGIN_FAILED);
    }
    return new WeChatIdentity(response.openId(), response.unionId());
  }
}
