package com.fitcraft.domain.plan;

import com.fitcraft.domain.nutrition.MealSlot;
import java.util.List;
import java.util.Objects;

/**
 * 餐单里的一餐.
 *
 * @param slot 餐次.
 * @param items 本餐食材.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record PlannedMeal(MealSlot slot, List<PlannedItem> items) {

  /** 校验餐次必填，食材做不可变拷贝. */
  public PlannedMeal {
    Objects.requireNonNull(slot, "slot");
    items = List.copyOf(items);
  }

  /**
   * 合计本餐热量.
   *
   * @return 本餐热量，单位 kcal.
   */
  public int energyKcal() {
    return items.stream().mapToInt(item -> item.nutrition().energyKcal()).sum();
  }
}
