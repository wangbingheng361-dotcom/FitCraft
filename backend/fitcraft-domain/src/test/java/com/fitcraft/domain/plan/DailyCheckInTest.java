package com.fitcraft.domain.plan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitcraft.domain.shared.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * 每日打卡测试.
 *
 * @author wbh.
 * @since 2026/12/17 03:10:00.
 */
class DailyCheckInTest {

  /** 当天第一次打卡时饮水为 0，记录后整体覆盖. */
  @Test
  void recordWater_validAmount_overwrites() {
    DailyCheckIn checkIn = DailyCheckIn.defaultFor(1L, LocalDate.of(2026, 12, 17));

    checkIn.recordWater(750);
    checkIn.recordWater(500);

    assertThat(checkIn.getWaterMl()).isEqualTo(500);
  }

  /** 修改身体状态与训练完成情况时不影响已记录的饮水. */
  @Test
  void update_status_keepsWater() {
    DailyCheckIn checkIn = DailyCheckIn.defaultFor(1L, LocalDate.of(2026, 12, 17));
    checkIn.recordWater(1000);

    checkIn.update(Readiness.TIRED, true);

    assertThat(checkIn.getWaterMl()).isEqualTo(1000);
  }

  /** 饮水量超过 5000ml 时拒绝并说明合理范围. */
  @Test
  void recordWater_tooMuch_throwsOutOfRange() {
    DailyCheckIn checkIn = DailyCheckIn.defaultFor(1L, LocalDate.of(2026, 12, 17));

    assertThatThrownBy(() -> checkIn.recordWater(5250))
        .isInstanceOf(BusinessException.class)
        .hasMessage("饮水量(ml)须在 0~5000 之间，当前为 5250");
  }

  /** 记录昨晚睡眠：未记录时为空，记录后统一到 0.1 小时. */
  @Test
  void recordSleep_validHours_roundedToOneDecimal() {
    DailyCheckIn checkIn = DailyCheckIn.defaultFor(1L, LocalDate.of(2026, 12, 17));
    assertThat(checkIn.getSleepHours()).isNull();

    checkIn.recordSleep(new BigDecimal("7.25"));

    assertThat(checkIn.getSleepHours()).isEqualByComparingTo("7.3");
  }

  /** 睡眠超过 16 小时时拒绝并说明合理范围. */
  @Test
  void recordSleep_tooLong_throwsOutOfRange() {
    DailyCheckIn checkIn = DailyCheckIn.defaultFor(1L, LocalDate.of(2026, 12, 17));

    assertThatThrownBy(() -> checkIn.recordSleep(new BigDecimal("20")))
        .isInstanceOf(BusinessException.class)
        .hasMessage("睡眠时长(小时)须在 0~16 之间，当前为 20.0");
  }
}
