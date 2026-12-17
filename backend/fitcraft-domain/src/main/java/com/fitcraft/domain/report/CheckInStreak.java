package com.fitcraft.domain.report;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 连续打卡天数：从今天往前数，每天都有打卡或体重记录才算连续；今天还没记录时从昨天开始数，不算中断.
 *
 * @author wbh.
 * @since 2026/12/17 17:38:20.
 */
public final class CheckInStreak {

  /** 最多统计的天数. */
  public static final int MAX_DAYS = 90;

  /** 工具类不允许实例化. */
  private CheckInStreak() {}

  /**
   * 统计连续打卡天数.
   *
   * @param recordedDates 有记录的日期，可以重复、无序.
   * @param today 今天.
   * @return 连续天数，最多 {@value #MAX_DAYS}.
   */
  public static int count(Collection<LocalDate> recordedDates, LocalDate today) {
    Objects.requireNonNull(today, "today");
    Set<LocalDate> recorded = new HashSet<>(recordedDates);
    LocalDate day = recorded.contains(today) ? today : today.minusDays(1);
    int streak = 0;
    while (streak < MAX_DAYS && recorded.contains(day)) {
      streak++;
      day = day.minusDays(1);
    }
    return streak;
  }
}
