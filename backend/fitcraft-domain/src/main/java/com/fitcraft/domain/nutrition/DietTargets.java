package com.fitcraft.domain.nutrition;

import java.util.Objects;

/**
 * 饮食评分所需的当日目标，由方案的每日目标与代谢指标得出.
 *
 * @param targetKcal 目标热量，单位 kcal.
 * @param safeMinKcal 安全热量下限，单位 kcal.
 * @param proteinG 蛋白质目标，单位 g.
 * @param fatG 脂肪目标，单位 g.
 * @param fiberG 膳食纤维目标，单位 g.
 * @param dietTag 当日饮食模式标签，如“训练日 · 中高碳供能”.
 * @author wbh.
 * @since 2026/12/17 02:12:00.
 */
public record DietTargets(
    int targetKcal, int safeMinKcal, int proteinG, int fatG, int fiberG, String dietTag) {

  /** 校验饮食模式标签必填. */
  public DietTargets {
    Objects.requireNonNull(dietTag, "dietTag");
  }
}
