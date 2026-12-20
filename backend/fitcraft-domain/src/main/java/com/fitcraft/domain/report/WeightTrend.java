package com.fitcraft.domain.report;

import com.fitcraft.domain.body.WeightRecord;
import com.fitcraft.domain.plan.PlanGoal;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 本周期的体重趋势：体重与体脂率变化、是否平台期，以及体态趋势得分.
 *
 * @param weightChangeKg 最新一次减去第一次的体重，单位 kg；没有记录时为 null.
 * @param bodyFatChangePct 最新一次减去第一次记录的体脂率，单位 %；记录过体脂率的不足两次时为 null.
 * @param plateau 减脂期最近 4 次体重的最大差不超过 0.25kg.
 * @param score 体态趋势得分.
 * @author wbh.
 * @since 2026/12/17 17:38:20.
 */
record WeightTrend(
    BigDecimal weightChangeKg, BigDecimal bodyFatChangePct, boolean plateau, int score) {

  /** 判定平台期所看的最近记录次数. */
  private static final int PLATEAU_RECORDS = 4;

  /** 平台期的体重最大差，单位 kg. */
  private static final BigDecimal PLATEAU_SPREAD_KG = new BigDecimal("0.25");

  /** 体重下降超过该值才算稳降，单位 kg. */
  static final BigDecimal STEADY_LOSS_KG = new BigDecimal("-0.5");

  /** 维持期在原有平稳区间内的趋势分. */
  private static final int MAINTAIN_STABLE = 88;

  /** 增肌期体重持平或上升的趋势分. */
  private static final int GAIN_ON_TRACK = 88;

  /** 增肌期体重下降的趋势分. */
  private static final int GAIN_OFF_TRACK = 65;

  /** 减脂与塑形期体重稳降的趋势分. */
  private static final int LOSS_STEADY = 92;

  /** 减脂与塑形期体重持平或小幅下降的趋势分. */
  private static final int LOSS_FLAT = 78;

  /** 减脂与塑形期体重上升的趋势分. */
  private static final int LOSS_OFF_TRACK = 62;

  /**
   * 由本周期的体重记录得出趋势.
   *
   * @param weights 体重记录，顺序不限.
   * @param goal 方案目标.
   * @return 体重趋势.
   */
  static WeightTrend of(List<WeightRecord> weights, PlanGoal goal) {
    List<WeightRecord> sorted =
        weights.stream().sorted(Comparator.comparing(WeightRecord::getDate)).toList();
    List<BigDecimal> kgs = sorted.stream().map(r -> r.getMeasurement().weightKg()).toList();
    List<BigDecimal> fats =
        sorted.stream().map(r -> r.getMeasurement().bodyFatPct()).filter(Objects::nonNull).toList();
    BigDecimal weightChange = change(kgs);
    BigDecimal bodyFatChange = fats.size() < 2 ? null : change(fats);
    boolean plateau = goal.isFatLoss() && isFlat(kgs);
    BigDecimal delta = weightChange == null ? BigDecimal.ZERO : weightChange;
    return new WeightTrend(weightChange, bodyFatChange, plateau, score(goal, delta));
  }

  /**
   * 最后一个值减去第一个值.
   *
   * @param values 按时间排列的值.
   * @return 变化量；没有值时为 null.
   */
  private static BigDecimal change(List<BigDecimal> values) {
    return values.isEmpty() ? null : values.getLast().subtract(values.getFirst());
  }

  /**
   * 判断最近 4 次体重是否几乎不变.
   *
   * @param kgs 按时间排列的体重.
   * @return 至少 4 次且最大差不超过 0.25kg 时返回 true.
   */
  private static boolean isFlat(List<BigDecimal> kgs) {
    if (kgs.size() < PLATEAU_RECORDS) {
      return false;
    }
    List<BigDecimal> recent = kgs.subList(kgs.size() - PLATEAU_RECORDS, kgs.size());
    BigDecimal max = recent.stream().max(Comparator.naturalOrder()).orElseThrow();
    BigDecimal min = recent.stream().min(Comparator.naturalOrder()).orElseThrow();
    return max.subtract(min).compareTo(PLATEAU_SPREAD_KG) <= 0;
  }

  /**
   * 体态趋势得分：维持看变化幅度，增肌看增长，减脂与塑形看下降.
   *
   * @param goal 方案目标.
   * @param delta 体重变化，单位 kg.
   * @return 得分.
   */
  private static int score(PlanGoal goal, BigDecimal delta) {
    return switch (goal) {
      case MAINTAIN ->
          delta.abs().compareTo(STEADY_LOSS_KG.abs()) <= 0 ? MAINTAIN_STABLE : LOSS_FLAT;
      case MUSCLE_GAIN -> delta.signum() >= 0 ? GAIN_ON_TRACK : GAIN_OFF_TRACK;
      case FAT_LOSS, RECOMP -> {
        if (delta.compareTo(STEADY_LOSS_KG) < 0) {
          yield LOSS_STEADY;
        }
        yield delta.signum() <= 0 ? LOSS_FLAT : LOSS_OFF_TRACK;
      }
    };
  }
}
