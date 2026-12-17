package com.fitcraft.domain.plan;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.DecimalRange;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 每日打卡聚合根：用户某一天的身体状态、训练完成情况、饮水与昨晚睡眠，每人每天一条，参与当日目标计算与身体报告.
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

  /** 单日饮水量上限，单位 ml. */
  public static final int MAX_WATER_ML = 5000;

  /** 睡眠时长合理范围，单位小时. */
  private static final DecimalRange SLEEP_HOURS_RANGE = DecimalRange.of("0", "16");

  /** 睡眠时长保留的小数位数，与表字段 DECIMAL(3,1) 一致. */
  private static final int SLEEP_SCALE = 1;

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

  /** 当日饮水量，单位 ml. */
  private int waterMl;

  /** 昨晚睡眠时长，单位小时，保留 1 位小数；未记录时为 null. */
  private BigDecimal sleepHours;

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
        false,
        0,
        null);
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
   * 记录当日饮水量（整体覆盖），每杯 250ml 由前端累加.
   *
   * @param newWaterMl 当日饮水量，单位 ml.
   * @throws BusinessException 饮水量不在 0~5000ml 之间时，错误码为 CHECK_IN_OUT_OF_RANGE.
   */
  public void recordWater(int newWaterMl) {
    if (newWaterMl < 0 || newWaterMl > MAX_WATER_ML) {
      throw new BusinessException(
          PlanErrorCode.CHECK_IN_OUT_OF_RANGE,
          "饮水量(ml)须在 0~" + MAX_WATER_ML + " 之间，当前为 " + newWaterMl);
    }
    this.waterMl = newWaterMl;
  }

  /**
   * 记录昨晚睡眠时长（整体覆盖），按 0.1 小时四舍五入.
   *
   * @param hours 睡眠时长，单位小时.
   * @throws BusinessException 睡眠时长不在 0~16 小时之间时，错误码为 CHECK_IN_OUT_OF_RANGE.
   */
  public void recordSleep(BigDecimal hours) {
    BigDecimal normalized =
        Objects.requireNonNull(hours, "hours").setScale(SLEEP_SCALE, RoundingMode.HALF_UP);
    SLEEP_HOURS_RANGE.check(normalized, PlanErrorCode.CHECK_IN_OUT_OF_RANGE, "睡眠时长(小时)");
    this.sleepHours = normalized;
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
