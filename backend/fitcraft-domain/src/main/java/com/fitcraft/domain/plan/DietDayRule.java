package com.fitcraft.domain.plan;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 饮食策略在训练日或休息日的规则：在方案基础缺口上的增减，以及碳水占当日热量的比例.
 *
 * @param deficitDeltaKcal 叠加在基础缺口上的增量，单位 kcal，负数表示减少缺口.
 * @param carbRatio 碳水供能占当日目标热量的比例.
 * @param dietTag 当日饮食模式标签，如 训练日 · 中高碳供能.
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
public record DietDayRule(int deficitDeltaKcal, BigDecimal carbRatio, String dietTag) {

  /** 校验碳水占比与标签必填. */
  public DietDayRule {
    Objects.requireNonNull(carbRatio, "carbRatio");
    Objects.requireNonNull(dietTag, "dietTag");
  }

  /**
   * 用字符串字面量构造，避免碳水占比的 double 精度误差.
   *
   * @param deficitDeltaKcal 缺口增量，单位 kcal.
   * @param carbRatio 碳水占比字面量，如 0.44.
   * @param dietTag 饮食模式标签.
   * @return 当日饮食规则.
   */
  static DietDayRule of(int deficitDeltaKcal, String carbRatio, String dietTag) {
    return new DietDayRule(deficitDeltaKcal, new BigDecimal(carbRatio), dietTag);
  }
}
