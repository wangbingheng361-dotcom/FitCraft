package com.fitcraft.domain.body;

import java.math.BigDecimal;
import java.util.Arrays;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * BMI 分级（中国成人口径），按上限从小到大排列.
 *
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
@Getter
@AllArgsConstructor
public enum BmiLevel {
  /** BMI &lt; 18.5：偏瘦，系统禁止开启减脂. */
  UNDERWEIGHT("偏瘦", new BigDecimal("18.5")),
  /** 18.5 ≤ BMI &lt; 24：标准. */
  NORMAL("标准", new BigDecimal("24.0")),
  /** 24 ≤ BMI &lt; 28：轻度超重. */
  OVERWEIGHT("轻度超重", new BigDecimal("28.0")),
  /** BMI ≥ 28：大基数，训练需规避高冲击. */
  OBESE("大基数", null);

  /** 页面展示名称. */
  private final String label;

  /** 本级别的 BMI 上限（不含），最高一级为 null. */
  private final BigDecimal upperBoundExclusive;

  /**
   * 返回 BMI 所属的级别.
   *
   * @param bmi 体质指数.
   * @return 所属级别.
   */
  public static BmiLevel of(BigDecimal bmi) {
    return Arrays.stream(values())
        .filter(level ->
            level.upperBoundExclusive == null || bmi.compareTo(level.upperBoundExclusive) < 0)
        .findFirst()
        .orElse(OBESE);
  }
}
