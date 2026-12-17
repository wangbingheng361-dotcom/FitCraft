package com.fitcraft.domain.body;

import com.fitcraft.domain.shared.DecimalRange;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * 一次身体测量结果：体重必填，体脂与围度可选.
 *
 * @param weightKg 体重，单位 kg，保留 1 位小数.
 * @param bodyFatPct 体脂率，单位 %，未测量时为 null.
 * @param waistCm 腰围，单位 cm，未测量时为 null.
 * @param hipCm 臀围，单位 cm，未测量时为 null.
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
public record BodyMeasurement(
    BigDecimal weightKg, BigDecimal bodyFatPct, BigDecimal waistCm, BigDecimal hipCm) {

  /** 体重合理范围，单位 kg；目标体重沿用同一口径. */
  static final DecimalRange WEIGHT_KG_RANGE = DecimalRange.of("30", "250");

  /** 体脂率合理范围，单位 %. */
  private static final DecimalRange BODY_FAT_PCT_RANGE = DecimalRange.of("3", "70");

  /** 腰围合理范围，单位 cm. */
  private static final DecimalRange WAIST_CM_RANGE = DecimalRange.of("40", "200");

  /** 臀围合理范围，单位 cm. */
  private static final DecimalRange HIP_CM_RANGE = DecimalRange.of("50", "200");

  /** 统一为 1 位小数后校验体重必填，各测量值落在合理范围. */
  public BodyMeasurement {
    Objects.requireNonNull(weightKg, "weightKg");
    weightKg = MeasurementPrecision.normalize(weightKg);
    bodyFatPct = MeasurementPrecision.normalize(bodyFatPct);
    waistCm = MeasurementPrecision.normalize(waistCm);
    hipCm = MeasurementPrecision.normalize(hipCm);
    WEIGHT_KG_RANGE.check(weightKg, BodyErrorCode.MEASUREMENT_OUT_OF_RANGE, "体重(kg)");
    checkOptional(bodyFatPct, BODY_FAT_PCT_RANGE, "体脂率(%)");
    checkOptional(waistCm, WAIST_CM_RANGE, "腰围(cm)");
    checkOptional(hipCm, HIP_CM_RANGE, "臀围(cm)");
  }

  /**
   * 判断腰围与臀围是否都已测量，两者齐全才能计算腰臀比.
   *
   * @return 腰围和臀围都有值时返回 true.
   */
  public boolean hasWaistAndHip() {
    return waistCm != null && hipCm != null;
  }

  /**
   * 判断体重记录关心的体重、体脂率、腰围是否与另一次测量相同；臀围不参与体重记录.
   *
   * @param other 另一次测量.
   * @return 三项都相同时返回 true.
   */
  public boolean sameTrackedValues(BodyMeasurement other) {
    return Objects.equals(weightKg, other.weightKg)
        && Objects.equals(bodyFatPct, other.bodyFatPct)
        && Objects.equals(waistCm, other.waistCm);
  }

  /**
   * 去掉臀围，只保留体重记录关心的三项.
   *
   * @return 臀围为空的测量.
   */
  public BodyMeasurement withoutHip() {
    return hipCm == null ? this : new BodyMeasurement(weightKg, bodyFatPct, waistCm, null);
  }

  /**
   * 校验可选测量值：有值时必须落在合理范围.
   *
   * @param value 测量值，可为 null.
   * @param range 合理范围.
   * @param fieldLabel 字段中文名称.
   */
  private static void checkOptional(BigDecimal value, DecimalRange range, String fieldLabel) {
    if (value != null) {
      range.check(value, BodyErrorCode.MEASUREMENT_OUT_OF_RANGE, fieldLabel);
    }
  }
}
