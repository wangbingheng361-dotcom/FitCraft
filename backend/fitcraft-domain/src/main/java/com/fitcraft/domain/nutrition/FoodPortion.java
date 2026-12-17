package com.fitcraft.domain.nutrition;

import java.util.Objects;

/**
 * 按编码引用的一份食材：用于参考数据（餐食灵感）和把关提醒的一键补足，使用时再解析为 {@link MealItem}.
 *
 * @param foodCode 食材编码.
 * @param grams 克重，单位 g.
 * @author wbh.
 * @since 2026/12/17 02:16:00.
 */
public record FoodPortion(String foodCode, int grams) {

  /** 校验食材编码必填. */
  public FoodPortion {
    Objects.requireNonNull(foodCode, "foodCode");
  }
}
