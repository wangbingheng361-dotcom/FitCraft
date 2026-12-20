package com.fitcraft.domain.plan;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 方案目标.
 *
 * <p>只有减脂目标由用户设定热量缺口与减重速率；维持、塑形与增肌使用固定的预设值.
 *
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
@Getter
@AllArgsConstructor
public enum PlanGoal {
  /** 减脂降重；预设值只用于尚未启用方案时的默认目标. */
  FAT_LOSS("减脂降重", 350, new BigDecimal("0.50")),
  /** 建立运动习惯，训练日和休息日均不设缺口. */
  MAINTAIN("维持体重", 0, new BigDecimal("0.00")),
  /** 紧致塑形：极微缺口. */
  RECOMP("紧致塑形", 200, new BigDecimal("0.25")),
  /** 温和增肌：负缺口即热量盈余，减重速率为负表示每周增重. */
  MUSCLE_GAIN("温和增肌", -200, new BigDecimal("-0.20"));

  /** 页面展示名称. */
  private final String label;

  /** 预设基础热量缺口，单位 kcal，负数表示盈余. */
  private final int presetDeficitKcal;

  /** 预设每周减重速率，单位 kg，负数表示增重. */
  private final BigDecimal presetWeeklyRateKg;

  /**
   * 判断是否为减脂目标.
   *
   * @return 减脂目标返回 true.
   */
  public boolean isFatLoss() {
    return this == FAT_LOSS;
  }
}
