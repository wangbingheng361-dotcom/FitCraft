package com.fitcraft.infrastructure.persistence.plan;

import com.fitcraft.domain.plan.DailyCheckIn;
import com.fitcraft.domain.plan.MealTemplateItem;
import com.fitcraft.domain.plan.PlanPhase;
import com.fitcraft.domain.plan.PlanTemplate;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.WeeklySchedule;
import com.fitcraft.domain.training.WorkoutType;
import com.fitcraft.infrastructure.persistence.shared.DelimitedColumns;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 减脂方案上下文 领域模型 ↔ Row 转换：方案参数拍平为列，每周排期编码为有序的逗号分隔列.
 *
 * @author wbh.
 * @since 2026/12/16 23:02:40.
 */
@Mapper
public interface PlanRowConverter {

  /**
   * 内置方案 Row 与分周阶段重建领域模型.
   *
   * @param row 方案 Row.
   * @param phases 该方案的分周阶段.
   * @return 内置方案.
   */
  @Mapping(target = "settings", source = "row")
  @Mapping(target = "phases", source = "phases")
  PlanTemplate toTemplate(PlanTemplateRow row, List<PlanPhase> phases);

  /**
   * 分周阶段 Row 转值对象.
   *
   * @param row 阶段 Row.
   * @return 分周阶段.
   */
  @Mapping(target = "week", source = "weekNo")
  PlanPhase toPhase(PlanTemplatePhaseRow row);

  /**
   * 餐单模板食材 Row 转值对象.
   *
   * @param row 模板食材 Row.
   * @return 模板食材.
   */
  @Mapping(target = "slot", source = "mealSlot")
  MealTemplateItem toTemplateItem(MealTemplateItemRow row);

  /**
   * 用户方案转 Row.
   *
   * @param plan 用户方案.
   * @return 表映射对象.
   */
  @Mapping(target = "goal", source = "settings.goal")
  @Mapping(target = "dietStrategy", source = "settings.dietStrategy")
  @Mapping(target = "deficitKcal", source = "settings.deficitKcal")
  @Mapping(target = "weeklyRateKg", source = "settings.weeklyRateKg")
  @Mapping(target = "sessionMinutes", source = "settings.sessionMinutes")
  @Mapping(target = "schedule", source = "settings.schedule")
  UserPlanRow toRow(UserPlan plan);

  /**
   * Row 重建用户方案.
   *
   * @param row 表映射对象.
   * @return 用户方案.
   */
  @Mapping(target = "settings", source = ".")
  UserPlan toUserPlan(UserPlanRow row);

  /**
   * 每日打卡转 Row.
   *
   * @param checkIn 每日打卡.
   * @return 表映射对象.
   */
  @Mapping(target = "checkDate", source = "date")
  DailyCheckInRow toRow(DailyCheckIn checkIn);

  /**
   * Row 重建每日打卡.
   *
   * @param row 表映射对象.
   * @return 每日打卡.
   */
  @Mapping(target = "date", source = "checkDate")
  DailyCheckIn toCheckIn(DailyCheckInRow row);

  /**
   * 每周排期编码为列值，保留周一到周日的顺序.
   *
   * @param schedule 每周排期.
   * @return 逗号分隔的枚举名.
   */
  default String toScheduleColumn(WeeklySchedule schedule) {
    return DelimitedColumns.joinInOrder(schedule.days());
  }

  /**
   * 列值解码为每周排期.
   *
   * @param column 逗号分隔的枚举名.
   * @return 每周排期.
   */
  default WeeklySchedule toSchedule(String column) {
    return new WeeklySchedule(DelimitedColumns.splitToEnumList(column, WorkoutType.class));
  }
}
