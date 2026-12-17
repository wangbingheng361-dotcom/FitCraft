package com.fitcraft.domain.plan;

/**
 * 一日餐单模板，对应原型 {@code data.js#DAILY_MEAL_TEMPLATES}；模板内容由迁移脚本写入，装配规则按种类选择.
 *
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
public enum MealTemplateKind {
  /** 训练日 A. */
  TRAIN_A,
  /** 训练日 B；增肌方案的休息日也用它. */
  TRAIN_B,
  /** 训练日 C. */
  TRAIN_C,
  /** 休息日 A. */
  REST_A,
  /** 休息日 B. */
  REST_B,
  /** 16+8 轻断食日：早餐只有黑咖啡. */
  FASTING_DAY,
  /** 增肌训练日. */
  BULK_DAY
}
