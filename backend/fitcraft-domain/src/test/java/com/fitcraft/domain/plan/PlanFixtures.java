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
import static com.fitcraft.domain.training.WorkoutType.WALK;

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
import java.util.Set;

/**
 * 共用原型人设、旧版内置方案参数与 V18 新版课程，旧版保留用于回归用户快照.
 *
 * @author wbh.
 * @since 2026/12/16 22:31:10.
 */
final class PlanFixtures {

  /** 计算年龄所用的年份，与人设年龄对应. */
  private static final Year YEAR_2026 = Year.of(2026);

  /** 基础代谢计算. */
  private static final MetabolismCalculator METABOLISM = new MetabolismCalculator();

  /** 测试辅助类不允许实例化. */
  private PlanFixtures() {}

  /**
   * 林晚：27 岁女性、164cm、61.2kg、目标 55kg、轻度活动；TDEE 1844，安全底线 1341.
   *
   * @return 身体状况.
   */
  static BodySnapshot linWan() {
    return snapshot(
        info(Gender.FEMALE, 1999, "164"),
        "61.2",
        "55.0",
        new FitnessCondition(ActivityLevel.LIGHT, Set.of()));
  }

  /**
   * 林晚的数据加上腰椎敏感，用于验证腰椎保护.
   *
   * @return 身体状况.
   */
  static BodySnapshot linWanWithLumbar() {
    return snapshot(
        info(Gender.FEMALE, 1999, "164"),
        "61.2",
        "55.0",
        new FitnessCondition(ActivityLevel.LIGHT, Set.of(Injury.LUMBAR)));
  }

  /**
   * 陈浩：32 岁男性、176cm、91.5kg、目标 78kg、膝盖不适；BMI 29.5 大基数，TDEE 2558，安全底线 1860.
   *
   * @return 身体状况.
   */
  static BodySnapshot chenHao() {
    return snapshot(
        info(Gender.MALE, 1994, "176"),
        "91.5",
        "78.0",
        new FitnessCondition(ActivityLevel.LIGHT, Set.of(Injury.KNEE)));
  }

  /**
   * 体重取建档上限 250kg 的大基数男性（其余同陈浩），用来验证缩放到上限 2 倍的餐单.
   *
   * @return 身体状况.
   */
  static BodySnapshot heaviest() {
    return snapshot(
        info(Gender.MALE, 1994, "176"),
        "250.0",
        "120.0",
        new FitnessCondition(ActivityLevel.LIGHT, Set.of(Injury.KNEE)));
  }

  /**
   * 苏禾：24 岁女性、166cm、49.5kg、目标 53kg、中度活动；BMI 18.0 偏瘦，TDEE 1941.
   *
   * @return 身体状况.
   */
  static BodySnapshot suHe() {
    return snapshot(
        info(Gender.FEMALE, 2002, "166"),
        "49.5",
        "53.0",
        new FitnessCondition(ActivityLevel.MODERATE, Set.of()));
  }

  /**
   * 28天科学温和减脂：碳水循环、缺口 350、周降 0.45.
   *
   * @return 方案参数.
   */
  static PlanSettings gentleCut() {
    return fatLoss(
        DietStrategy.CARB_CYCLE,
        350,
        "0.45",
        WeeklySchedule.of(UPPER, CARDIO, REST, LOWER, CORE, REST, STRETCH));
  }

  /**
   * 28天大基数护膝燃脂：均衡控卡、缺口 450、周降 0.6.
   *
   * @return 方案参数.
   */
  static PlanSettings kneeSafe() {
    return fatLoss(
        DietStrategy.BALANCED,
        450,
        "0.6",
        WeeklySchedule.of(UPPER, LOW_CARDIO, REST, CORE, LOW_CARDIO, REST, STRETCH));
  }

  /**
   * 职场30分钟高效塑形：16+8 轻断食、缺口 350、每周两次 HIIT.
   *
   * @return 方案参数.
   */
  static PlanSettings office30() {
    return fatLoss(
        DietStrategy.FASTING_16_8,
        350,
        "0.5",
        WeeklySchedule.of(UPPER, HIIT, REST, LOWER, HIIT, REST, STRETCH));
  }

  /**
   * 居家无器械紧致塑形：均衡控卡、缺口 200、周降 0.25，目标为紧致塑形.
   *
   * @return 方案参数.
   */
  static PlanSettings homeTone() {
    return PlanSettings.builder()
        .goal(PlanGoal.RECOMP)
        .dietStrategy(DietStrategy.BALANCED)
        .deficitKcal(200)
        .weeklyRateKg(new BigDecimal("0.25"))
        .sessionMinutes(32)
        .schedule(WeeklySchedule.of(CORE, LOWER, REST, UPPER, STRETCH, CORE, REST))
        .build();
  }

  /**
   * 干净微增肌与线条重塑：干净微盈余，缺口与周降取增肌预设.
   *
   * @return 方案参数.
   */
  static PlanSettings leanBulk() {
    return PlanSettings.builder()
        .goal(PlanGoal.MUSCLE_GAIN)
        .dietStrategy(DietStrategy.LEAN_SURPLUS)
        .deficitKcal(-200)
        .weeklyRateKg(new BigDecimal("-0.2"))
        .sessionMinutes(45)
        .schedule(WeeklySchedule.of(UPPER, LOWER, REST, UPPER, LOWER, STRETCH, REST))
        .build();
  }

  /**
   * 每周两次全身力量，不设热量缺口.
   *
   * @return 起步方案参数.
   */
  static PlanSettings starter() {
    return PlanSettings.builder()
        .goal(PlanGoal.MAINTAIN)
        .dietStrategy(DietStrategy.STEADY)
        .sessionMinutes(FULL_BODY.getDurationMinutes())
        .schedule(WeeklySchedule.of(FULL_BODY, REST, REST, FULL_BODY, REST, REST, REST))
        .build();
  }

  /**
   * 短时减脂课，每周两次力量、一次步行.
   *
   * @return 短课方案参数.
   */
  static PlanSettings shortCut() {
    return fatLoss(
            DietStrategy.BALANCED,
            200,
            "0.20",
            WeeklySchedule.of(FULL_BODY, REST, WALK, REST, FULL_BODY, REST, REST))
        .toBuilder()
        .sessionMinutes(FULL_BODY.getDurationMinutes())
        .build();
  }

  /**
   * 稳步减脂每周两次全身力量，两次有氧.
   *
   * @return 稳步减脂方案参数.
   */
  static PlanSettings balancedCut() {
    return fatLoss(
            DietStrategy.BALANCED,
            300,
            "0.30",
            WeeklySchedule.of(FULL_BODY, CARDIO, REST, FULL_BODY, REST, CARDIO, REST))
        .toBuilder()
        .sessionMinutes(CARDIO.getDurationMinutes())
        .build();
  }

  /**
   * 居家方案按新版课表练习全身力量和核心.
   *
   * @return 居家力量塑形参数.
   */
  static PlanSettings homeStrength() {
    return homeTone().toBuilder()
        .sessionMinutes(CORE.getDurationMinutes())
        .schedule(WeeklySchedule.of(FULL_BODY, REST, CORE, REST, FULL_BODY, REST, REST))
        .build();
  }

  /**
   * 分化增肌沿用上下肢安排，时间按课表最长一节课给出.
   *
   * @return 上下肢增肌参数.
   */
  static PlanSettings splitGain() {
    return leanBulk().toBuilder().sessionMinutes(LOWER.getDurationMinutes()).build();
  }

  /**
   * 构造单次 40 分钟的减脂方案参数.
   *
   * @param strategy 饮食策略.
   * @param deficitKcal 基础缺口，单位 kcal.
   * @param weeklyRateKg 每周减重字面量，单位 kg.
   * @param schedule 每周排期.
   * @return 方案参数.
   */
  static PlanSettings fatLoss(
      DietStrategy strategy, int deficitKcal, String weeklyRateKg, WeeklySchedule schedule) {
    return PlanSettings.builder()
        .goal(PlanGoal.FAT_LOSS)
        .dietStrategy(strategy)
        .deficitKcal(deficitKcal)
        .weeklyRateKg(new BigDecimal(weeklyRateKg))
        .sessionMinutes(40)
        .schedule(schedule)
        .build();
  }

  /**
   * 构造身体状况.
   *
   * @param info 个人基础信息.
   * @param weightKg 体重字面量，单位 kg.
   * @param targetWeightKg 目标体重字面量，单位 kg.
   * @param condition 活动水平与伤病.
   * @return 身体状况.
   */
  private static BodySnapshot snapshot(
      PersonalInfo info, String weightKg, String targetWeightKg, FitnessCondition condition) {
    BodyProfile profile =
        BodyProfile.create(
            1L,
            info,
            new BodyMeasurement(new BigDecimal(weightKg), null, null, null),
            new BigDecimal(targetWeightKg),
            condition);
    return new BodySnapshot(profile, METABOLISM.calculate(profile, YEAR_2026));
  }

  /**
   * 构造个人基础信息.
   *
   * @param gender 性别.
   * @param birthYear 出生年份.
   * @param heightCm 身高字面量，单位 cm.
   * @return 个人基础信息.
   */
  private static PersonalInfo info(Gender gender, int birthYear, String heightCm) {
    return new PersonalInfo(gender, birthYear, new BigDecimal(heightCm));
  }
}
