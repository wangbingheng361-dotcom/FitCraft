package com.fitcraft.domain.body;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 日常活动水平，对应 TDEE = BMR × 活动系数 中的系数.
 *
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
@Getter
@AllArgsConstructor
public enum ActivityLevel {
  /** 久坐，几乎不运动. */
  SEDENTARY("久坐", new BigDecimal("1.2")),
  /** 轻度活动，每周 1–3 次运动. */
  LIGHT("轻度", new BigDecimal("1.375")),
  /** 中度活动，每周 3–5 次运动. */
  MODERATE("中度", new BigDecimal("1.55")),
  /** 高频活动，每周 6–7 次运动. */
  ACTIVE("高频", new BigDecimal("1.725"));

  /** 页面展示名称. */
  private final String label;

  /** TDEE 活动系数. */
  private final BigDecimal factor;
}
