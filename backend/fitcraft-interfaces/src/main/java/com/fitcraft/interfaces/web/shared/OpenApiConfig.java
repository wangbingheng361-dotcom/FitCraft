package com.fitcraft.interfaces.web.shared;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 文档：声明 Bearer 令牌认证，Swagger UI 地址为 /swagger-ui.html.
 *
 * @author wbh.
 * @since 2026/12/15 06:33:05.
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

  /** 安全方案名称. */
  private static final String BEARER_SCHEME = "bearerAuth";

  /**
   * 构建 OpenAPI 文档元数据.
   *
   * @return OpenAPI 文档定义.
   */
  @Bean
  public OpenAPI fitCraftOpenApi() {
    return new OpenAPI()
        .info(new Info().title("轻塑 FitCraft API").version("v1").description("练 + 吃一体化减脂小程序后端"))
        .components(
            new Components()
                .addSecuritySchemes(
                    BEARER_SCHEME,
                    new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")))
        .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
  }
}
