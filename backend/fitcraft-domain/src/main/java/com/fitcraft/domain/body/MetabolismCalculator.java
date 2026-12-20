package com.fitcraft.domain.body;

import com.fitcraft.domain.shared.DecimalRange;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Year;

/**
 * 基础代谢计算领域服务：由身体档案推算 BMI、BMR、TDEE、安全热量底线等指标.
 *
 * <p>无状态纯计算，不依赖仓储与框架；由启动模块注册为单例 Bean。口径与原型 {@code engine.js#calcBaseMetabolism} 保持一致，所有舍入使用
 * HALF_UP.
 *
 * @author wbh.
 * @since 2026/12/15 05:10:32.
 */
public final class MetabolismCalculator {

  /** 厘米换算米的除数. */
  private static final BigDecimal CM_PER_METER = BigDecimal.valueOf(100);

  /** Mifflin-St Jeor 公式体重系数：10 × 体重(kg). */
  private static final BigDecimal BMR_WEIGHT_FACTOR = BigDecimal.TEN;

  /** Mifflin-St Jeor 公式身高系数：6.25 × 身高(cm). */
  private static final BigDecimal BMR_HEIGHT_FACTOR = new BigDecimal("6.25");

  /** Mifflin-St Jeor 公式年龄系数：5 × 年龄(岁). */
  private static final BigDecimal BMR_AGE_FACTOR = BigDecimal.valueOf(5);

  /** 推算理想体重所用的健康 BMI 区间. */
  private static final DecimalRange IDEAL_BMI_RANGE = DecimalRange.of("19.5", "23.5");

  /** 每公斤体重建议饮水量，单位 ml. */
  private static final BigDecimal WATER_ML_PER_KG = BigDecimal.valueOf(33);

  /** BMI、体重等一位小数指标的精度. */
  private static final int ONE_DECIMAL = 1;

  /** 腰臀比的精度. */
  private static final int TWO_DECIMALS = 2;

  /** 身高平方（m²）的中间精度，避免 BMI 二次舍入误差. */
  private static final int HEIGHT_SQUARE_SCALE = 6;

  /**
   * 计算身体档案在指定年份的基础代谢指标.
   *
   * @param profile 身体档案.
   * @param currentYear 当前年份，用于推算年龄.
   * @return 基础代谢指标.
   */
  public BodyMetrics calculate(BodyProfile profile, Year currentYear) {
    PersonalInfo info = profile.getPersonalInfo();
    BodyMeasurement measurement = profile.getMeasurement();
    Gender gender = info.gender();
    BigDecimal heightSquare = heightSquareMeters(info.heightCm());
    BigDecimal bmi = bmi(measurement.weightKg(), heightSquare);
    int bmr = basalMetabolicRate(info, measurement.weightKg(), currentYear);
    BigDecimal waistHipRatio = waistHipRatio(measurement);
    return BodyMetrics.builder()
        .bmi(bmi)
        .bmiLevel(BmiLevel.of(bmi))
        .bmrKcal(bmr)
        .tdeeKcal(
            roundToInt(
                BigDecimal.valueOf(bmr)
                    .multiply(profile.getCondition().activityLevel().getFactor())))
        .safeMinKcal(Math.max(bmr, gender.getAbsoluteMinKcal()))
        .idealWeightRange(idealWeightRange(heightSquare))
        .waistHipRatio(waistHipRatio)
        .waistHipRiskHigh(
            waistHipRatio != null
                && waistHipRatio.compareTo(gender.getWaistHipRiskThreshold()) >= 0)
        .targetWaterMl(roundToInt(measurement.weightKg().multiply(WATER_ML_PER_KG)))
        .build();
  }

  /**
   * 用与当前测量相同的精度判断目标体重对应的成人 BMI 分级.
   *
   * @param profile 含身高与目标体重的档案.
   * @return 目标体重的 BMI 分级.
   */
  public static BmiLevel targetBmiLevel(BodyProfile profile) {
    BigDecimal square = heightSquareMeters(profile.getPersonalInfo().heightCm());
    return BmiLevel.of(bmi(profile.getTargetWeightKg(), square));
  }

  /**
   * 计算体质指数，当前体重与目标体重统一舍入后再分级.
   *
   * @param weightKg 体重，单位 kg.
   * @param heightSquare 身高平方，单位 m².
   * @return BMI，保留一位小数.
   */
  private static BigDecimal bmi(BigDecimal weightKg, BigDecimal heightSquare) {
    return weightKg.divide(heightSquare, ONE_DECIMAL, RoundingMode.HALF_UP);
  }

  /**
   * 计算身高的平方.
   *
   * @param heightCm 身高，单位 cm.
   * @return 身高平方，单位 m².
   */
  private static BigDecimal heightSquareMeters(BigDecimal heightCm) {
    BigDecimal heightM = heightCm.divide(CM_PER_METER, HEIGHT_SQUARE_SCALE, RoundingMode.HALF_UP);
    return heightM.multiply(heightM);
  }

  /**
   * 按 Mifflin-St Jeor 公式计算基础代谢.
   *
   * @param info 个人基础信息.
   * @param weightKg 体重，单位 kg.
   * @param currentYear 当前年份.
   * @return 基础代谢，单位 kcal.
   */
  private int basalMetabolicRate(PersonalInfo info, BigDecimal weightKg, Year currentYear) {
    BigDecimal bmr =
        BMR_WEIGHT_FACTOR
            .multiply(weightKg)
            .add(BMR_HEIGHT_FACTOR.multiply(info.heightCm()))
            .subtract(BMR_AGE_FACTOR.multiply(BigDecimal.valueOf(info.ageAt(currentYear))))
            .add(BigDecimal.valueOf(info.gender().getBmrConstant()));
    return roundToInt(bmr);
  }

  /**
   * 计算腰臀比.
   *
   * @param measurement 身体测量.
   * @return 腰臀比；腰围或臀围缺失时为 null.
   */
  private BigDecimal waistHipRatio(BodyMeasurement measurement) {
    if (!measurement.hasWaistAndHip()) {
      return null;
    }
    return measurement.waistCm().divide(measurement.hipCm(), TWO_DECIMALS, RoundingMode.HALF_UP);
  }

  /**
   * 计算健康 BMI 区间对应的体重区间.
   *
   * @param heightSquare 身高平方，单位 m².
   * @return 理想体重区间，单位 kg.
   */
  private DecimalRange idealWeightRange(BigDecimal heightSquare) {
    return new DecimalRange(
        IDEAL_BMI_RANGE.min().multiply(heightSquare).setScale(ONE_DECIMAL, RoundingMode.HALF_UP),
        IDEAL_BMI_RANGE.max().multiply(heightSquare).setScale(ONE_DECIMAL, RoundingMode.HALF_UP));
  }

  /**
   * 四舍五入为整数.
   *
   * @param value 待舍入的值.
   * @return 整数结果.
   */
  private static int roundToInt(BigDecimal value) {
    return value.setScale(0, RoundingMode.HALF_UP).intValueExact();
  }
}
