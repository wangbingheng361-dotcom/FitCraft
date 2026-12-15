package com.fitcraft.config;

import com.fitcraft.domain.body.MetabolismCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 领域服务装配：领域层不依赖 Spring，无状态领域服务在这里注册为单例 Bean.
 *
 * @author wbh.
 * @since 2026/12/15 06:52:37.
 */
@Configuration(proxyBeanMethods = false)
public class DomainServiceConfig {

  /**
   * 注册基础代谢计算领域服务.
   *
   * @return 基础代谢计算器.
   */
  @Bean
  public MetabolismCalculator metabolismCalculator() {
    return new MetabolismCalculator();
  }
}
