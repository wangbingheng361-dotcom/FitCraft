package com.fitcraft.bootstrap.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 系统时钟装配：业务时区固定为北京时间，代码中取当前时间一律通过注入的 {@link Clock}.
 *
 * @author wbh.
 * @since 2026/12/15 06:52:37.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

  /** 业务时区：用户的“今天”、周计划的周一到周日都按北京时间划分. */
  private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

  /**
   * 注册业务时区的系统时钟.
   *
   * @return 系统时钟.
   */
  @Bean
  public Clock clock() {
    return Clock.system(BUSINESS_ZONE);
  }
}
