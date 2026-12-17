package com.fitcraft.domain.plan;

/**
 * 方案安全把关的检查项，对应原型 {@code engine.js#validateCustomPlan} 的 9 项检查与全部通过时的结论.
 *
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
public enum PlanCheckCode {
  /** BMI 偏瘦时选择减脂：红色. */
  UNDERWEIGHT_FAT_LOSS,
  /** 休息日热量低于安全底线：红色. */
  REST_DAY_BELOW_SAFE_MIN,
  /** 目标周降过快：超过上限 1.35 倍为红色，否则黄色. */
  WEEKLY_RATE_TOO_FAST,
  /** 碳水循环但训练日少于 3 天：黄色. */
  CARB_CYCLE_FEW_TRAINING_DAYS,
  /** 每周 7 天都训练：红色. */
  NO_REST_DAY,
  /** 每周训练少于 2 天：黄色. */
  TOO_FEW_TRAINING_DAYS,
  /** 同部位大肌群连续两天训练：黄色. */
  CONSECUTIVE_MAJOR_MUSCLE,
  /** 膝盖不适或大基数时安排了 HIIT：红色. */
  KNEE_HIGH_IMPACT,
  /** 单次训练超过 90 分钟：黄色. */
  SESSION_TOO_LONG,
  /** 全部检查通过：绿色. */
  ALL_PASSED
}
