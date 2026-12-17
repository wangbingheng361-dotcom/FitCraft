package com.fitcraft.application.plan;

import static com.fitcraft.domain.training.WorkoutType.CARDIO;
import static com.fitcraft.domain.training.WorkoutType.CORE;
import static com.fitcraft.domain.training.WorkoutType.LOWER;
import static com.fitcraft.domain.training.WorkoutType.LOW_CARDIO;
import static com.fitcraft.domain.training.WorkoutType.REST;
import static com.fitcraft.domain.training.WorkoutType.STRETCH;
import static com.fitcraft.domain.training.WorkoutType.UPPER;

import com.fitcraft.domain.body.ActivityLevel;
import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.body.FitnessCondition;
import com.fitcraft.domain.body.Gender;
import com.fitcraft.domain.body.MetabolismCalculator;
import com.fitcraft.domain.body.PersonalInfo;
import com.fitcraft.domain.plan.DietStrategy;
import com.fitcraft.domain.plan.Intensity;
import com.fitcraft.domain.plan.PlanGoal;
import com.fitcraft.domain.plan.PlanPhase;
import com.fitcraft.domain.plan.PlanSettings;
import com.fitcraft.domain.plan.PlanTemplate;
import com.fitcraft.domain.plan.WeeklySchedule;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

/**
 * 方案应用层测试数据：固定时钟在 2026-12-14（周一），人设取原型中的林晚；饮食用例测试也复用.
 *
 * @author wbh.
 * @since 2026/12/16 23:34:00.
 */
public final class PlanTestFixtures {

  /** 当前用户 id. */
  public static final Long USER_ID = 7L;

  /** 固定时钟对应的业务日期，周一. */
  public static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

  /** 固定时钟：北京时间 2026-12-14 09:00. */
  public static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-14T01:00:00Z"), ZoneId.of("Asia/Shanghai"));

  /** 工具类不实例化. */
  private PlanTestFixtures() {}

  /**
   * 林晚：女，1999 年生，164cm，61.2kg，目标 55kg，轻度活动，无伤病.
   *
   * @return 身体状况.
   */
  public static BodySnapshot linWan() {
    BodyProfile profile =
        BodyProfile.create(
            USER_ID,
            new PersonalInfo(Gender.FEMALE, 1999, new BigDecimal("164")),
            new BodyMeasurement(new BigDecimal("61.2"), null, null, null),
            new BigDecimal("55.0"),
            new FitnessCondition(ActivityLevel.LIGHT, Set.of()));
    return new BodySnapshot(profile, new MetabolismCalculator().calculate(profile, Year.of(2026)));
  }

  /**
   * 28 天科学温和减脂：碳水循环，缺口 350，每周 4 练.
   *
   * @return 内置方案.
   */
  public static PlanTemplate gentleCut() {
    return template(
        "plan_gentle_cut",
        DietStrategy.CARB_CYCLE,
        350,
        "0.45",
        WeeklySchedule.of(UPPER, CARDIO, REST, LOWER, CORE, REST, STRETCH));
  }

  /**
   * 28 天大基数护膝燃脂：均衡控卡，缺口 450；林晚的休息日热量会跌破安全底线.
   *
   * @return 内置方案.
   */
  static PlanTemplate kneeSafe() {
    return template(
        "plan_knee_safe",
        DietStrategy.BALANCED,
        450,
        "0.6",
        WeeklySchedule.of(UPPER, LOW_CARDIO, REST, CORE, LOW_CARDIO, REST, STRETCH));
  }

  /**
   * 林晚可以安全执行的自定义方案入参：均衡饮食，缺口 300，每周 4 练.
   *
   * @return 自定义方案入参.
   */
  static CustomPlanCmd safeCustomCmd() {
    return CustomPlanCmd.builder()
        .goal(PlanGoal.FAT_LOSS)
        .dietStrategy(DietStrategy.BALANCED)
        .deficitKcal(300)
        .weeklyRateKg(new BigDecimal("0.4"))
        .sessionMinutes(40)
        .schedule(List.of(UPPER, CARDIO, REST, LOWER, CORE, REST, STRETCH))
        .build();
  }

  /**
   * 构造 4 周的减脂内置方案.
   *
   * @param code 方案编码.
   * @param strategy 饮食策略.
   * @param deficitKcal 热量缺口.
   * @param weeklyRateKg 每周减重.
   * @param schedule 每周排期.
   * @return 内置方案.
   */
  private static PlanTemplate template(
      String code,
      DietStrategy strategy,
      int deficitKcal,
      String weeklyRateKg,
      WeeklySchedule schedule) {
    PlanSettings settings =
        PlanSettings.builder()
            .goal(PlanGoal.FAT_LOSS)
            .dietStrategy(strategy)
            .deficitKcal(deficitKcal)
            .weeklyRateKg(new BigDecimal(weeklyRateKg))
            .sessionMinutes(38)
            .schedule(schedule)
            .build();
    return PlanTemplate.builder()
        .code(code)
        .name(code)
        .tag("推荐")
        .suitableFor("测试")
        .summary("测试方案")
        .intensity(Intensity.MEDIUM)
        .durationWeeks(4)
        .settings(settings)
        .phases(List.of(new PlanPhase(1, "适应启动", "第一周"), new PlanPhase(2, "稳定燃脂", "第二周")))
        .build();
  }
}
