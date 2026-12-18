package com.fitcraft.domain.nutrition;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * 等值换菜领域服务，克重口径与原型 {@code engine.js#findSmartSwaps} 一致.
 *
 * <p>候选：同一换菜分组或同一大类、且不是放纵食物，同分组的排在前面，同组内按食材库顺序，取前 6 个. 原型直接按食材库顺序取，
 * 食材库扩充后会出现饮品换成套餐、套餐换成饮品，因此改为同分组优先. 克重：蛋白质类按蛋白等值换算（候选每 100g 蛋白超过 3g 时），其余按热量等值换算；结果按 10g 取整并限制在
 * 20~350g. 无状态纯计算，由启动模块注册为单例 Bean.
 *
 * @author wbh.
 * @since 2026/12/17 02:30:00.
 */
public final class SmartSwapFinder {

  /** 最多返回的候选数. */
  private static final int MAX_OPTIONS = 6;

  /** 按蛋白等值换算时，候选每 100g 蛋白须超过的克数. */
  private static final BigDecimal MIN_PROTEIN_PER_100G = BigDecimal.valueOf(3);

  /** 按热量换算时候选每 100g 热量的下限，避免零卡饮品换出极大克重. */
  private static final int MIN_KCAL_PER_100G = 20;

  /** 克重取整步长，单位 g. */
  private static final BigDecimal GRAM_STEP = BigDecimal.TEN;

  /** 换算后克重下限，单位 g. */
  private static final int MIN_GRAMS = 20;

  /** 换算后克重上限，单位 g. */
  private static final int MAX_GRAMS = 350;

  /** 营养成分的基准克重. */
  private static final BigDecimal PER_100G = BigDecimal.valueOf(100);

  /**
   * 为餐单里的一份食材找等值替换.
   *
   * @param current 要替换的一份食材（克重已在合理范围内）.
   * @param catalog 食材库（启用中的食材，按运营排序）.
   * @return 候选，同分组的在前，最多 6 个.
   */
  public List<SwapOption> findSwaps(MealItem current, List<Food> catalog) {
    Food food = current.food();
    return catalog.stream()
        .filter(candidate -> !candidate.getCode().equals(food.getCode()))
        .filter(candidate -> !candidate.isIndulgence())
        .filter(candidate ->
            candidate.getSwapGroup() == food.getSwapGroup()
                || candidate.getCategory() == food.getCategory())
        .sorted(Comparator.comparing(candidate -> candidate.getSwapGroup() != food.getSwapGroup()))
        .limit(MAX_OPTIONS)
        .map(candidate -> toOption(food, current.nutrition(), candidate))
        .toList();
  }

  /**
   * 换算一个候选的克重与营养.
   *
   * @param food 原食材.
   * @param current 原食材当前克重的营养.
   * @param candidate 候选食材.
   * @return 换菜候选.
   */
  private static SwapOption toOption(Food food, NutritionFacts current, Food candidate) {
    NutritionFacts per100g = candidate.getNutritionPer100g();
    BigDecimal candidateProtein = per100g.macros().proteinG();
    BigDecimal rawGrams;
    if (food.getCategory() == FoodCategory.PROTEIN
        && candidateProtein.compareTo(MIN_PROTEIN_PER_100G) > 0) {
      rawGrams =
          current
              .macros()
              .proteinG()
              .multiply(PER_100G)
              .divide(candidateProtein, 0, RoundingMode.HALF_UP);
    } else {
      rawGrams =
          BigDecimal.valueOf(current.energyKcal())
              .multiply(PER_100G)
              .divide(
                  BigDecimal.valueOf(Math.max(per100g.energyKcal(), MIN_KCAL_PER_100G)),
                  0,
                  RoundingMode.HALF_UP);
    }
    int rounded =
        rawGrams.divide(GRAM_STEP, 0, RoundingMode.HALF_UP).multiply(GRAM_STEP).intValueExact();
    int grams = Math.clamp(rounded, MIN_GRAMS, MAX_GRAMS);
    NutritionFacts nutrition = candidate.nutritionFor(grams);
    return new SwapOption(
        candidate, grams, nutrition, nutrition.energyKcal() - current.energyKcal());
  }
}
