package com.fitcraft.domain.plan;

import java.util.List;
import java.util.Objects;

/**
 * 一周餐单里的一天：当天目标与按目标缩放后的四餐.
 *
 * @param targets 当天的练与吃目标（按计划执行）.
 * @param template 选用的餐单模板.
 * @param meals 四餐，按餐次顺序排列.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record DayMenu(DayTargets targets, MealTemplateKind template, List<PlannedMeal> meals) {

  /** 校验目标与模板必填，四餐做不可变拷贝. */
  public DayMenu {
    Objects.requireNonNull(targets, "targets");
    Objects.requireNonNull(template, "template");
    meals = List.copyOf(meals);
  }

  /**
   * 合计当天已配餐的热量.
   *
   * @return 当天热量，单位 kcal.
   */
  public int energyKcal() {
    return meals.stream().mapToInt(PlannedMeal::energyKcal).sum();
  }
}
