package com.fitcraft.domain.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * 连续打卡天数测试.
 *
 * @author wbh.
 * @since 2026/12/17 17:34:06.
 */
class CheckInStreakTest {

  /** 今天. */
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);

  /** 今天有记录时从今天往前数，中断即停. */
  @Test
  void count_todayRecorded_countsBackUntilGap() {
    List<LocalDate> dates =
        List.of(TODAY, TODAY.minusDays(1), TODAY.minusDays(2), TODAY.minusDays(4));

    assertThat(CheckInStreak.count(dates, TODAY)).isEqualTo(3);
  }

  /** 今天还没记录时从昨天往前数，不算中断. */
  @Test
  void count_todayNotYetRecorded_countsFromYesterday() {
    List<LocalDate> dates = List.of(TODAY.minusDays(1), TODAY.minusDays(2));

    assertThat(CheckInStreak.count(dates, TODAY)).isEqualTo(2);
  }

  /** 昨天和今天都没记录时为 0. */
  @Test
  void count_noRecentRecord_zero() {
    assertThat(CheckInStreak.count(List.of(TODAY.minusDays(2)), TODAY)).isZero();
  }

  /** 最多统计 90 天. */
  @Test
  void count_longStreak_cappedAt90() {
    List<LocalDate> dates = IntStream.range(0, 120).mapToObj(TODAY::minusDays).toList();

    assertThat(CheckInStreak.count(dates, TODAY)).isEqualTo(CheckInStreak.MAX_DAYS);
  }
}
