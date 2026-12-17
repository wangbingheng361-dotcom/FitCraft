package com.fitcraft.domain.plan;

import com.fitcraft.domain.nutrition.MealSlot;
import java.util.Objects;

/**
 * 餐单模板里的一份食材.
 *
 * @param slot 餐次.
 * @param foodCode 食材编码.
 * @param grams 模板克重，单位 g，装配时按用户目标热量缩放.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record MealTemplateItem(MealSlot slot, String foodCode, int grams) {

  /** 校验餐次与食材必填. */
  public MealTemplateItem {
    Objects.requireNonNull(slot, "slot");
    Objects.requireNonNull(foodCode, "foodCode");
  }
}
