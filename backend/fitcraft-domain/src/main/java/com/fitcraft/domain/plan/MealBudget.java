package com.fitcraft.domain.plan;

import com.fitcraft.domain.nutrition.MealSlot;
import java.util.Objects;

/**
 * 一餐的热量预算.
 *
 * @param slot 餐次.
 * @param energyKcal 预算热量，单位 kcal.
 * @author wbh.
 * @since 2026/12/16 22:04:15.
 */
public record MealBudget(MealSlot slot, int energyKcal) {

  /** 校验餐次必填. */
  public MealBudget {
    Objects.requireNonNull(slot, "slot");
  }
}
