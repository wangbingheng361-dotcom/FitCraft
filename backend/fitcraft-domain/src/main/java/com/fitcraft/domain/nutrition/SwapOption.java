package com.fitcraft.domain.nutrition;

import java.util.Objects;

/**
 * 一个等值换菜候选.
 *
 * @param food 候选食材.
 * @param grams 换算后的克重，单位 g.
 * @param nutrition 换算后克重的营养.
 * @param kcalDiff 与原食材的热量差，单位 kcal，正数表示更高.
 * @author wbh.
 * @since 2026/12/17 02:30:00.
 */
public record SwapOption(Food food, int grams, NutritionFacts nutrition, int kcalDiff) {

  /** 校验食材与营养必填. */
  public SwapOption {
    Objects.requireNonNull(food, "food");
    Objects.requireNonNull(nutrition, "nutrition");
  }

  /**
   * 按换算后的克重生成份量描述，如 约1.5拳.
   *
   * @return 份量描述.
   */
  public String handPortion() {
    return food.describePortion(grams);
  }
}
