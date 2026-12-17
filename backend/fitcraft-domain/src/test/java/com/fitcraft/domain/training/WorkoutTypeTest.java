package com.fitcraft.domain.training;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitcraft.domain.body.ActivityLevel;
import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.body.FitnessCondition;
import com.fitcraft.domain.body.Gender;
import com.fitcraft.domain.body.Injury;
import com.fitcraft.domain.body.MetabolismCalculator;
import com.fitcraft.domain.body.PersonalInfo;
import java.math.BigDecimal;
import java.time.Year;
import java.util.Arrays;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@link WorkoutType#adaptedFor} 伤病替换测试：膝盖不适或大基数（BMI ≥ 28）时高冲击训练改为护膝有氧.
 *
 * @author wbh.
 * @since 2026/12/17 00:18:30.
 */
class WorkoutTypeTest {

  /** 陈浩膝盖不适：HIIT 改为护膝有氧. */
  @Test
  void adaptedFor_kneeInjury_swapsHiitToLowCardio() {
    BodySnapshot chenHao = snapshot("91.5", Set.of(Injury.KNEE));

    assertThat(WorkoutType.HIIT.adaptedFor(chenHao)).isEqualTo(WorkoutType.LOW_CARDIO);
  }

  /** 体重 91.5kg、BMI 29.5 的大基数用户即使没有膝伤，也改为护膝有氧. */
  @Test
  void adaptedFor_obeseWithoutInjury_swapsHiitToLowCardio() {
    BodySnapshot obese = snapshot("91.5", Set.of());

    assertThat(obese.hasKneeRisk()).isTrue();
    assertThat(WorkoutType.HIIT.adaptedFor(obese)).isEqualTo(WorkoutType.LOW_CARDIO);
  }

  /** 体重 70kg、BMI 22.6 且无伤病：HIIT 不替换. */
  @Test
  void adaptedFor_noKneeRisk_keepsHiit() {
    BodySnapshot healthy = snapshot("70.0", Set.of());

    assertThat(healthy.hasKneeRisk()).isFalse();
    assertThat(WorkoutType.HIIT.adaptedFor(healthy)).isEqualTo(WorkoutType.HIIT);
  }

  /** 体重正常但腰椎敏感：HIIT 同样改为护膝有氧，避免跳跃落地冲击腰椎. */
  @Test
  void adaptedFor_lumbar_swapsHiitToLowCardio() {
    BodySnapshot lumbar = snapshot("70.0", Set.of(Injury.LUMBAR));

    assertThat(lumbar.hasKneeRisk()).isFalse();
    assertThat(WorkoutType.HIIT.adaptedFor(lumbar)).isEqualTo(WorkoutType.LOW_CARDIO);
  }

  /** 有膝关节风险时，非高冲击训练都保持不变. */
  @Test
  void adaptedFor_kneeRiskNonImpactTypes_unchanged() {
    BodySnapshot chenHao = snapshot("91.5", Set.of(Injury.KNEE));

    Arrays.stream(WorkoutType.values())
        .filter(type -> !type.isHighImpact())
        .forEach(type -> assertThat(type.adaptedFor(chenHao)).isEqualTo(type));
  }

  /**
   * 构造身高 176cm、1994 年生男性的身体状况.
   *
   * @param weightKg 体重.
   * @param injuries 伤病.
   * @return 身体状况.
   */
  private static BodySnapshot snapshot(String weightKg, Set<Injury> injuries) {
    BodyProfile profile =
        BodyProfile.create(
            1L,
            new PersonalInfo(Gender.MALE, 1994, new BigDecimal("176")),
            new BodyMeasurement(new BigDecimal(weightKg), null, null, null),
            new BigDecimal("78.0"),
            new FitnessCondition(ActivityLevel.LIGHT, injuries));
    return new BodySnapshot(profile, new MetabolismCalculator().calculate(profile, Year.of(2026)));
  }
}
