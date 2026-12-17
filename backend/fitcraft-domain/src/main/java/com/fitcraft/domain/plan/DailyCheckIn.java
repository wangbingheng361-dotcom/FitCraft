package com.fitcraft.domain.plan;

import java.time.LocalDate;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 每日打卡聚合根：用户某一天的身体状态与训练完成情况，每人每天一条，参与当日目标计算.
 *
 * <p>当天没有记录时用 {@link #defaultFor} 得到默认状态；{@code builder()} 只供仓储重建.
 *
 * @author wbh.
 * @since 2026/12/16 22:04:15.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class DailyCheckIn {

  /** 主键，未持久化时为 null. */
  private final Long id;

  /** 所属用户 id. */
  private final Long userId;

  /** 打卡日期（业务时区）. */
  private final LocalDate date;

  /** 当日身体状态. */
  private Readiness readiness;

  /** 当日训练是否已完成. */
  private boolean workoutDone;

  /**
   * 当天尚未打卡时的默认状态：标准状态、未完成训练.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @return 未持久化的打卡.
   */
  public static DailyCheckIn defaultFor(Long userId, LocalDate date) {
    return new DailyCheckIn(
        null,
        Objects.requireNonNull(userId, "userId"),
        Objects.requireNonNull(date, "date"),
        Readiness.NORMAL,
        false);
  }

  /**
   * 更新当日状态与训练完成情况.
   *
   * @param newReadiness 当日身体状态.
   * @param newWorkoutDone 当日训练是否已完成.
   */
  public void update(Readiness newReadiness, boolean newWorkoutDone) {
    this.readiness = Objects.requireNonNull(newReadiness, "readiness");
    this.workoutDone = newWorkoutDone;
  }

  /**
   * 转为计算当日目标所需的条件.
   *
   * @return 当日条件.
   */
  public DayCondition toCondition() {
    return new DayCondition(date.getDayOfWeek(), readiness, workoutDone);
  }
}
