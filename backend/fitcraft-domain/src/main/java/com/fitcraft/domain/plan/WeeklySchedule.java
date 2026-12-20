package com.fitcraft.domain.plan;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.training.WorkoutType;
import java.time.DayOfWeek;
import java.util.Collections;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Objects;

/**
 * 每周训练排期：周一到周日各一种训练类型，下标 0 对应周一.
 *
 * @param days 7 天的训练类型，按周一到周日排列.
 * @author wbh.
 * @since 2026/12/16 21:59:40.
 */
public record WeeklySchedule(List<WorkoutType> days) {

  /** 一周的天数. */
  public static final int DAYS_PER_WEEK = 7;

  /**
   * 校验恰好 7 天且每天都有训练类型，并做不可变拷贝.
   *
   * @throws BusinessException 天数不是 7 或某天为空时.
   */
  public WeeklySchedule {
    Objects.requireNonNull(days, "days");
    if (days.size() != DAYS_PER_WEEK || days.stream().anyMatch(Objects::isNull)) {
      throw new BusinessException(
          PlanErrorCode.SETTINGS_OUT_OF_RANGE,
          "每周排期须包含 " + DAYS_PER_WEEK + " 天且每天都选择训练类型，当前为 " + days.size() + " 天");
    }
    days = List.copyOf(days);
  }

  /**
   * 按周一到周日的顺序构造排期.
   *
   * @param days 7 天的训练类型.
   * @return 每周排期.
   */
  public static WeeklySchedule of(WorkoutType... days) {
    return new WeeklySchedule(List.of(days));
  }

  /**
   * 构造每天都完全休息的排期，用于尚未启用方案时计算每日目标.
   *
   * @return 全休排期.
   */
  public static WeeklySchedule restEveryDay() {
    return new WeeklySchedule(Collections.nCopies(DAYS_PER_WEEK, WorkoutType.REST));
  }

  /**
   * 返回某一天的训练类型.
   *
   * @param dayOfWeek 星期几.
   * @return 当天的训练类型.
   */
  public WorkoutType on(DayOfWeek dayOfWeek) {
    return days.get(dayOfWeek.getValue() - 1);
  }

  /**
   * 统计每周训练日数量；拉伸与完全休息不计入.
   *
   * @return 训练日天数.
   */
  public int trainingDayCount() {
    return (int) days.stream().filter(WorkoutType::isTrainingDay).count();
  }

  /**
   * 按课表实际课时给出训练日时长范围，拉伸和休息不算正式训练.
   *
   * @return 单次训练时长，单位分钟.
   */
  public String durationLabel() {
    IntSummaryStatistics minutes =
        days.stream()
            .filter(WorkoutType::isTrainingDay)
            .mapToInt(WorkoutType::getDurationMinutes)
            .summaryStatistics();
    if (minutes.getCount() == 0) {
      return "无训练课";
    }
    return (minutes.getMin() == minutes.getMax()
            ? String.valueOf(minutes.getMax())
            : minutes.getMin() + "–" + minutes.getMax())
        + " 分钟";
  }

  /**
   * 判断是否安排了含跳跃的高冲击训练.
   *
   * @return 存在高冲击训练返回 true.
   */
  public boolean hasHighImpact() {
    return days.stream().anyMatch(WorkoutType::isHighImpact);
  }
}
