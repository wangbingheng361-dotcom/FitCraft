package com.fitcraft.domain.plan;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 饮食策略，与方案绑定；在每日均衡之外沿用原型 {@code data.js#DIET_STRATEGIES}.
 *
 * <p>安全校验与餐单装配会按具体策略分支（碳水循环要求训练日数量、轻断食使用专用餐单），因此用枚举建模.
 *
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
@Getter
@AllArgsConstructor
public enum DietStrategy {
  /** 均衡控卡. */
  BALANCED(
      "均衡控卡",
      "每日稳定温和缺口，最易上手与外食适配",
      DietDayRule.of(0, "0.44", "训练日 · 均衡供能"),
      DietDayRule.of(60, "0.40", "休息日 · 温和控卡")),
  /** 每日均衡：练、休使用同一基线，维持体重时不额外减餐. */
  STEADY(
      "每日均衡",
      "训练日和休息日按同一能量基线安排三餐",
      DietDayRule.of(0, "0.50", "训练日 · 均衡供能"),
      DietDayRule.of(0, "0.50", "休息日 · 均衡供能")),
  /** 碳水循环：练高休低. */
  CARB_CYCLE(
      "碳水循环",
      "训练日提高碳水保力量，休息日低碳提燃脂",
      DietDayRule.of(-100, "0.50", "训练日 · 中高碳供能"),
      DietDayRule.of(130, "0.30", "休息日 · 低碳燃脂")),
  /** 16+8 轻断食. */
  FASTING_16_8(
      "16+8 轻断食",
      "进食集中在 11:00–19:00，降低晚间血糖波动",
      DietDayRule.of(0, "0.42", "训练日 · 16+8窗口"),
      DietDayRule.of(80, "0.36", "休息日 · 16+8控卡")),
  /** 干净微盈余：用于增肌. */
  LEAN_SURPLUS(
      "干净微盈余",
      "训练日增加供能，休息日适当减少盈余",
      DietDayRule.of(-120, "0.50", "训练日 · 干净盈余"),
      DietDayRule.of(80, "0.42", "休息日 · 减少盈余"));

  /** 页面展示名称. */
  private final String label;

  /** 策略说明. */
  private final String summary;

  /** 训练日规则. */
  private final DietDayRule trainingDayRule;

  /** 休息日（含拉伸日）规则. */
  private final DietDayRule restDayRule;

  /**
   * 返回指定日类型的饮食规则.
   *
   * @param trainingDay 是否为训练日.
   * @return 训练日或休息日规则.
   */
  public DietDayRule ruleFor(boolean trainingDay) {
    return trainingDay ? trainingDayRule : restDayRule;
  }
}
