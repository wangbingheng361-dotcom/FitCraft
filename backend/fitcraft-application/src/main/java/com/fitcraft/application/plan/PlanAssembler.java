package com.fitcraft.application.plan;

import com.fitcraft.application.training.WorkoutVo;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.nutrition.MealItem;
import com.fitcraft.domain.plan.DailyCheckIn;
import com.fitcraft.domain.plan.DayMenu;
import com.fitcraft.domain.plan.DayTargets;
import com.fitcraft.domain.plan.MealBudget;
import com.fitcraft.domain.plan.PlanCheckResult;
import com.fitcraft.domain.plan.PlanPhase;
import com.fitcraft.domain.plan.PlanSettings;
import com.fitcraft.domain.plan.PlanTemplate;
import com.fitcraft.domain.plan.PrepGroup;
import com.fitcraft.domain.plan.PrepItem;
import com.fitcraft.domain.plan.TemplateAssessment;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.WeeklySchedule;
import com.fitcraft.domain.training.WorkoutType;
import java.time.LocalDate;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 减脂方案的对象转换：Cmd → 方案参数，领域模型 → Vo；派生值（训练日数、合计热量）调用领域方法，不在这里计算.
 *
 * @author wbh.
 * @since 2026/12/16 23:18:10.
 */
@Mapper
public interface PlanAssembler {

  /**
   * 自定义方案入参转方案参数；取值范围在方案参数的构造中校验.
   *
   * @param cmd 自定义方案入参.
   * @return 方案参数.
   */
  PlanSettings toSettings(CustomPlanCmd cmd);

  /**
   * 方案参数转视图.
   *
   * @param settings 方案参数.
   * @return 参数视图.
   */
  @Mapping(target = "goalLabel", source = "goal.label")
  @Mapping(target = "dietStrategyLabel", source = "dietStrategy.label")
  @Mapping(target = "schedule", source = "schedule.days")
  @Mapping(target = "durationLabel", expression = "java(settings.schedule().durationLabel())")
  @Mapping(target = "trainingDays", expression = "java(settings.schedule().trainingDayCount())")
  PlanSettingsVo toVo(PlanSettings settings);

  /**
   * 分周阶段转视图.
   *
   * @param phase 分周阶段.
   * @return 阶段视图.
   */
  PlanPhaseVo toVo(PlanPhase phase);

  /**
   * 内置方案转视图.
   *
   * @param template 内置方案.
   * @param assessment 当前用户的评估结果，未建档时为空.
   * @param preview 标准状态下的一周每日目标.
   * @return 方案视图.
   */
  @Mapping(target = "intensityLabel", source = "template.intensity.label")
  @Mapping(target = "assessment", source = "assessment")
  @Mapping(target = "preview", source = "preview")
  PlanTemplateVo toTemplateVo(
      PlanTemplate template, TemplateAssessment assessment, List<DayTargets> preview);

  /**
   * 安全把关结果转视图.
   *
   * @param result 把关结果.
   * @return 把关视图.
   */
  @Mapping(target = "statusLabel", source = "status.label")
  PlanCheckVo toVo(PlanCheckResult result);

  /**
   * 用户方案转视图；所处周次与是否完成由用户方案按今天的日期给出.
   *
   * @param plan 用户方案.
   * @param phases 分周阶段.
   * @param today 今天的日期（业务时区）.
   * @return 执行中方案视图.
   */
  @Mapping(target = "phases", source = "phases")
  @Mapping(target = "currentWeek", expression = "java(plan.weekOn(today))")
  @Mapping(target = "completed", expression = "java(plan.isCompletedOn(today))")
  @Mapping(target = "todayDayOfWeek", expression = "java(today.getDayOfWeek())")
  ActivePlanVo toActiveVo(UserPlan plan, List<PlanPhase> phases, LocalDate today);

  /**
   * 用户方案转今日页摘要.
   *
   * @param plan 用户方案.
   * @param currentWeek 今天处于第几周.
   * @return 方案摘要.
   */
  @Mapping(target = "currentWeek", source = "currentWeek")
  TodayPlanVo toTodayPlanVo(UserPlan plan, int currentWeek);

  /**
   * 当日目标转视图.
   *
   * @param targets 当日目标.
   * @return 目标视图.
   */
  @Mapping(target = "dietStrategyLabel", source = "dietStrategy.label")
  DayTargetsVo toVo(DayTargets targets);

  /**
   * 一餐预算转视图.
   *
   * @param budget 一餐预算.
   * @return 预算视图.
   */
  @Mapping(target = "slotLabel", source = "slot.label")
  MealBudgetVo toVo(MealBudget budget);

  /**
   * 组装今日视图.
   *
   * @param checkIn 当日打卡.
   * @param plan 执行中方案摘要，可为 null.
   * @param targets 当日目标.
   * @param waterTargetMl 每日饮水目标，单位 ml.
   * @return 今日视图.
   */
  @Mapping(target = "date", source = "checkIn.date")
  @Mapping(target = "readiness", source = "checkIn.readiness")
  @Mapping(target = "readinessLabel", source = "checkIn.readiness.label")
  @Mapping(target = "workoutDone", source = "checkIn.workoutDone")
  @Mapping(target = "plan", source = "plan")
  @Mapping(target = "targets", source = "targets")
  @Mapping(target = "waterMl", source = "checkIn.waterMl")
  @Mapping(target = "waterTargetMl", source = "waterTargetMl")
  @Mapping(target = "sleepHours", source = "checkIn.sleepHours")
  TodayVo toTodayVo(DailyCheckIn checkIn, TodayPlanVo plan, DayTargets targets, int waterTargetMl);

  /**
   * 一周餐单的一天转视图.
   *
   * @param menu 一天的餐单.
   * @return 一天视图.
   */
  @Mapping(target = "dayOfWeek", source = "targets.dayOfWeek")
  @Mapping(target = "workout", source = "targets.recommendedWorkout")
  @Mapping(target = "trainingDay", source = "targets.trainingDay")
  @Mapping(target = "dietTag", source = "targets.dietTag")
  @Mapping(target = "targetKcal", source = "targets.targetKcal")
  @Mapping(target = "plannedKcal", expression = "java(menu.energyKcal())")
  DayMenuVo toVo(DayMenu menu);

  /**
   * 批量转换一周餐单.
   *
   * @param menus 7 天的餐单.
   * @return 7 天视图.
   */
  List<DayMenuVo> toDayMenuVos(List<DayMenu> menus);

  /**
   * 一餐转视图.
   *
   * @param meal 一餐.
   * @return 一餐视图.
   */
  @Mapping(target = "slotLabel", source = "slot.label")
  @Mapping(target = "energyKcal", expression = "java(meal.energyKcal())")
  MealVo toVo(Meal meal);

  /**
   * 餐单食材转视图.
   *
   * @param item 餐单食材.
   * @return 食材视图.
   */
  @Mapping(target = "foodCode", source = "food.code")
  @Mapping(target = "foodName", source = "food.name")
  @Mapping(target = "energyKcal", source = "nutrition.energyKcal")
  MealItemVo toVo(MealItem item);

  /**
   * 备餐分组转视图.
   *
   * @param group 备餐分组.
   * @return 分组视图.
   */
  @Mapping(target = "categoryLabel", source = "category.label")
  PrepGroupVo toVo(PrepGroup group);

  /**
   * 批量转换备餐分组.
   *
   * @param groups 备餐分组.
   * @return 分组视图列表.
   */
  List<PrepGroupVo> toPrepGroupVos(List<PrepGroup> groups);

  /**
   * 备餐食材转视图.
   *
   * @param item 备餐食材.
   * @return 食材视图.
   */
  @Mapping(target = "foodCode", source = "food.code")
  @Mapping(target = "foodName", source = "food.name")
  PrepItemVo toVo(PrepItem item);

  /**
   * 训练类型转视图.
   *
   * @param type 训练类型.
   * @return 训练视图.
   */
  default WorkoutVo toVo(WorkoutType type) {
    return WorkoutVo.of(type);
  }

  /**
   * 入参里的训练类型列表转每周排期；天数在排期的构造中校验.
   *
   * @param days 周一到周日的训练类型.
   * @return 每周排期.
   */
  default WeeklySchedule toSchedule(List<WorkoutType> days) {
    return new WeeklySchedule(days);
  }
}
