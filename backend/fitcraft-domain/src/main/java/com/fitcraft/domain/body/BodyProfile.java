package com.fitcraft.domain.body;

import com.fitcraft.domain.shared.BusinessException;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 身体档案聚合根：每个用户一份，是热量预算、方案把关与身体报告的计算基础.
 *
 * <p>新建档案必须走 {@link #create}，修改走 {@link #update}；{@code builder()} 只供仓储从持久化数据重建.
 *
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class BodyProfile {

  /** 档案主键，未持久化时为 null. */
  private final Long id;

  /** 所属用户 id，与档案一对一. */
  private final Long userId;

  /** 个人基础信息. */
  private PersonalInfo personalInfo;

  /** 最近一次身体测量. */
  private BodyMeasurement measurement;

  /** 建档时的体重，单位 kg，用于计算累计变化；修改档案不覆盖. */
  private final BigDecimal startWeightKg;

  /** 目标体重，单位 kg. */
  private BigDecimal targetWeightKg;

  /** 活动水平与伤病. */
  private FitnessCondition condition;

  /**
   * 新建身体档案，建档体重取本次测量体重.
   *
   * @param userId 用户 id.
   * @param personalInfo 个人基础信息.
   * @param measurement 本次测量.
   * @param targetWeightKg 目标体重，单位 kg.
   * @param condition 活动水平与伤病.
   * @return 未持久化的档案.
   * @throws BusinessException 目标体重超出合理范围时.
   */
  public static BodyProfile create(
      Long userId,
      PersonalInfo personalInfo,
      BodyMeasurement measurement,
      BigDecimal targetWeightKg,
      FitnessCondition condition) {
    Objects.requireNonNull(userId, "userId");
    BigDecimal target = normalizeTargetWeight(targetWeightKg);
    return new BodyProfile(
        null,
        userId,
        Objects.requireNonNull(personalInfo, "personalInfo"),
        Objects.requireNonNull(measurement, "measurement"),
        measurement.weightKg(),
        target,
        Objects.requireNonNull(condition, "condition"));
  }

  /**
   * 修改档案；建档体重保持不变，保证累计变化口径稳定.
   *
   * @param newPersonalInfo 个人基础信息.
   * @param newMeasurement 本次测量.
   * @param newTargetWeightKg 目标体重，单位 kg.
   * @param newCondition 活动水平与伤病.
   * @throws BusinessException 目标体重超出合理范围时.
   */
  public void update(
      PersonalInfo newPersonalInfo,
      BodyMeasurement newMeasurement,
      BigDecimal newTargetWeightKg,
      FitnessCondition newCondition) {
    BigDecimal target = normalizeTargetWeight(newTargetWeightKg);
    this.personalInfo = Objects.requireNonNull(newPersonalInfo, "personalInfo");
    this.measurement = Objects.requireNonNull(newMeasurement, "measurement");
    this.targetWeightKg = target;
    this.condition = Objects.requireNonNull(newCondition, "condition");
  }

  /**
   * 同步最新一次体重记录：体重以记录为准，记录里没填的体脂率、腰围、臀围沿用档案原值.
   *
   * @param recorded 最新一次记录的测量值.
   */
  public void recordMeasurement(BodyMeasurement recorded) {
    Objects.requireNonNull(recorded, "recorded");
    this.measurement =
        new BodyMeasurement(
            recorded.weightKg(),
            orKept(recorded.bodyFatPct(), measurement.bodyFatPct()),
            orKept(recorded.waistCm(), measurement.waistCm()),
            orKept(recorded.hipCm(), measurement.hipCm()));
  }

  /**
   * 记录里有值时取记录的值，否则沿用原值；两者都可以为空.
   *
   * @param recorded 记录的值.
   * @param kept 原值.
   * @return 采用的值.
   */
  private static BigDecimal orKept(BigDecimal recorded, BigDecimal kept) {
    return recorded != null ? recorded : kept;
  }

  /**
   * 当前体重相对建档体重的变化.
   *
   * @return 当前体重减去建档体重，单位 kg，负数表示减轻.
   */
  public BigDecimal weightChangeKg() {
    return measurement.weightKg().subtract(startWeightKg);
  }

  /**
   * 当前体重距目标体重还差多少.
   *
   * @return 两者之差的绝对值，单位 kg；减脂与增肌都按“还差多少”展示.
   */
  public BigDecimal remainingToTargetKg() {
    return measurement.weightKg().subtract(targetWeightKg).abs();
  }

  /**
   * 目标体重统一为 1 位小数，并校验必填且与体重同一合理范围.
   *
   * @param targetWeightKg 目标体重，单位 kg.
   * @return 保留 1 位小数的目标体重.
   */
  private static BigDecimal normalizeTargetWeight(BigDecimal targetWeightKg) {
    Objects.requireNonNull(targetWeightKg, "targetWeightKg");
    BigDecimal normalized = MeasurementPrecision.normalize(targetWeightKg);
    BodyMeasurement.WEIGHT_KG_RANGE.check(
        normalized, BodyErrorCode.MEASUREMENT_OUT_OF_RANGE, "目标体重(kg)");
    return normalized;
  }
}
