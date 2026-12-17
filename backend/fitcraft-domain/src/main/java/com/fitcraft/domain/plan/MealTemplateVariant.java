package com.fitcraft.domain.plan;

/**
 * 餐单模板的版本：每种模板有标准版与低钠版，标准版按用户目标缩放后钠超过“钠偏高”提醒线时改用低钠版，见 {@link WeekMenuPlanner}.
 *
 * @author wbh.
 * @since 2026/12/17 16:33:30.
 */
public enum MealTemplateVariant {
  /** 标准版：原型 {@code data.js#DAILY_MEAL_TEMPLATES} 的搭配. */
  STANDARD,
  /** 低钠版：把卤牛腱、全麦吐司、波奇碗等高钠食材换成同类低钠食材，放大到缩放上限 2 倍时钠也不超过提醒线. */
  LOW_SODIUM
}
