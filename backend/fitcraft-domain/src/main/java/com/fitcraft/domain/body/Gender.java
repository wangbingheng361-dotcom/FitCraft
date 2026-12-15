package com.fitcraft.domain.body;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 生理性别：决定基础代谢公式常数、最低安全热量与腰臀比风险阈值.
 *
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
@Getter
@AllArgsConstructor
public enum Gender {
  /** 男性. */
  MALE("男", 5, 1500, new BigDecimal("0.90")),
  /** 女性. */
  FEMALE("女", -161, 1200, new BigDecimal("0.85"));

  /** 页面展示名称. */
  private final String label;

  /** Mifflin-St Jeor 公式的性别常数项，单位 kcal. */
  private final int bmrConstant;

  /** 每日摄入的绝对底线，单位 kcal；低于它即使高于 BMR 也视为节食过度. */
  private final int absoluteMinKcal;

  /** 腰臀比达到或超过该值视为腹型肥胖风险偏高（WHO 口径）. */
  private final BigDecimal waistHipRiskThreshold;
}
