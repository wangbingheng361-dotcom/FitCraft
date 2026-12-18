package com.fitcraft.domain.nutrition;

import com.fitcraft.domain.shared.BusinessException;
import java.util.Objects;

/**
 * 一餐里的一份食材及其营养：方案推荐餐单与用户饮食记录共用.
 *
 * @param food 食材.
 * @param grams 克重，单位 g.
 * @param nutrition 该克重的营养成分.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record MealItem(Food food, int grams, NutritionFacts nutrition) {

  /** 单份克重下限，单位 g. */
  public static final int MIN_GRAMS = 10;

  /** 单份克重上限，单位 g. */
  public static final int MAX_GRAMS = 1000;

  /**
   * 校验食材与营养必填、克重在合理范围内.
   *
   * @throws BusinessException 克重超出范围时，错误码为 MEAL_OUT_OF_RANGE.
   */
  public MealItem {
    Objects.requireNonNull(food, "food");
    Objects.requireNonNull(nutrition, "nutrition");
    if (grams < MIN_GRAMS || grams > MAX_GRAMS) {
      throw new BusinessException(
          NutritionErrorCode.MEAL_OUT_OF_RANGE,
          food.getName() + "的克重须在 " + MIN_GRAMS + "~" + MAX_GRAMS + "g 之间，当前为 " + grams + "g");
    }
  }

  /**
   * 按克重计算营养.
   *
   * @param food 食材.
   * @param grams 克重，单位 g.
   * @return 餐单食材.
   */
  public static MealItem of(Food food, int grams) {
    return new MealItem(food, grams, food.nutritionFor(grams));
  }

  /**
   * 按克重生成份量描述，如 2个、约1.5拳.
   *
   * @return 份量描述.
   */
  public String handPortion() {
    return food.describePortion(grams);
  }

  /**
   * 判断是否为高 GI 食材.
   *
   * @return 高 GI 时返回 true.
   */
  public boolean isHighGi() {
    return food.getGlycemicIndex() == GlycemicIndex.HIGH;
  }
}
