package com.fitcraft.domain.report;

import java.math.BigDecimal;
import java.util.List;

/**
 * 阶段身体报告：五维得分、综合评分、体重与体脂变化和三条建议.
 *
 * @param overallScore 综合评分，按各维度权重加权，0~100.
 * @param scores 五维得分，按 {@link ReportDimension} 的顺序.
 * @param weightChangeKg 本周期体重变化，单位 kg，负数表示减轻；没有体重记录时为 null.
 * @param bodyFatChangePct 本周期体脂率变化，单位 %；记录过体脂率的不足两次时为 null.
 * @param plateau 减脂期最近 4 次体重是否几乎不变（平台期）.
 * @param workoutDone 本周已完成的训练次数.
 * @param workoutDue 本周到今天为止应完成的训练次数.
 * @param avgSleepHours 本周记录过的日子的平均睡眠，单位小时；没有记录时为 null.
 * @param avgWaterMl 本周记录过的日子的平均饮水，单位 ml；没有记录时为 null.
 * @param musclePreservationLabel 保肌评价.
 * @param prescriptions 建议：体重趋势、蛋白、睡眠各一条.
 * @author wbh.
 * @since 2026/12/17 17:38:20.
 */
public record BodyReport(
    int overallScore,
    List<DimensionScore> scores,
    BigDecimal weightChangeKg,
    BigDecimal bodyFatChangePct,
    boolean plateau,
    int workoutDone,
    int workoutDue,
    BigDecimal avgSleepHours,
    Integer avgWaterMl,
    String musclePreservationLabel,
    List<String> prescriptions) {

  /** 集合做不可变拷贝. */
  public BodyReport {
    scores = List.copyOf(scores);
    prescriptions = List.copyOf(prescriptions);
  }

  /**
   * 取某个维度的得分.
   *
   * @param dimension 维度.
   * @return 得分.
   * @throws IllegalArgumentException 报告里没有该维度时.
   */
  public int scoreOf(ReportDimension dimension) {
    return scores.stream()
        .filter(score -> score.dimension() == dimension)
        .findFirst()
        .map(DimensionScore::score)
        .orElseThrow(() -> new IllegalArgumentException("报告缺少维度: " + dimension));
  }
}
