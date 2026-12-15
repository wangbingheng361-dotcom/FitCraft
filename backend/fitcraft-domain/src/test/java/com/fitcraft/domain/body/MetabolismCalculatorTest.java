package com.fitcraft.domain.body;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Year;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@link MetabolismCalculator} 的口径测试，期望值取自原型 engine.js 对相同人物的计算结果.
 *
 * @author wbh.
 * @since 2026/12/15 05:21:40.
 */
class MetabolismCalculatorTest {

  /** 固定的计算年份，避免依赖当前时间. */
  private static final Year YEAR_2026 = Year.of(2026);

  /** 被测计算器. */
  private final MetabolismCalculator calculator = new MetabolismCalculator();

  /** 原型人物林晚：27 岁女性、164cm、61.2kg、轻度活动，腰臀比正常. */
  @Test
  void calculate_femaleNormalBmi_matchesPrototype() {
    BodyProfile profile = profile(Gender.FEMALE, 1999, "164", measurement("61.2", "74", "95"));

    BodyMetrics metrics = calculator.calculate(profile, YEAR_2026);

    assertThat(metrics.bmi()).isEqualByComparingTo("22.8");
    assertThat(metrics.bmiLevel()).isEqualTo(BmiLevel.NORMAL);
    assertThat(metrics.bmrKcal()).isEqualTo(1341);
    assertThat(metrics.tdeeKcal()).isEqualTo(1844);
    assertThat(metrics.safeMinKcal()).isEqualTo(1341);
    assertThat(metrics.idealWeightRange().min()).isEqualByComparingTo("52.4");
    assertThat(metrics.idealWeightRange().max()).isEqualByComparingTo("63.2");
    assertThat(metrics.waistHipRatio()).isEqualByComparingTo("0.78");
    assertThat(metrics.waistHipRiskHigh()).isFalse();
    assertThat(metrics.targetWaterMl()).isEqualTo(2020);
  }

  /** 原型人物陈浩：32 岁男性、176cm、91.5kg，BMI 进入大基数且腰臀比偏高. */
  @Test
  void calculate_maleObese_flagsBmiAndWaistRisk() {
    BodyProfile profile = profile(Gender.MALE, 1994, "176", measurement("91.5", "98", "105"));

    BodyMetrics metrics = calculator.calculate(profile, YEAR_2026);

    assertThat(metrics.bmi()).isEqualByComparingTo("29.5");
    assertThat(metrics.bmiLevel()).isEqualTo(BmiLevel.OBESE);
    assertThat(metrics.bmrKcal()).isEqualTo(1860);
    assertThat(metrics.tdeeKcal()).isEqualTo(2558);
    assertThat(metrics.waistHipRatio()).isEqualByComparingTo("0.93");
    assertThat(metrics.waistHipRiskHigh()).isTrue();
  }

  /** BMR 低于性别绝对底线时，安全底线取绝对底线而不是 BMR. */
  @Test
  void calculate_bmrBelowAbsoluteFloor_usesGenderFloor() {
    BodyProfile profile = profile(Gender.FEMALE, 1966, "150", measurement("42.0", null, null));

    BodyMetrics metrics = calculator.calculate(profile, YEAR_2026);

    assertThat(metrics.bmrKcal()).isLessThan(Gender.FEMALE.getAbsoluteMinKcal());
    assertThat(metrics.safeMinKcal()).isEqualTo(Gender.FEMALE.getAbsoluteMinKcal());
  }

  /** 缺少腰围或臀围时不计算腰臀比，也不判定风险. */
  @Test
  void calculate_missingHip_skipsWaistHipRatio() {
    BodyProfile profile = profile(Gender.MALE, 1994, "176", measurement("80.0", "90", null));

    BodyMetrics metrics = calculator.calculate(profile, YEAR_2026);

    assertThat(metrics.waistHipRatio()).isNull();
    assertThat(metrics.waistHipRiskHigh()).isFalse();
  }

  /**
   * 构造轻度活动、无伤病的测试档案.
   *
   * @param gender 性别.
   * @param birthYear 出生年份.
   * @param heightCm 身高字面量，单位 cm.
   * @param measurement 身体测量.
   * @return 测试档案.
   */
  private static BodyProfile profile(
      Gender gender, int birthYear, String heightCm, BodyMeasurement measurement) {
    return BodyProfile.create(
        1L,
        new PersonalInfo(gender, birthYear, new BigDecimal(heightCm)),
        measurement,
        measurement.weightKg(),
        new FitnessCondition(ActivityLevel.LIGHT, Set.of()));
  }

  /**
   * 构造不含体脂的身体测量.
   *
   * @param weightKg 体重字面量，单位 kg.
   * @param waistCm 腰围字面量，可为 null.
   * @param hipCm 臀围字面量，可为 null.
   * @return 身体测量.
   */
  private static BodyMeasurement measurement(String weightKg, String waistCm, String hipCm) {
    return new BodyMeasurement(
        new BigDecimal(weightKg), null, decimalOrNull(waistCm), decimalOrNull(hipCm));
  }

  /**
   * 把可空字面量转为 BigDecimal.
   *
   * @param literal 数值字面量，可为 null.
   * @return 对应数值；入参为 null 时返回 null.
   */
  private static BigDecimal decimalOrNull(String literal) {
    return literal == null ? null : new BigDecimal(literal);
  }
}
