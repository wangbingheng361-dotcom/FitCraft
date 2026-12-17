package com.fitcraft.domain.nutrition;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 饮食评分的五个维度及满分：热量 30、蛋白 25、碳脂 20、纤维 15、洁净 10，合计 100.
 *
 * @author wbh.
 * @since 2026/12/17 02:16:00.
 */
@Getter
@AllArgsConstructor
public enum DietDimension {
  /** 热量是否贴近目标且不低于安全下限. */
  CALORIE("热量", 30),
  /** 蛋白质是否达标. */
  PROTEIN("蛋白", 25),
  /** 碳水与脂肪是否均衡、高 GI 是否偏多. */
  BALANCE("碳脂", 20),
  /** 膳食纤维与食材多样性. */
  FIBER("纤维", 15),
  /** 钠与放纵食物. */
  CLEAN("洁净", 10);

  /** 页面展示名称. */
  private final String label;

  /** 本维度满分. */
  private final int maxScore;
}
