package com.fitcraft.domain.nutrition;

import java.util.List;
import java.util.Objects;

/**
 * 一天饮食的评分结果.
 *
 * @param totals 全天营养合计.
 * @param score 总分 0~100；没有添加食材时为 0.
 * @param grade 等级.
 * @param dimensions 五个维度的得分，按 {@link DietDimension} 顺序排列.
 * @param alerts 把关提醒，按原型的检查顺序排列，至少一条.
 * @param uniqueFoods 用到的食材种数.
 * @author wbh.
 * @since 2026/12/17 02:16:00.
 */
public record DietEvaluation(
    NutritionFacts totals,
    int score,
    DietGrade grade,
    List<DimensionScore> dimensions,
    List<DietAlert> alerts,
    int uniqueFoods) {

  /** 校验必填，列表做不可变拷贝. */
  public DietEvaluation {
    Objects.requireNonNull(totals, "totals");
    Objects.requireNonNull(grade, "grade");
    dimensions = List.copyOf(dimensions);
    alerts = List.copyOf(alerts);
  }

  /**
   * 当天的状态灯：有红色提醒为红，否则有黄色为黄，没有添加食材为提示，其余为绿.
   *
   * @return 状态级别.
   */
  public DietAlertLevel status() {
    if (alerts.stream().anyMatch(alert -> alert.level() == DietAlertLevel.RED)) {
      return DietAlertLevel.RED;
    }
    if (alerts.stream().anyMatch(alert -> alert.level() == DietAlertLevel.AMBER)) {
      return DietAlertLevel.AMBER;
    }
    return grade == DietGrade.PENDING ? DietAlertLevel.INFO : DietAlertLevel.GREEN;
  }
}
