package com.fitcraft.domain.plan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitcraft.domain.nutrition.MealSlot;
import com.fitcraft.domain.training.WorkoutType;
import java.time.DayOfWeek;
import org.junit.jupiter.api.Test;

/**
 * {@link DayTargetCalculator} 的口径测试，期望值取自原型 engine.js#calcDayTargets 对相同人设与方案的计算结果.
 *
 * @author wbh.
 * @since 2026/12/16 22:34:40.
 */
class DayTargetCalculatorTest {

  /** 被测计算器. */
  private final DayTargetCalculator calculator = new DayTargetCalculator();

  /** 林晚执行温和减脂，周一上肢训练日：碳水循环训练日缺口减少 100，碳水占 50%. */
  @Test
  void calculate_carbCycleTrainingDay_matchesPrototype() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(),
            PlanFixtures.gentleCut(),
            DayCondition.planned(DayOfWeek.MONDAY));

    assertThat(targets.scheduledWorkout()).isEqualTo(WorkoutType.UPPER);
    assertThat(targets.trainingDay()).isTrue();
    assertThat(targets.dietTag()).isEqualTo("训练日 · 中高碳供能");
    assertThat(targets.dayDeficitKcal()).isEqualTo(250);
    assertThat(targets.targetKcal()).isEqualTo(1594);
    assertThat(targets.proteinG()).isEqualTo(101);
    assertThat(targets.carbsG()).isEqualTo(199);
    assertThat(targets.fatG()).isEqualTo(44);
    assertThat(targets.fiberG()).isEqualTo(25);
    assertThat(targets.adjustmentNote()).isNull();
  }

  /** 林晚周三休息日：碳水循环休息日缺口增加 130，碳水降到 30%. */
  @Test
  void calculate_carbCycleRestDay_matchesPrototype() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(),
            PlanFixtures.gentleCut(),
            DayCondition.planned(DayOfWeek.WEDNESDAY));

    assertThat(targets.trainingDay()).isFalse();
    assertThat(targets.dietTag()).isEqualTo("休息日 · 低碳燃脂");
    assertThat(targets.dayDeficitKcal()).isEqualTo(480);
    assertThat(targets.targetKcal()).isEqualTo(1364);
    assertThat(targets.carbsG()).isEqualTo(102);
    assertThat(targets.fatG()).isEqualTo(61);
  }

  /** 周日拉伸计为休息日. */
  @Test
  void calculate_stretchDay_countsAsRestDay() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(),
            PlanFixtures.gentleCut(),
            DayCondition.planned(DayOfWeek.SUNDAY));

    assertThat(targets.scheduledWorkout()).isEqualTo(WorkoutType.STRETCH);
    assertThat(targets.trainingDay()).isFalse();
    assertThat(targets.targetKcal()).isEqualTo(1364);
  }

  /** 陈浩执行护膝燃脂，大基数蛋白系数取 1.45 g/kg，男性膳食纤维 28g. */
  @Test
  void calculate_obeseMale_usesLowerProteinFactor() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.chenHao(),
            PlanFixtures.kneeSafe(),
            DayCondition.planned(DayOfWeek.MONDAY));

    assertThat(targets.dietTag()).isEqualTo("训练日 · 均衡供能");
    assertThat(targets.targetKcal()).isEqualTo(2108);
    assertThat(targets.proteinG()).isEqualTo(133);
    assertThat(targets.carbsG()).isEqualTo(232);
    assertThat(targets.fatG()).isEqualTo(72);
    assertThat(targets.fiberG()).isEqualTo(28);
  }

  /** 苏禾执行增肌，训练日为 320 kcal 盈余，蛋白系数 1.8 g/kg. */
  @Test
  void calculate_muscleGainTrainingDay_hasSurplus() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.suHe(), PlanFixtures.leanBulk(), DayCondition.planned(DayOfWeek.MONDAY));

    assertThat(targets.dayDeficitKcal()).isEqualTo(-320);
    assertThat(targets.targetKcal()).isEqualTo(2261);
    assertThat(targets.proteinG()).isEqualTo(89);
    assertThat(targets.carbsG()).isEqualTo(283);
    assertThat(targets.fatG()).isEqualTo(86);
  }

  /** 生理期缺口收窄到 100 kcal，训练建议换成拉伸，并给出说明. */
  @Test
  void calculate_period_capsDeficitAndSuggestsStretch() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(),
            PlanFixtures.gentleCut(),
            new DayCondition(DayOfWeek.TUESDAY, Readiness.PERIOD, false));

    assertThat(targets.dayDeficitKcal()).isEqualTo(100);
    assertThat(targets.targetKcal()).isEqualTo(1744);
    assertThat(targets.carbsG()).isEqualTo(218);
    assertThat(targets.fatG()).isEqualTo(52);
    assertThat(targets.scheduledWorkout()).isEqualTo(WorkoutType.CARDIO);
    assertThat(targets.recommendedWorkout()).isEqualTo(WorkoutType.STRETCH);
    assertThat(targets.adjustmentNote()).isEqualTo(Readiness.PERIOD.getNote());
  }

  /** 疲惫时改做拉伸，完成后只回补拉伸消耗的 45%（原型按排期训练回补，这里修正为按实际执行）. */
  @Test
  void calculate_tiredWorkoutDone_creditsStretchBurnOnly() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(),
            PlanFixtures.gentleCut(),
            new DayCondition(DayOfWeek.MONDAY, Readiness.TIRED, true));

    assertThat(targets.dayDeficitKcal()).isEqualTo(150);
    assertThat(targets.extraBurnKcal()).isEqualTo(WorkoutType.STRETCH.getEnergyKcal());
    assertThat(targets.targetKcal()).isEqualTo(1728);
  }

  /** 正常状态完成排期训练后，回补训练消耗的 45%. */
  @Test
  void calculate_workoutDone_creditsPartOfBurn() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(),
            PlanFixtures.gentleCut(),
            new DayCondition(DayOfWeek.MONDAY, Readiness.ENERGETIC, true));

    assertThat(targets.extraBurnKcal()).isEqualTo(245);
    assertThat(targets.targetKcal()).isEqualTo(1594 + 110);
  }

  /** 未启用方案时按均衡控卡、缺口 350、全天休息计算，与原型无方案时一致. */
  @Test
  void calculate_withoutPlan_usesBalancedRestDefaults() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(),
            PlanSettings.withoutPlan(),
            DayCondition.planned(DayOfWeek.MONDAY));

    assertThat(targets.dietTag()).isEqualTo("休息日 · 温和控卡");
    assertThat(targets.dayDeficitKcal()).isEqualTo(410);
    assertThat(targets.targetKcal()).isEqualTo(1434);
    assertThat(targets.carbsG()).isEqualTo(143);
    assertThat(targets.fatG()).isEqualTo(51);
  }

  /** BMI 偏瘦时护栏取消热量缺口. */
  @Test
  void calculate_underweight_cancelsDeficit() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.suHe(), PlanFixtures.gentleCut(), DayCondition.planned(DayOfWeek.MONDAY));

    assertThat(targets.dayDeficitKcal()).isZero();
    assertThat(targets.targetKcal()).isEqualTo(1941);
    assertThat(targets.adjustmentNote()).isEqualTo("BMI 偏低，系统护栏已取消热量缺口。");
  }

  /** 缺口过大时目标热量不低于安全底线. */
  @Test
  void calculate_hugeDeficit_floorsAtSafeMin() {
    PlanSettings settings =
        PlanFixtures.fatLoss(DietStrategy.BALANCED, 1100, "0.5", WeeklySchedule.restEveryDay());

    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(), settings, DayCondition.planned(DayOfWeek.MONDAY));

    assertThat(targets.targetKcal()).isEqualTo(1341);
  }

  /** 四餐预算按 28%、37%、25%、10% 分配. */
  @Test
  void calculate_mealBudgets_splitByRatio() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(),
            PlanFixtures.gentleCut(),
            DayCondition.planned(DayOfWeek.MONDAY));

    assertThat(targets.mealBudgets())
        .extracting(MealBudget::slot, MealBudget::energyKcal)
        .containsExactly(
            tuple(MealSlot.BREAKFAST, 446),
            tuple(MealSlot.LUNCH, 590),
            tuple(MealSlot.DINNER, 399),
            tuple(MealSlot.SNACK, 159));
  }

  /** 陈浩膝盖不适，排期周二 HIIT：当天改为护膝有氧，饮食仍按训练日，并说明替换原因. */
  @Test
  void calculate_kneeRiskOnHiitDay_swapsToLowCardio() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.chenHao(),
            PlanFixtures.office30(),
            DayCondition.planned(DayOfWeek.TUESDAY));

    assertThat(targets.scheduledWorkout()).isEqualTo(WorkoutType.HIIT);
    assertThat(targets.recommendedWorkout()).isEqualTo(WorkoutType.LOW_CARDIO);
    assertThat(targets.trainingDay()).isTrue();
    assertThat(targets.adjustmentNote()).contains("护膝有氧");
  }

  /** 陈浩完成替换后的护膝有氧：按护膝有氧 235 kcal 计入消耗，目标 2558 − 350 + 106 = 2314. */
  @Test
  void calculate_kneeRiskWorkoutDone_creditsLowCardioBurn() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.chenHao(),
            PlanFixtures.office30(),
            new DayCondition(DayOfWeek.TUESDAY, Readiness.NORMAL, true));

    assertThat(targets.extraBurnKcal()).isEqualTo(235);
    assertThat(targets.targetKcal()).isEqualTo(2314);
  }

  /** 陈浩在 HIIT 日疲惫：改做拉伸，只提示疲惫恢复，不再提示膝关节替换. */
  @Test
  void calculate_kneeRiskAndTired_prefersStretchWithReadinessNote() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.chenHao(),
            PlanFixtures.office30(),
            new DayCondition(DayOfWeek.TUESDAY, Readiness.TIRED, false));

    assertThat(targets.recommendedWorkout()).isEqualTo(WorkoutType.STRETCH);
    assertThat(targets.adjustmentNote()).isEqualTo(Readiness.TIRED.getNote());
  }

  /** 林晚没有膝关节风险：HIIT 照常执行，没有调整说明. */
  @Test
  void calculate_noKneeRiskOnHiitDay_keepsHiit() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWan(),
            PlanFixtures.office30(),
            DayCondition.planned(DayOfWeek.TUESDAY));

    assertThat(targets.recommendedWorkout()).isEqualTo(WorkoutType.HIIT);
    assertThat(targets.adjustmentNote()).isNull();
  }

  /** 林晚腰椎敏感，排期周二 HIIT：改为护膝有氧，说明写腰椎保护而不是膝关节保护. */
  @Test
  void calculate_lumbarOnHiitDay_swapsToLowCardioWithLumbarNote() {
    DayTargets targets =
        calculator.calculate(
            PlanFixtures.linWanWithLumbar(),
            PlanFixtures.office30(),
            DayCondition.planned(DayOfWeek.TUESDAY));

    assertThat(targets.recommendedWorkout()).isEqualTo(WorkoutType.LOW_CARDIO);
    assertThat(targets.adjustmentNote()).startsWith("腰椎保护");
  }
}
