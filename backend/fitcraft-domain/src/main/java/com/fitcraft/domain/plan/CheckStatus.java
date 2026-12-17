package com.fitcraft.domain.plan;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 方案安全把关的总体结论.
 *
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
@Getter
@AllArgsConstructor
public enum CheckStatus {
  /** 全部通过. */
  SAFE("安全把关通过"),
  /** 只有黄色提醒，可以启用. */
  WARN("风险提示"),
  /** 存在红色拦截项，不允许启用. */
  BLOCKED("把关拦截");

  /** 页面展示名称. */
  private final String label;
}
