package com.fitcraft.domain.plan;

import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.NutritionFacts;
import java.util.Objects;

/**
 * 餐单里的一份食材及其营养.
 *
 * @param food 食材.
 * @param grams 克重，单位 g.
 * @param nutrition 该克重的营养成分.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record PlannedItem(Food food, int grams, NutritionFacts nutrition) {

  /** 校验食材与营养必填. */
  public PlannedItem {
    Objects.requireNonNull(food, "food");
    Objects.requireNonNull(nutrition, "nutrition");
  }

  /**
   * 按克重计算营养.
   *
   * @param food 食材.
   * @param grams 克重，单位 g.
   * @return 餐单食材.
   */
  public static PlannedItem of(Food food, int grams) {
    return new PlannedItem(food, grams, food.nutritionFor(grams));
  }
}
