package com.fitcraft.domain.plan;

import com.fitcraft.domain.body.BmiLevel;
import com.fitcraft.domain.body.BodyMetrics;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.training.WorkoutType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

/**
 * 方案安全把关领域服务：对方案的练与吃参数做 9 项检查，给出结论、得分与一键修正后的参数.
 *
 * <p>口径与原型 {@code engine.js#validateCustomPlan} 一致，内置方案启用前也经过同一套检查. 无状态纯计算，由启动模块注册为单例 Bean.
 *
 * @author wbh.
 * @since 2026/12/16 22:12:05.
 */
public final class PlanSafetyChecker {

  /** 满分. */
  private static final int FULL_SCORE = 100;

  /** 得分下限. */
  private static final int MIN_SCORE = 25;

  /** 偏瘦仍选减脂的扣分. */
  private static final int PENALTY_UNDERWEIGHT = 40;

  /** 休息日热量低于安全底线的扣分. */
  private static final int PENALTY_REST_DAY_KCAL = 35;

  /** 周降极端过快的扣分. */
  private static final int PENALTY_RATE_EXTREME = 25;

  /** 周降偏快的扣分. */
  private static final int PENALTY_RATE_FAST = 14;

  /** 碳水循环训练日不足的扣分. */
  private static final int PENALTY_CARB_CYCLE = 12;

  /** 7 天无休息日的扣分. */
  private static final int PENALTY_NO_REST_DAY = 30;

  /** 训练少于 2 天的扣分. */
  private static final int PENALTY_TOO_FEW_TRAINING = 12;

  /** 大肌群连练的扣分. */
  private static final int PENALTY_CONSECUTIVE = 14;

  /** 膝盖风险仍安排 HIIT 的扣分. */
  private static final int PENALTY_KNEE_IMPACT = 30;

  /** 单次时长偏长的扣分. */
  private static final int PENALTY_SESSION_LONG = 10;

  /** 修正后基础缺口的下限，单位 kcal. */
  private static final int MIN_SAFE_BASE_DEFICIT = 150;

  /** 安全周降占体重的比例. */
  private static final BigDecimal SAFE_RATE_PER_KG = new BigDecimal("0.01");

  /** 安全周降上限的下界，单位 kg. */
  private static final BigDecimal MIN_SAFE_RATE = new BigDecimal("0.40");

  /** 安全周降上限的上界，单位 kg. */
  private static final BigDecimal MAX_SAFE_RATE = new BigDecimal("1.00");

  /** 周降超过安全上限多少倍视为极端. */
  private static final BigDecimal EXTREME_RATE_FACTOR = new BigDecimal("1.35");

  /** 周降的精度. */
  private static final int RATE_SCALE = 2;

  /** 碳水循环要求的最少训练日. */
  private static final int CARB_CYCLE_MIN_TRAINING_DAYS = 3;

  /** 每周最少训练日. */
  private static final int MIN_TRAINING_DAYS = 2;

  /** 单次训练时长提醒阈值，单位分钟. */
  private static final int MAX_SESSION_MINUTES = 90;

  /** 修正后的单次训练时长，单位分钟. */
  private static final int SUGGESTED_SESSION_MINUTES = 45;

  /** 无休息日时改为完全休息的那天（周三）. */
  private static final int FIX_REST_INDEX = 2;

  /** 无休息日时改为拉伸的那天（周日）. */
  private static final int FIX_STRETCH_INDEX = 6;

  /** 训练过少时补上肢力量的那天（周一）. */
  private static final int FIX_UPPER_INDEX = 0;

  /** 训练过少时补下肢力量的那天（周四）. */
  private static final int FIX_LOWER_INDEX = 3;

  /** 1 kg 脂肪的能量，单位 kcal. */
  private static final BigDecimal KCAL_PER_KG_FAT = BigDecimal.valueOf(7700);

  /** 估算达成周数时的最低周降，单位 kg. */
  private static final BigDecimal MIN_EFFECTIVE_RATE = new BigDecimal("0.25");

  /** 体重差小于等于此值时视为已达成，单位 kg. */
  private static final BigDecimal REACHED_WEIGHT_DIFF = new BigDecimal("0.2");

  /** 已达成目标时给出的默认周期周数. */
  private static final int DEFAULT_ESTIMATED_WEEKS = 4;

  /** 估算周降的中间精度. */
  private static final int RATE_PRECISION = 6;

  /**
   * 方案库预览和启用共用同一评估，启用时按最新档案重算.
   *
   * @param template 内置方案.
   * @param body 当前身体状况.
   * @param year 业务年份，用于推算年龄.
   * @return 个性化建议和全部拦截原因.
   */
  public TemplateAssessment assessTemplate(PlanTemplate template, BodySnapshot body, Year year) {
    return TemplateAssessment.evaluate(template, body, year, check(template.getSettings(), body));
  }

  /**
   * 对方案参数做安全把关.
   *
   * @param settings 方案参数.
   * @param body 身体状况.
   * @return 把关结果.
   */
  public PlanCheckResult check(PlanSettings settings, BodySnapshot body) {
    BodyMetrics metrics = body.metrics();
    DietStrategy strategy = settings.dietStrategy();
    int trainingDayKcal =
        metrics.tdeeKcal()
            - settings.deficitKcal()
            - strategy.getTrainingDayRule().deficitDeltaKcal();
    int restDayKcal = metrics.tdeeKcal() - settings.deficitKcal() - restDayExtraDeficit(strategy);
    int trainingDays = settings.schedule().trainingDayCount();

    Draft draft = new Draft(settings);
    checkUnderweight(settings, metrics, draft);
    checkRestDayKcal(settings, metrics, restDayKcal, draft);
    checkWeeklyRate(settings, body, draft);
    checkCarbCycle(settings, trainingDays, draft);
    checkTrainingFrequency(trainingDays, draft);
    checkConsecutiveMajorMuscle(settings, draft);
    checkKneeImpact(settings, body, draft);
    checkSessionLength(settings, draft);
    if (draft.issues.isEmpty()) {
      draft.issues.add(
          new PlanIssue(
              PlanCheckCode.ALL_PASSED,
              IssueLevel.GREEN,
              "练与吃安全把关全部通过",
              "训练日 "
                  + trainingDayKcal
                  + " kcal / 休息日 "
                  + restDayKcal
                  + " kcal · 每周 "
                  + trainingDays
                  + " 练"));
    }
    return PlanCheckResult.builder()
        .status(draft.status())
        .score(Math.max(MIN_SCORE, draft.score))
        .trainingDayKcal(trainingDayKcal)
        .restDayKcal(restDayKcal)
        .trainingDays(trainingDays)
        .estimatedWeeks(estimatedWeeks(settings, body))
        .issues(List.copyOf(draft.issues))
        .suggestedSettings(draft.toSettings())
        .build();
  }

  /**
   * 检查 1：BMI 偏瘦时禁止减脂，建议改为增肌与干净微盈余.
   *
   * @param settings 方案参数.
   * @param metrics 代谢指标.
   * @param draft 结果草稿.
   */
  private static void checkUnderweight(PlanSettings settings, BodyMetrics metrics, Draft draft) {
    if (metrics.bmiLevel() != BmiLevel.UNDERWEIGHT || !settings.goal().isFatLoss()) {
      return;
    }
    draft.add(
        PlanCheckCode.UNDERWEIGHT_FAT_LOSS,
        IssueLevel.RED,
        PENALTY_UNDERWEIGHT,
        "BMI " + plain(metrics.bmi()) + " 偏瘦，禁止开启减脂",
        "已低于健康体重下限，建议改为塑形或微增肌");
    draft.goal = PlanGoal.MUSCLE_GAIN;
    draft.dietStrategy = DietStrategy.LEAN_SURPLUS;
  }

  /**
   * 检查 2：减脂时一周里热量最低的休息日不得低于安全底线.
   *
   * @param settings 方案参数.
   * @param metrics 代谢指标.
   * @param restDayKcal 休息日热量，单位 kcal.
   * @param draft 结果草稿.
   */
  private static void checkRestDayKcal(
      PlanSettings settings, BodyMetrics metrics, int restDayKcal, Draft draft) {
    if (!settings.goal().isFatLoss() || restDayKcal >= metrics.safeMinKcal()) {
      return;
    }
    int maxSafeDeficit =
        Math.max(
            MIN_SAFE_BASE_DEFICIT,
            metrics.tdeeKcal()
                - metrics.safeMinKcal()
                - restDayExtraDeficit(settings.dietStrategy()));
    draft.add(
        PlanCheckCode.REST_DAY_BELOW_SAFE_MIN,
        IssueLevel.RED,
        PENALTY_REST_DAY_KCAL,
        "休息日热量 (" + restDayKcal + " kcal) 低于安全底线 (" + metrics.safeMinKcal() + " kcal)",
        "基础缺口不应超过 " + maxSafeDeficit + " kcal，否则易掉肌肉");
    draft.deficitKcal = maxSafeDeficit;
  }

  /**
   * 检查 3：减脂周降不超过体重的 1%（限制在 0.4~1.0 kg），超过 1.35 倍为红色.
   *
   * @param settings 方案参数.
   * @param body 身体状况.
   * @param draft 结果草稿.
   */
  private static void checkWeeklyRate(PlanSettings settings, BodySnapshot body, Draft draft) {
    BigDecimal maxSafeRate =
        body.weightKg()
            .multiply(SAFE_RATE_PER_KG)
            .max(MIN_SAFE_RATE)
            .min(MAX_SAFE_RATE)
            .setScale(RATE_SCALE, RoundingMode.HALF_UP);
    BigDecimal rate = settings.weeklyRateKg();
    if (!settings.goal().isFatLoss() || rate.compareTo(maxSafeRate) <= 0) {
      return;
    }
    boolean extreme = rate.compareTo(maxSafeRate.multiply(EXTREME_RATE_FACTOR)) > 0;
    draft.add(
        PlanCheckCode.WEEKLY_RATE_TOO_FAST,
        extreme ? IssueLevel.RED : IssueLevel.AMBER,
        extreme ? PENALTY_RATE_EXTREME : PENALTY_RATE_FAST,
        "目标周降 " + plain(rate) + "kg 过快（上限 " + plain(maxSafeRate) + "kg）",
        "建议控制在体重 0.5%~1%/周，减少反弹风险");
    draft.weeklyRateKg = maxSafeRate;
  }

  /**
   * 检查 4：碳水循环需要至少 3 个训练日，否则建议改用均衡控卡.
   *
   * @param settings 方案参数.
   * @param trainingDays 每周训练日数量.
   * @param draft 结果草稿.
   */
  private static void checkCarbCycle(PlanSettings settings, int trainingDays, Draft draft) {
    if (settings.dietStrategy() != DietStrategy.CARB_CYCLE
        || trainingDays >= CARB_CYCLE_MIN_TRAINING_DAYS) {
      return;
    }
    draft.add(
        PlanCheckCode.CARB_CYCLE_FEW_TRAINING_DAYS,
        IssueLevel.AMBER,
        PENALTY_CARB_CYCLE,
        "饮食与训练不匹配：碳循环需至少 3 个训练日",
        "当前训练日偏少，建议改用「均衡控卡」或增至 3~4 练");
    draft.dietStrategy = DietStrategy.BALANCED;
  }

  /**
   * 检查 5、6：每周 7 天都训练为红色；训练少于 2 天为黄色.
   *
   * @param trainingDays 每周训练日数量.
   * @param draft 结果草稿.
   */
  private static void checkTrainingFrequency(int trainingDays, Draft draft) {
    if (trainingDays == WeeklySchedule.DAYS_PER_WEEK) {
      draft.add(
          PlanCheckCode.NO_REST_DAY,
          IssueLevel.RED,
          PENALTY_NO_REST_DAY,
          "每周 7 天无休息日",
          "缺乏恢复会升高皮质醇，至少保留 1~2 天休息/拉伸");
      draft.schedule.set(FIX_REST_INDEX, WorkoutType.REST);
      draft.schedule.set(FIX_STRETCH_INDEX, WorkoutType.STRETCH);
    } else if (trainingDays < MIN_TRAINING_DAYS) {
      draft.add(
          PlanCheckCode.TOO_FEW_TRAINING_DAYS,
          IssueLevel.AMBER,
          PENALTY_TOO_FEW_TRAINING,
          "每周训练少于 2 天",
          "建议安排至少 2~3 次抗阻或有氧以保住代谢");
      draft.schedule.set(FIX_UPPER_INDEX, WorkoutType.UPPER);
      draft.schedule.set(FIX_LOWER_INDEX, WorkoutType.LOWER);
    }
  }

  /**
   * 检查 7：全身课与上下肢课避免连续刺激同一部位，循环课表也检查周日与下周一.
   *
   * @param settings 方案参数.
   * @param draft 结果草稿.
   */
  private static void checkConsecutiveMajorMuscle(PlanSettings settings, Draft draft) {
    List<WorkoutType> days = settings.schedule().days();
    boolean found = false;
    for (int i = 0; i < days.size(); i++) {
      WorkoutType current = days.get(i);
      int next = (i + 1) % days.size();
      if (current.overlapsStrength(days.get(next))) {
        found = true;
        // 只调整仍然冲突的课程，保留频率检查刚补的休息和拉伸。
        if (draft.schedule.get(i).overlapsStrength(draft.schedule.get(next))) {
          WorkoutType following = draft.schedule.get((next + 1) % days.size());
          boolean canTrainUpper =
              current == WorkoutType.LOWER && !WorkoutType.UPPER.overlapsStrength(following);
          draft.schedule.set(next, canTrainUpper ? WorkoutType.UPPER : WorkoutType.CORE);
        }
      }
    }
    if (found) {
      draft.add(
          PlanCheckCode.CONSECUTIVE_MAJOR_MUSCLE,
          IssueLevel.AMBER,
          PENALTY_CONSECUTIVE,
          "同部位大肌群连续两天训练",
          "建议错开同一部位的力量训练，留出恢复时间");
    }
  }

  /**
   * 检查 8：膝盖不适或大基数时禁止高冲击训练，修正为护膝有氧.
   *
   * @param settings 方案参数.
   * @param body 身体状况.
   * @param draft 结果草稿.
   */
  private static void checkKneeImpact(PlanSettings settings, BodySnapshot body, Draft draft) {
    if (!body.hasKneeRisk() || !settings.schedule().hasHighImpact()) {
      return;
    }
    draft.add(
        PlanCheckCode.KNEE_HIGH_IMPACT,
        IssueLevel.RED,
        PENALTY_KNEE_IMPACT,
        "膝盖保护拦截：禁止高冲击 HIIT 跳跃",
        "检测到膝盖不适或大基数，建议替换为「护膝有氧」");
    draft.schedule.replaceAll(day -> day.adaptedFor(body));
  }

  /**
   * 检查 9：单次训练不超过 90 分钟.
   *
   * @param settings 方案参数.
   * @param draft 结果草稿.
   */
  private static void checkSessionLength(PlanSettings settings, Draft draft) {
    if (settings.sessionMinutes() <= MAX_SESSION_MINUTES) {
      return;
    }
    draft.add(
        PlanCheckCode.SESSION_TOO_LONG,
        IssueLevel.AMBER,
        PENALTY_SESSION_LONG,
        "单次时长 " + settings.sessionMinutes() + " 分钟偏长",
        "建议 30~60 分钟，避免过度疲劳");
    draft.sessionMinutes = SUGGESTED_SESSION_MINUTES;
  }

  /**
   * 按当前缺口估算达成目标体重的周数；非减脂目标按每周 0.25 kg 估算.
   *
   * @param settings 方案参数.
   * @param body 身体状况.
   * @return 预计周数.
   */
  private static int estimatedWeeks(PlanSettings settings, BodySnapshot body) {
    BigDecimal weightDiff = body.weightKg().subtract(body.profile().getTargetWeightKg()).abs();
    if (weightDiff.compareTo(REACHED_WEIGHT_DIFF) <= 0) {
      return DEFAULT_ESTIMATED_WEEKS;
    }
    BigDecimal rate = MIN_EFFECTIVE_RATE;
    if (settings.goal().isFatLoss()) {
      BigDecimal weeklyDeficit =
          BigDecimal.valueOf((long) settings.deficitKcal() * WeeklySchedule.DAYS_PER_WEEK);
      rate = weeklyDeficit.divide(KCAL_PER_KG_FAT, RATE_PRECISION, RoundingMode.HALF_UP).max(rate);
    }
    return weightDiff.divide(rate, 0, RoundingMode.CEILING).intValueExact();
  }

  /**
   * 休息日在基础缺口上额外增加的缺口；策略在休息日减少缺口时按 0 计，保证取一周热量最低的一天.
   *
   * @param strategy 饮食策略.
   * @return 额外缺口，单位 kcal.
   */
  private static int restDayExtraDeficit(DietStrategy strategy) {
    return Math.max(0, strategy.getRestDayRule().deficitDeltaKcal());
  }

  /**
   * 去掉末尾的 0 后输出数值，与原型提示语的写法一致（如 18、0.6）.
   *
   * @param value 数值.
   * @return 文本.
   */
  private static String plain(BigDecimal value) {
    return value.stripTrailingZeros().toPlainString();
  }

  /**
   * 单次把关的结果草稿：累计问题与扣分，并记录一键修正后的各项参数.
   *
   * <p>只在 {@link #check} 一次调用内使用，不跨调用共享.
   *
   * @author wbh.
   * @since 2026/12/16 22:12:05.
   */
  private static final class Draft {

    /** 已发现的问题，按检查顺序排列. */
    private final List<PlanIssue> issues = new ArrayList<>();

    /** 当前得分. */
    private int score = FULL_SCORE;

    /** 修正后的目标. */
    private PlanGoal goal;

    /** 修正后的饮食策略. */
    private DietStrategy dietStrategy;

    /** 修正后的基础缺口，单位 kcal. */
    private int deficitKcal;

    /** 修正后的每周减重，单位 kg. */
    private BigDecimal weeklyRateKg;

    /** 修正后的单次训练时长，单位分钟. */
    private int sessionMinutes;

    /** 修正后的每周排期. */
    private final List<WorkoutType> schedule;

    /**
     * 以原参数作为修正的起点.
     *
     * @param settings 原方案参数.
     */
    private Draft(PlanSettings settings) {
      this.goal = settings.goal();
      this.dietStrategy = settings.dietStrategy();
      this.deficitKcal = settings.deficitKcal();
      this.weeklyRateKg = settings.weeklyRateKg();
      this.sessionMinutes = settings.sessionMinutes();
      this.schedule = new ArrayList<>(settings.schedule().days());
    }

    /**
     * 记录一个问题并扣分.
     *
     * @param code 检查项.
     * @param level 严重程度.
     * @param penalty 扣分.
     * @param title 结论.
     * @param detail 原因与建议.
     */
    private void add(
        PlanCheckCode code, IssueLevel level, int penalty, String title, String detail) {
      issues.add(new PlanIssue(code, level, title, detail));
      score -= penalty;
    }

    /**
     * 汇总总体结论：有红色项为拦截，只有黄色项为提示，否则通过.
     *
     * @return 总体结论.
     */
    private CheckStatus status() {
      if (issues.stream().anyMatch(issue -> issue.level() == IssueLevel.RED)) {
        return CheckStatus.BLOCKED;
      }
      if (issues.stream().anyMatch(issue -> issue.level() == IssueLevel.AMBER)) {
        return CheckStatus.WARN;
      }
      return CheckStatus.SAFE;
    }

    /**
     * 生成一键修正后的方案参数.
     *
     * @return 修正后的参数.
     */
    private PlanSettings toSettings() {
      return new PlanSettings(
          goal,
          dietStrategy,
          deficitKcal,
          weeklyRateKg,
          sessionMinutes,
          new WeeklySchedule(schedule));
    }
  }
}
