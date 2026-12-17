package com.fitcraft.domain.nutrition;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * 三大营养素含量，单位 g，保留 1 位小数.
 *
 * @param proteinG 蛋白质.
 * @param carbsG 碳水化合物.
 * @param fatG 脂肪.
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
public record Macronutrients(BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {

  /** 克数类营养素的精度. */
  static final int GRAM_SCALE = 1;

  /** 校验三项必填. */
  public Macronutrients {
    Objects.requireNonNull(proteinG, "proteinG");
    Objects.requireNonNull(carbsG, "carbsG");
    Objects.requireNonNull(fatG, "fatG");
  }

  /**
   * 合计多份营养素；没有任何一份时为全零.
   *
   * @param parts 各份营养素.
   * @return 合计.
   */
  public static Macronutrients sum(List<Macronutrients> parts) {
    return new Macronutrients(
        parts.stream().map(Macronutrients::proteinG).reduce(BigDecimal.ZERO, BigDecimal::add),
        parts.stream().map(Macronutrients::carbsG).reduce(BigDecimal.ZERO, BigDecimal::add),
        parts.stream().map(Macronutrients::fatG).reduce(BigDecimal.ZERO, BigDecimal::add));
  }

  /**
   * 按比例缩放，用于由每 100g 含量换算单份含量.
   *
   * @param ratio 缩放比例，如 150g 对应 1.5.
   * @return 缩放后的营养素.
   */
  public Macronutrients scale(BigDecimal ratio) {
    return new Macronutrients(
        scaleGrams(proteinG, ratio), scaleGrams(carbsG, ratio), scaleGrams(fatG, ratio));
  }

  /**
   * 按比例缩放克数并保留 1 位小数.
   *
   * @param grams 原克数.
   * @param ratio 缩放比例.
   * @return 缩放后的克数.
   */
  static BigDecimal scaleGrams(BigDecimal grams, BigDecimal ratio) {
    return grams.multiply(ratio).setScale(GRAM_SCALE, RoundingMode.HALF_UP);
  }
}
