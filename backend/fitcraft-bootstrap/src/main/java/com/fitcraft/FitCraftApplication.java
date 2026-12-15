package com.fitcraft;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 轻塑 FitCraft 后端启动入口；只扫描 com.fitcraft 包.
 *
 * @author wbh.
 * @since 2026/12/15 06:52:37.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class FitCraftApplication {

  /**
   * 启动应用.
   *
   * @param args 命令行参数.
   */
  public static void main(String[] args) {
    SpringApplication.run(FitCraftApplication.class, args);
  }
}
