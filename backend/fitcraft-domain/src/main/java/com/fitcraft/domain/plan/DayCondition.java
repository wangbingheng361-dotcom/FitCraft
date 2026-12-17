package com.fitcraft.domain.plan;

import java.time.DayOfWeek;
import java.util.Objects;

/**
 * 计算某一天目标所需的当日条件.
 *
 * @param dayOfWeek 星期几，决定当天排期的训练类型.
 * @param readiness 当日身体状态.
 * @param workoutDone 当日训练是否已完成，完成后计入额外消耗.
 * @author wbh.
 * @since 2026/12/16 22:04:15.
 */
public record DayCondition(DayOfWeek dayOfWeek, Readiness readiness, boolean workoutDone) {

  /** 校验星期与状态必填. */
  public DayCondition {
    Objects.requireNonNull(dayOfWeek, "dayOfWeek");
    Objects.requireNonNull(readiness, "readiness");
  }

  /**
   * 按计划执行的条件：标准状态、训练未完成，用于生成一周餐单.
   *
   * @param dayOfWeek 星期几.
   * @return 当日条件.
   */
  public static DayCondition planned(DayOfWeek dayOfWeek) {
    return new DayCondition(dayOfWeek, Readiness.NORMAL, false);
  }
}
