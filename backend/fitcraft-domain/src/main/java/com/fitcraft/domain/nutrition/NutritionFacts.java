package com.fitcraft.domain.nutrition;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * 营养成分：食材库中按每 100g 记录，计算单份时按克重等比换算.
 *
 * @param energyKcal 能量，单位 kcal.
 * @param macros 三大营养素.
 * @param fiberG 膳食纤维，单位 g.
 * @param sodiumMg 钠，单位 mg.
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
public record NutritionFacts(
    int energyKcal, Macronutrients macros, BigDecimal fiberG, int sodiumMg) {

  /** 食材库营养成分的基准克重. */
  private static final BigDecimal BASE_GRAMS = BigDecimal.valueOf(100);

  /** 克重换算比例的中间精度. */
  private static final int RATIO_SCALE = 4;

  /** 校验营养素与膳食纤维必填. */
  public NutritionFacts {
    Objects.requireNonNull(macros, "macros");
    Objects.requireNonNull(fiberG, "fiberG");
  }

  /**
   * 合计多份营养成分；没有任何一份时为全零.
   *
   * @param parts 各份营养成分.
   * @return 合计.
   */
  public static NutritionFacts sum(List<NutritionFacts> parts) {
    return new NutritionFacts(
        parts.stream().mapToInt(NutritionFacts::energyKcal).sum(),
        Macronutrients.sum(parts.stream().map(NutritionFacts::macros).toList()),
        parts.stream().map(NutritionFacts::fiberG).reduce(BigDecimal.ZERO, BigDecimal::add),
        parts.stream().mapToInt(NutritionFacts::sodiumMg).sum());
  }

  /**
   * 把每 100g 的营养成分换算为指定克重的含量.
   *
   * @param grams 实际克重.
   * @return 该克重对应的营养成分.
   */
  public NutritionFacts forGrams(int grams) {
    BigDecimal ratio =
        BigDecimal.valueOf(grams).divide(BASE_GRAMS, RATIO_SCALE, RoundingMode.HALF_UP);
    return new NutritionFacts(
        scaleToInt(energyKcal, ratio),
        macros.scale(ratio),
        Macronutrients.scaleGrams(fiberG, ratio),
        scaleToInt(sodiumMg, ratio));
  }

  /**
   * 按比例缩放整数值并四舍五入.
   *
   * @param value 原值.
   * @param ratio 缩放比例.
   * @return 缩放后的整数.
   */
  private static int scaleToInt(int value, BigDecimal ratio) {
    return BigDecimal.valueOf(value)
        .multiply(ratio)
        .setScale(0, RoundingMode.HALF_UP)
        .intValueExact();
  }
}
