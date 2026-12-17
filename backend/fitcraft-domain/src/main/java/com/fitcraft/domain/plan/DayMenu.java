package com.fitcraft.domain.plan;

import com.fitcraft.domain.nutrition.Meal;
import java.util.List;
import java.util.Objects;

/**
 * 一周餐单里的一天：当天目标与按目标缩放后的四餐.
 *
 * @param targets 当天的练与吃目标（按计划执行）.
 * @param template 选用的餐单模板.
 * @param variant 选用的模板版本：标准版缩放后钠超标时为低钠版.
 * @param meals 四餐，按餐次顺序排列.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record DayMenu(
    DayTargets targets, MealTemplateKind template, MealTemplateVariant variant, List<Meal> meals) {

  /** 校验目标、模板与版本必填，四餐做不可变拷贝. */
  public DayMenu {
    Objects.requireNonNull(targets, "targets");
    Objects.requireNonNull(template, "template");
    Objects.requireNonNull(variant, "variant");
    meals = List.copyOf(meals);
  }

  /**
   * 换成用户调整过的餐单，目标、模板与版本不变.
   *
   * @param adjustedMeals 调整后的四餐.
   * @return 新的当天餐单.
   */
  public DayMenu withMeals(List<Meal> adjustedMeals) {
    return new DayMenu(targets, template, variant, adjustedMeals);
  }

  /**
   * 合计当天已配餐的热量.
   *
   * @return 当天热量，单位 kcal.
   */
  public int energyKcal() {
    return meals.stream().mapToInt(Meal::energyKcal).sum();
  }
}
