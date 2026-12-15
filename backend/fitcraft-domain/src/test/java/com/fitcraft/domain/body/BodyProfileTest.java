package com.fitcraft.domain.body;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitcraft.domain.shared.BusinessException;
import java.math.BigDecimal;
import java.time.Year;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@link BodyProfile} 及其值对象的不变量测试.
 *
 * @author wbh.
 * @since 2026/12/15 05:21:40.
 */
class BodyProfileTest {

  /** 固定的当前年份. */
  private static final Year YEAR_2026 = Year.of(2026);

  /** 合法的个人信息. */
  private static final PersonalInfo INFO =
      new PersonalInfo(Gender.FEMALE, 1999, new BigDecimal("164"));

  /** 合法的活动条件. */
  private static final FitnessCondition CONDITION =
      new FitnessCondition(ActivityLevel.LIGHT, Set.of(Injury.KNEE));

  /** 建档时建档体重取本次测量体重. */
  @Test
  void create_validInput_recordsStartWeight() {
    BodyProfile profile =
        BodyProfile.create(1L, INFO, weight("61.2"), new BigDecimal("55"), CONDITION);

    assertThat(profile.getId()).isNull();
    assertThat(profile.getStartWeightKg()).isEqualByComparingTo("61.2");
    assertThat(profile.getCondition().has(Injury.KNEE)).isTrue();
  }

  /** 修改档案不覆盖建档体重. */
  @Test
  void update_newWeight_keepsStartWeight() {
    BodyProfile profile =
        BodyProfile.create(1L, INFO, weight("61.2"), new BigDecimal("55"), CONDITION);

    profile.update(INFO, weight("59.8"), new BigDecimal("54"), CONDITION);

    assertThat(profile.getMeasurement().weightKg()).isEqualByComparingTo("59.8");
    assertThat(profile.getStartWeightKg()).isEqualByComparingTo("61.2");
    assertThat(profile.getTargetWeightKg()).isEqualByComparingTo("54");
  }

  /** 目标体重越界时拒绝建档，提示语带字段名和合理范围. */
  @Test
  void create_targetWeightOutOfRange_throwsBusinessException() {
    assertThatThrownBy(
            () -> BodyProfile.create(1L, INFO, weight("61.2"), new BigDecimal("20"), CONDITION))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("目标体重(kg)")
        .hasMessageContaining("30~250");
  }

  /** 体重越界时拒绝构造测量值. */
  @Test
  void measurement_weightOutOfRange_throwsBusinessException() {
    assertThatThrownBy(() -> weight("251"))
        .isInstanceOf(BusinessException.class)
        .extracting(e -> ((BusinessException) e).getErrorCode())
        .isEqualTo(BodyErrorCode.MEASUREMENT_OUT_OF_RANGE);
  }

  /** 测量值统一保留 1 位小数，与落库精度一致. */
  @Test
  void measurement_extraDecimals_roundedToOneDecimal() {
    BodyMeasurement measurement =
        new BodyMeasurement(new BigDecimal("61.25"), null, new BigDecimal("74"), null);

    assertThat(measurement.weightKg()).isEqualTo(new BigDecimal("61.3"));
    assertThat(measurement.waistCm()).isEqualTo(new BigDecimal("74.0"));
    assertThat(measurement.bodyFatPct()).isNull();
  }

  /** 身高与目标体重同样按 1 位小数保存. */
  @Test
  void create_integerInput_storedWithOneDecimal() {
    BodyProfile profile =
        BodyProfile.create(1L, INFO, weight("61.2"), new BigDecimal("55"), CONDITION);

    assertThat(profile.getPersonalInfo().heightCm()).isEqualTo(new BigDecimal("164.0"));
    assertThat(profile.getTargetWeightKg()).isEqualTo(new BigDecimal("55.0"));
  }

  /** 年龄落在 14–80 岁两端时可以建档. */
  @Test
  void personalInfoOf_ageAtBoundary_accepted() {
    assertThat(
            PersonalInfo.of(Gender.MALE, 2012, new BigDecimal("170"), YEAR_2026).ageAt(YEAR_2026))
        .isEqualTo(14);
    assertThat(
            PersonalInfo.of(Gender.MALE, 1946, new BigDecimal("170"), YEAR_2026).ageAt(YEAR_2026))
        .isEqualTo(80);
  }

  /** 年龄小于 14 岁时拒绝. */
  @Test
  void personalInfoOf_tooYoung_throwsBusinessException() {
    assertThatThrownBy(() -> PersonalInfo.of(Gender.MALE, 2013, new BigDecimal("170"), YEAR_2026))
        .isInstanceOf(BusinessException.class)
        .extracting(e -> ((BusinessException) e).getErrorCode())
        .isEqualTo(BodyErrorCode.AGE_OUT_OF_RANGE);
  }

  /** 伤病集合为 null 时视为无伤病. */
  @Test
  void fitnessCondition_nullInjuries_treatedAsEmpty() {
    FitnessCondition condition = new FitnessCondition(ActivityLevel.SEDENTARY, null);

    assertThat(condition.injuries()).isEmpty();
  }

  /**
   * 构造只有体重的测量值.
   *
   * @param weightKg 体重字面量，单位 kg.
   * @return 身体测量.
   */
  private static BodyMeasurement weight(String weightKg) {
    return new BodyMeasurement(new BigDecimal(weightKg), null, null, null);
  }
}
