package com.fitcraft.domain.plan;

import com.fitcraft.domain.body.BmiLevel;
import com.fitcraft.domain.body.BodyMetrics;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.nutrition.MealSlot;
import com.fitcraft.domain.training.WorkoutType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 每日目标计算领域服务：由身体状况、方案参数与当日条件算出当天的热量、三大营养素与四餐预算.
 *
 * <p>口径与原型 {@code engine.js#calcDayTargets} 一致，两处差异：疲惫或生理期改做拉伸时，完成训练只计拉伸的消耗（原型仍按排期的训练计算）；
 * 膝关节需要保护或腰椎敏感时当天的高冲击训练改为护膝有氧并按护膝有氧计消耗（原型只在方案把关时拦截膝关节风险，执行中不替换，也没有腰椎规则）. 无状态纯计算，由启动模块注册为单例 Bean.
 *
 * @author wbh.
 * @since 2026/12/16 22:08:30.
 */
public final class DayTargetCalculator {

  /** 已完成训练的消耗中可以吃回来的比例. */
  private static final BigDecimal EXTRA_BURN_CREDIT = new BigDecimal("0.45");

  /** 增肌目标的蛋白质系数，单位 g/kg. */
  private static final BigDecimal PROTEIN_PER_KG_MUSCLE_GAIN = new BigDecimal("1.8");

  /** 大基数（BMI ≥ 28）的蛋白质系数，单位 g/kg. */
  private static final BigDecimal PROTEIN_PER_KG_OBESE = new BigDecimal("1.45");

  /** 其余情况的蛋白质系数，单位 g/kg. */
  private static final BigDecimal PROTEIN_PER_KG_DEFAULT = new BigDecimal("1.65");

  /** 每克蛋白质或碳水的能量，单位 kcal. */
  private static final int KCAL_PER_GRAM_PROTEIN_OR_CARBS = 4;

  /** 每克脂肪的能量，单位 kcal. */
  private static final int KCAL_PER_GRAM_FAT = 9;

  /** 脂肪目标的绝对下限，单位 g. */
  private static final int MIN_FAT_G = 36;

  /** 脂肪目标的体重系数下限，单位 g/kg. */
  private static final BigDecimal MIN_FAT_G_PER_KG = new BigDecimal("0.65");

  /** 脂肪被抬到下限后碳水的最低值，单位 g. */
  private static final int MIN_CARBS_G = 70;

  /** 男性每日膳食纤维目标，单位 g. */
  private static final int FIBER_G_MALE = 28;

  /** 女性每日膳食纤维目标，单位 g. */
  private static final int FIBER_G_FEMALE = 25;

  /** BMI 偏瘦时取消缺口的说明. */
  private static final String UNDERWEIGHT_NOTE = "BMI 偏低，系统护栏已取消热量缺口。";

  /** 膝关节保护替换训练时的说明. */
  private static final String KNEE_SWAP_NOTE = "膝关节保护：今日高冲击训练已替换为护膝有氧，全程零跳跃。";

  /** 腰椎保护替换训练时的说明. */
  private static final String LUMBAR_SWAP_NOTE = "腰椎保护：今日高冲击训练已替换为护膝有氧，避免跳跃落地冲击腰椎。";

  /**
   * 按周一到周日预估标准状态下的目标，方案预览与排餐共用，不提前计入打卡消耗.
   *
   * @param body 身体状况.
   * @param settings 方案参数.
   * @return 一周练吃目标.
   */
  public List<DayTargets> plannedWeek(BodySnapshot body, PlanSettings settings) {
    return Arrays.stream(DayOfWeek.values())
        .map(day -> calculate(body, settings, DayCondition.planned(day)))
        .toList();
  }

  /**
   * 计算某一天的练与吃目标.
   *
   * @param body 身体状况.
   * @param settings 方案参数；未启用方案时传 {@link PlanSettings#withoutPlan()}.
   * @param condition 当日条件.
   * @return 当日目标.
   */
  public DayTargets calculate(BodySnapshot body, PlanSettings settings, DayCondition condition) {
    BodyMetrics metrics = body.metrics();
    WorkoutType scheduled = settings.schedule().on(condition.dayOfWeek());
    boolean trainingDay = scheduled.isTrainingDay();
    DietDayRule rule = settings.dietStrategy().ruleFor(trainingDay);
    Readiness readiness = condition.readiness();

    int readinessDeficit =
        capByReadiness(settings.deficitKcal() + rule.deficitDeltaKcal(), readiness);
    boolean underweightGuard = metrics.bmiLevel() == BmiLevel.UNDERWEIGHT && readinessDeficit > 0;
    int dayDeficit = underweightGuard ? 0 : readinessDeficit;
    WorkoutType recommended = recommendWorkout(scheduled, readiness, body);
    int extraBurn = condition.workoutDone() ? recommended.getEnergyKcal() : 0;
    int targetKcal =
        Math.max(
            metrics.safeMinKcal(),
            metrics.tdeeKcal()
                - dayDeficit
                + roundToInt(EXTRA_BURN_CREDIT.multiply(kcal(extraBurn))));

    int protein = roundToInt(body.weightKg().multiply(proteinPerKg(settings.goal(), metrics)));
    int carbs =
        roundToInt(kcal(targetKcal).multiply(rule.carbRatio()), KCAL_PER_GRAM_PROTEIN_OR_CARBS);
    int fat =
        divideRound(
            targetKcal - (protein + carbs) * KCAL_PER_GRAM_PROTEIN_OR_CARBS, KCAL_PER_GRAM_FAT);
    int minFat = Math.max(MIN_FAT_G, roundToInt(body.weightKg().multiply(MIN_FAT_G_PER_KG)));
    if (fat < minFat) {
      fat = minFat;
      int carbKcal =
          targetKcal - protein * KCAL_PER_GRAM_PROTEIN_OR_CARBS - fat * KCAL_PER_GRAM_FAT;
      carbs = Math.max(MIN_CARBS_G, divideRound(carbKcal, KCAL_PER_GRAM_PROTEIN_OR_CARBS));
    }

    return DayTargets.builder()
        .dayOfWeek(condition.dayOfWeek())
        .scheduledWorkout(scheduled)
        .recommendedWorkout(recommended)
        .trainingDay(trainingDay)
        .dietStrategy(settings.dietStrategy())
        .dietTag(rule.dietTag())
        .dayDeficitKcal(dayDeficit)
        .extraBurnKcal(extraBurn)
        .targetKcal(targetKcal)
        .proteinG(protein)
        .carbsG(carbs)
        .fatG(fat)
        .fiberG(fiberTarget(body))
        .adjustmentNote(adjustmentNote(underweightGuard, readiness, recommended != scheduled, body))
        .mealBudgets(mealBudgets(targetKcal))
        .build();
  }

  /**
   * 选出当天建议执行的训练：疲惫或生理期改做拉伸，否则按身体状况替换不安全的高冲击训练.
   *
   * @param scheduled 方案排期的训练.
   * @param readiness 当日状态.
   * @param body 身体状况.
   * @return 建议执行的训练.
   */
  private static WorkoutType recommendWorkout(
      WorkoutType scheduled, Readiness readiness, BodySnapshot body) {
    return readiness.needsRecovery() ? WorkoutType.STRETCH : scheduled.adaptedFor(body);
  }

  /**
   * 汇总当天的调整说明：偏瘦护栏、状态降档、膝关节或腰椎保护各自生效时依次列出.
   *
   * @param underweightGuard 是否因偏瘦取消了缺口.
   * @param readiness 当日状态.
   * @param workoutSwapped 建议训练是否与排期不同.
   * @param body 身体状况，用于区分膝关节保护与腰椎保护.
   * @return 调整说明；没有调整时为 null.
   */
  private static String adjustmentNote(
      boolean underweightGuard, Readiness readiness, boolean workoutSwapped, BodySnapshot body) {
    List<String> notes = new ArrayList<>();
    if (underweightGuard) {
      notes.add(UNDERWEIGHT_NOTE);
    }
    if (readiness.getNote() != null) {
      notes.add(readiness.getNote());
    }
    if (!readiness.needsRecovery() && workoutSwapped) {
      notes.add(body.hasKneeRisk() ? KNEE_SWAP_NOTE : LUMBAR_SWAP_NOTE);
    }
    return notes.isEmpty() ? null : String.join("", notes);
  }

  /**
   * 按当日状态收窄缺口：疲惫或生理期时缺口不超过对应上限.
   *
   * @param deficitKcal 方案缺口加策略增量后的当日缺口，单位 kcal.
   * @param readiness 当日状态.
   * @return 调整后的缺口，单位 kcal.
   */
  private static int capByReadiness(int deficitKcal, Readiness readiness) {
    return readiness.needsRecovery()
        ? Math.min(deficitKcal, readiness.getMaxDeficitKcal())
        : deficitKcal;
  }

  /**
   * 选择蛋白质系数.
   *
   * @param goal 方案目标.
   * @param metrics 代谢指标.
   * @return 蛋白质系数，单位 g/kg.
   */
  private static BigDecimal proteinPerKg(PlanGoal goal, BodyMetrics metrics) {
    if (goal == PlanGoal.MUSCLE_GAIN) {
      return PROTEIN_PER_KG_MUSCLE_GAIN;
    }
    return metrics.bmiLevel() == BmiLevel.OBESE ? PROTEIN_PER_KG_OBESE : PROTEIN_PER_KG_DEFAULT;
  }

  /**
   * 按性别给出膳食纤维目标.
   *
   * @param body 身体状况.
   * @return 膳食纤维目标，单位 g.
   */
  private static int fiberTarget(BodySnapshot body) {
    return switch (body.gender()) {
      case MALE -> FIBER_G_MALE;
      case FEMALE -> FIBER_G_FEMALE;
    };
  }

  /**
   * 按餐次占比分配当日热量.
   *
   * @param targetKcal 当日目标热量，单位 kcal.
   * @return 四餐预算，按餐次顺序排列.
   */
  private static List<MealBudget> mealBudgets(int targetKcal) {
    return Arrays.stream(MealSlot.values())
        .map(slot ->
            new MealBudget(slot, roundToInt(kcal(targetKcal).multiply(slot.getBudgetRatio()))))
        .toList();
  }

  /**
   * 整数热量转为 BigDecimal.
   *
   * @param kcal 热量，单位 kcal.
   * @return 对应的 BigDecimal.
   */
  private static BigDecimal kcal(int kcal) {
    return BigDecimal.valueOf(kcal);
  }

  /**
   * 整数相除并四舍五入.
   *
   * @param dividend 被除数.
   * @param divisor 除数.
   * @return 四舍五入后的商.
   */
  private static int divideRound(int dividend, int divisor) {
    return roundToInt(BigDecimal.valueOf(dividend), divisor);
  }

  /**
   * 除以整数后四舍五入为整数.
   *
   * @param value 被除数.
   * @param divisor 除数.
   * @return 四舍五入后的商.
   */
  private static int roundToInt(BigDecimal value, int divisor) {
    return value.divide(BigDecimal.valueOf(divisor), 0, RoundingMode.HALF_UP).intValueExact();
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
