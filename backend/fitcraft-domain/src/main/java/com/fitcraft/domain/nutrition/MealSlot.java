package com.fitcraft.domain.nutrition;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 餐次，按一天内的顺序排列；预算占比取自原型 {@code data.js#MEAL_SLOTS}，四餐合计 100%.
 *
 * @author wbh.
 * @since 2026/12/16 21:52:10.
 */
@Getter
@AllArgsConstructor
public enum MealSlot {
  /** 早餐，占当日热量 28%. */
  BREAKFAST("早餐", new BigDecimal("0.28")),
  /** 午餐，占当日热量 37%. */
  LUNCH("午餐", new BigDecimal("0.37")),
  /** 晚餐，占当日热量 25%. */
  DINNER("晚餐", new BigDecimal("0.25")),
  /** 加餐，占当日热量 10%. */
  SNACK("加餐", new BigDecimal("0.10"));

  /** 页面展示名称. */
  private final String label;

  /** 本餐占当日目标热量的比例. */
  private final BigDecimal budgetRatio;
}
