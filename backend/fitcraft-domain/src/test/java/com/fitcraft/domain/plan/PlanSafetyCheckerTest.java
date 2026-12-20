package com.fitcraft.domain.plan;

import static com.fitcraft.domain.training.WorkoutType.CARDIO;
import static com.fitcraft.domain.training.WorkoutType.CORE;
import static com.fitcraft.domain.training.WorkoutType.FULL_BODY;
import static com.fitcraft.domain.training.WorkoutType.HIIT;
import static com.fitcraft.domain.training.WorkoutType.LOWER;
import static com.fitcraft.domain.training.WorkoutType.LOW_CARDIO;
import static com.fitcraft.domain.training.WorkoutType.REST;
import static com.fitcraft.domain.training.WorkoutType.STRETCH;
import static com.fitcraft.domain.training.WorkoutType.UPPER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.util.Collections;
import org.junit.jupiter.api.Test;

/**
 * {@link PlanSafetyChecker} 的 9 项检查测试，人设与内置方案的期望值取自原型 engine.js#validateCustomPlan.
 *
 * @author wbh.
 * @since 2026/12/16 22:38:15.
 */
class PlanSafetyCheckerTest {

  /** 被测检查器. */
  private final PlanSafetyChecker checker = new PlanSafetyChecker();

  /** 林晚执行温和减脂：全部通过，满分，预计 20 周达成. */
  @Test
  void check_linWanGentleCut_allPassed() {
    PlanCheckResult result = checker.check(PlanFixtures.gentleCut(), PlanFixtures.linWan());

    assertThat(result.status()).isEqualTo(CheckStatus.SAFE);
    assertThat(result.score()).isEqualTo(100);
    assertThat(result.trainingDayKcal()).isEqualTo(1594);
    assertThat(result.restDayKcal()).isEqualTo(1364);
    assertThat(result.trainingDays()).isEqualTo(4);
    assertThat(result.estimatedWeeks()).isEqualTo(20);
    assertThat(result.issues())
        .singleElement()
        .satisfies(issue -> {
          assertThat(issue.code()).isEqualTo(PlanCheckCode.ALL_PASSED);
          assertThat(issue.detail()).isEqualTo("训练日 1594 kcal / 休息日 1364 kcal · 每周 4 练");
        });
    assertThat(result.suggestedSettings()).isEqualTo(PlanFixtures.gentleCut());
  }

  /** 林晚选大基数护膝：休息日 1334 kcal 低于底线 1341，拦截并建议缺口不超过 443. */
  @Test
  void check_restDayBelowSafeMin_blocksAndCapsDeficit() {
    PlanCheckResult result = checker.check(PlanFixtures.kneeSafe(), PlanFixtures.linWan());

    assertThat(result.status()).isEqualTo(CheckStatus.BLOCKED);
    assertThat(result.score()).isEqualTo(65);
    assertThat(result.issues())
        .singleElement()
        .satisfies(issue -> {
          assertThat(issue.code()).isEqualTo(PlanCheckCode.REST_DAY_BELOW_SAFE_MIN);
          assertThat(issue.title()).isEqualTo("休息日热量 (1334 kcal) 低于安全底线 (1341 kcal)");
          assertThat(issue.detail()).isEqualTo("基础缺口不应超过 443 kcal，否则易掉肌肉");
        });
    assertThat(result.suggestedSettings().deficitKcal()).isEqualTo(443);
    assertThat(result.allowsActivation()).isFalse();
  }

  /** 陈浩膝盖不适选含 HIIT 的方案：拦截，并把 HIIT 换成护膝有氧. */
  @Test
  void check_kneeInjuryWithHiit_blocksAndReplacesHiit() {
    PlanCheckResult result = checker.check(PlanFixtures.office30(), PlanFixtures.chenHao());

    assertThat(result.status()).isEqualTo(CheckStatus.BLOCKED);
    assertThat(result.score()).isEqualTo(70);
    assertThat(result.blockingTitles()).containsExactly("膝盖保护拦截：禁止高冲击 HIIT 跳跃");
    assertThat(result.suggestedSettings().schedule())
        .isEqualTo(WeeklySchedule.of(UPPER, LOW_CARDIO, REST, LOWER, LOW_CARDIO, REST, STRETCH));
  }

  /** 苏禾偏瘦选减脂：拦截，建议改为增肌与干净微盈余，缺口换成增肌预设. */
  @Test
  void check_underweightFatLoss_blocksAndSuggestsMuscleGain() {
    PlanCheckResult result = checker.check(PlanFixtures.gentleCut(), PlanFixtures.suHe());

    assertThat(result.status()).isEqualTo(CheckStatus.BLOCKED);
    assertThat(result.score()).isEqualTo(60);
    assertThat(result.issues()).extracting(PlanIssue::title).containsExactly("BMI 18 偏瘦，禁止开启减脂");
    assertThat(result.suggestedSettings().goal()).isEqualTo(PlanGoal.MUSCLE_GAIN);
    assertThat(result.suggestedSettings().dietStrategy()).isEqualTo(DietStrategy.LEAN_SURPLUS);
    assertThat(result.suggestedSettings().deficitKcal())
        .isEqualTo(PlanGoal.MUSCLE_GAIN.getPresetDeficitKcal());
  }

  /**
   * 苏禾选护膝燃脂：周降 0.6 超过上限但不到 1.35 倍，为黄色.
   *
   * <p>上限 = 49.5 × 1% = 0.495，按 HALF_UP 为 0.50；原型显示 0.49 是 JS 浮点数 toFixed 的误差.
   */
  @Test
  void check_rateSlightlyTooFast_warnsAmber() {
    PlanCheckResult result = checker.check(PlanFixtures.kneeSafe(), PlanFixtures.suHe());

    assertThat(result.score()).isEqualTo(46);
    assertThat(result.issues())
        .extracting(PlanIssue::code, PlanIssue::level)
        .containsExactly(
            tuple(PlanCheckCode.UNDERWEIGHT_FAT_LOSS, IssueLevel.RED),
            tuple(PlanCheckCode.WEEKLY_RATE_TOO_FAST, IssueLevel.AMBER));
    assertThat(result.issues().get(1).title()).isEqualTo("目标周降 0.6kg 过快（上限 0.5kg）");
  }

  /** 周降超过上限的 1.35 倍为红色拦截. */
  @Test
  void check_rateExtreme_blocks() {
    PlanSettings settings =
        PlanFixtures.fatLoss(
            DietStrategy.CARB_CYCLE,
            350,
            "1.5",
            WeeklySchedule.of(UPPER, CARDIO, REST, LOWER, CORE, REST, STRETCH));

    PlanCheckResult result = checker.check(settings, PlanFixtures.linWan());

    assertThat(result.status()).isEqualTo(CheckStatus.BLOCKED);
    assertThat(result.score()).isEqualTo(75);
    assertThat(result.suggestedSettings().weeklyRateKg()).isEqualByComparingTo("0.61");
  }

  /** 碳水循环只有 2 个训练日：黄色提醒，建议改用均衡控卡. */
  @Test
  void check_carbCycleFewTrainingDays_suggestsBalanced() {
    PlanSettings settings =
        PlanFixtures.fatLoss(
            DietStrategy.CARB_CYCLE,
            350,
            "0.45",
            WeeklySchedule.of(UPPER, REST, REST, LOWER, REST, REST, STRETCH));

    PlanCheckResult result = checker.check(settings, PlanFixtures.linWan());

    assertThat(result.status()).isEqualTo(CheckStatus.WARN);
    assertThat(result.issues())
        .extracting(PlanIssue::code)
        .containsExactly(PlanCheckCode.CARB_CYCLE_FEW_TRAINING_DAYS);
    assertThat(result.suggestedSettings().dietStrategy()).isEqualTo(DietStrategy.BALANCED);
  }

  /** 每周 7 天都训练：拦截，周三改休息、周日改拉伸. */
  @Test
  void check_noRestDay_blocksAndInsertsRest() {
    PlanSettings settings =
        PlanFixtures.fatLoss(
            DietStrategy.BALANCED,
            350,
            "0.45",
            WeeklySchedule.of(UPPER, CARDIO, CORE, LOWER, CARDIO, CORE, CARDIO));

    PlanCheckResult result = checker.check(settings, PlanFixtures.linWan());

    assertThat(result.blockingTitles()).containsExactly("每周 7 天无休息日");
    assertThat(result.suggestedSettings().schedule())
        .isEqualTo(WeeklySchedule.of(UPPER, CARDIO, REST, LOWER, CARDIO, CORE, STRETCH));
  }

  /** 每周训练少于 2 天：黄色提醒，周一补上肢、周四补下肢. */
  @Test
  void check_tooFewTrainingDays_addsStrengthDays() {
    PlanSettings settings =
        PlanFixtures.fatLoss(DietStrategy.BALANCED, 350, "0.45", WeeklySchedule.restEveryDay());

    PlanCheckResult result = checker.check(settings, PlanFixtures.linWan());

    assertThat(result.status()).isEqualTo(CheckStatus.WARN);
    assertThat(result.issues())
        .extracting(PlanIssue::code)
        .containsExactly(PlanCheckCode.TOO_FEW_TRAINING_DAYS);
    assertThat(result.suggestedSettings().schedule())
        .isEqualTo(WeeklySchedule.of(UPPER, REST, REST, LOWER, REST, REST, REST));
  }

  /** 下肢连练两天：黄色提醒，第二天换成上肢. */
  @Test
  void check_consecutiveLowerDays_swapsSecondDay() {
    PlanSettings settings =
        PlanFixtures.fatLoss(
            DietStrategy.BALANCED,
            350,
            "0.45",
            WeeklySchedule.of(LOWER, LOWER, REST, UPPER, CORE, REST, STRETCH));

    PlanCheckResult result = checker.check(settings, PlanFixtures.linWan());

    assertThat(result.issues())
        .extracting(PlanIssue::code)
        .containsExactly(PlanCheckCode.CONSECUTIVE_MAJOR_MUSCLE);
    assertThat(result.suggestedSettings().schedule().days().get(1)).isEqualTo(UPPER);
  }

  /** 全身力量和上下肢分化有重复肌群，周日和次周周一也要检查. */
  @Test
  void check_fullBodyAcrossWeeks_warnsAndSeparates() {
    PlanSettings settings =
        PlanFixtures.fatLoss(
            DietStrategy.BALANCED,
            200,
            "0.20",
            WeeklySchedule.of(UPPER, REST, CARDIO, REST, LOWER, REST, FULL_BODY));

    PlanCheckResult result = checker.check(settings, PlanFixtures.linWan());

    assertThat(result.issues())
        .extracting(PlanIssue::code)
        .containsExactly(PlanCheckCode.CONSECUTIVE_MAJOR_MUSCLE);
    assertThat(result.suggestedSettings().schedule().days().getFirst()).isEqualTo(CORE);
  }

  /** 一周每天练全身时，修正连练不能覆盖已补的休息日或拉伸日. */
  @Test
  void check_everyDayFullBody_keepsRecoveryDays() {
    PlanSettings settings =
        PlanFixtures.starter().toBuilder()
            .schedule(
                new WeeklySchedule(Collections.nCopies(WeeklySchedule.DAYS_PER_WEEK, FULL_BODY)))
            .build();

    PlanCheckResult result = checker.check(settings, PlanFixtures.linWan());

    assertThat(result.suggestedSettings().schedule().days()).contains(REST, STRETCH, FULL_BODY);
  }

  /** 单次训练超过 90 分钟：黄色提醒，修正为 45 分钟. */
  @Test
  void check_longSession_suggests45Minutes() {
    PlanSettings settings = PlanFixtures.gentleCut().toBuilder().sessionMinutes(100).build();

    PlanCheckResult result = checker.check(settings, PlanFixtures.linWan());

    assertThat(result.issues())
        .extracting(PlanIssue::code)
        .containsExactly(PlanCheckCode.SESSION_TOO_LONG);
    assertThat(result.suggestedSettings().sessionMinutes()).isEqualTo(45);
  }

  /** 多项严重问题叠加时得分不低于 25. */
  @Test
  void check_manyIssues_scoreFloorsAt25() {
    PlanSettings settings =
        PlanSettings.builder()
            .goal(PlanGoal.FAT_LOSS)
            .dietStrategy(DietStrategy.CARB_CYCLE)
            .deficitKcal(1100)
            .weeklyRateKg(new BigDecimal("1.5"))
            .sessionMinutes(120)
            .schedule(new WeeklySchedule(Collections.nCopies(WeeklySchedule.DAYS_PER_WEEK, HIIT)))
            .build();

    PlanCheckResult result = checker.check(settings, PlanFixtures.chenHao());

    assertThat(result.score()).isEqualTo(25);
    assertThat(result.issues())
        .extracting(PlanIssue::code)
        .containsExactly(
            PlanCheckCode.REST_DAY_BELOW_SAFE_MIN,
            PlanCheckCode.WEEKLY_RATE_TOO_FAST,
            PlanCheckCode.NO_REST_DAY,
            PlanCheckCode.KNEE_HIGH_IMPACT,
            PlanCheckCode.SESSION_TOO_LONG);
  }
}
