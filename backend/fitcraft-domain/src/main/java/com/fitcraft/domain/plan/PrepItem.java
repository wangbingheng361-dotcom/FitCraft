package com.fitcraft.domain.plan;

import com.fitcraft.domain.nutrition.Food;
import java.util.Objects;

/**
 * 备餐清单里的一种食材.
 *
 * @param food 食材.
 * @param totalGrams 一周合计克重，单位 g.
 * @param times 一周出现的餐数.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record PrepItem(Food food, int totalGrams, int times) {

  /** 校验食材必填. */
  public PrepItem {
    Objects.requireNonNull(food, "food");
  }
}
