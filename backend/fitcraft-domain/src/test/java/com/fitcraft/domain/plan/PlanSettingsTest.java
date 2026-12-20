package com.fitcraft.domain.plan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.training.WorkoutType;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link PlanSettings} 与 {@link WeeklySchedule} 的取值校验测试.
 *
 * @author wbh.
 * @since 2026/12/16 22:47:05.
 */
class PlanSettingsTest {

  /** 维持目标固定采用每日均衡，避免沿用减脂方案的休息日额外缺口. */
  @Test
  void constructor_maintenance_clearsDeficitAndCycle() {
    PlanSettings settings = PlanFixtures.gentleCut().toBuilder().goal(PlanGoal.MAINTAIN).build();

    assertThat(settings.deficitKcal()).isZero();
    assertThat(settings.weeklyRateKg()).isZero();
    assertThat(settings.dietStrategy()).isEqualTo(DietStrategy.STEADY);
  }

  /** 减脂缺口低于 150 kcal 时拒绝，提示语带字段名与范围. */
  @Test
  void create_fatLossDeficitTooSmall_throwsWithRange() {
    assertThatThrownBy(() -> PlanFixtures.gentleCut().toBuilder().deficitKcal(100).build())
        .isInstanceOf(BusinessException.class)
        .hasMessage("热量缺口(kcal)须在 150~1100 之间，当前为 100")
        .extracting(e -> ((BusinessException) e).getErrorCode())
        .isEqualTo(PlanErrorCode.SETTINGS_OUT_OF_RANGE);
  }

  /** 减脂周降统一为 2 位小数. */
  @Test
  void create_fatLossRate_normalizedToTwoDecimals() {
    PlanSettings settings =
        PlanFixtures.gentleCut().toBuilder().weeklyRateKg(new BigDecimal("0.456")).build();

    assertThat(settings.weeklyRateKg()).isEqualTo(new BigDecimal("0.46"));
  }

  /** 塑形目标忽略传入的缺口与周降，改用目标预设值. */
  @Test
  void create_recomp_usesGoalPresets() {
    PlanSettings settings =
        PlanFixtures.gentleCut().toBuilder()
            .goal(PlanGoal.RECOMP)
            .deficitKcal(900)
            .weeklyRateKg(null)
            .build();

    assertThat(settings.deficitKcal()).isEqualTo(200);
    assertThat(settings.weeklyRateKg()).isEqualByComparingTo("0.25");
  }

  /** 单次训练时长超过 120 分钟时拒绝. */
  @Test
  void create_sessionTooLong_throws() {
    assertThatThrownBy(() -> PlanFixtures.gentleCut().toBuilder().sessionMinutes(150).build())
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("单次训练时长(分钟)须在 15~120 之间");
  }

  /** 排期不足 7 天时拒绝. */
  @Test
  void schedule_sixDays_throws() {
    List<WorkoutType> sixDays =
        List.of(
            WorkoutType.UPPER,
            WorkoutType.REST,
            WorkoutType.LOWER,
            WorkoutType.REST,
            WorkoutType.CORE,
            WorkoutType.REST);

    assertThatThrownBy(() -> new WeeklySchedule(sixDays))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("当前为 6 天");
  }
}
