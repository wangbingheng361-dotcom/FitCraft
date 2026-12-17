package com.fitcraft.domain.body;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitcraft.domain.shared.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * 体重记录测试：记录日期范围、同日覆盖，以及最新记录同步到身体档案.
 *
 * @author wbh.
 * @since 2026/12/17 17:33:00.
 */
class WeightRecordTest {

  /** 今天：2026-12-17 周四. */
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);

  /** 可以补记今天及之前 60 天内的记录. */
  @Test
  void record_withinBackfillWindow_accepted() {
    assertThatCode(() -> WeightRecord.record(1L, TODAY, TODAY, measurement("61.2", "27.6")))
        .doesNotThrowAnyException();
    WeightRecord oldest =
        WeightRecord.record(1L, TODAY.minusDays(60), TODAY, measurement("62", null));

    assertThat(oldest.getMeasurement().weightKg()).isEqualByComparingTo("62.0");
  }

  /** 不能记录明天，也不能补记 60 天以前. */
  @Test
  void record_outsideBackfillWindow_throwsDateOutOfRange() {
    assertDateOutOfRange(
        () -> WeightRecord.record(1L, TODAY.plusDays(1), TODAY, measurement("61", null)),
        "只能记录今天及之前 60 天内的身体数据，当前为 2026-12-18");
    assertDateOutOfRange(
        () -> WeightRecord.record(1L, TODAY.minusDays(61), TODAY, measurement("61", null)),
        "只能记录今天及之前 60 天内的身体数据，当前为 2026-10-17");
  }

  /** 同一天再次记录时整体覆盖：这次没填的体脂率不再保留. */
  @Test
  void overwrite_sameDay_replacesWholeMeasurement() {
    WeightRecord record = WeightRecord.record(1L, TODAY, TODAY, measurement("61.2", "27.6"));

    record.overwrite(measurement("61.0", null), TODAY);

    assertThat(record.getMeasurement().weightKg()).isEqualByComparingTo("61.0");
    assertThat(record.getMeasurement().bodyFatPct()).isNull();
  }

  /** 超出补记范围的旧记录不能再改. */
  @Test
  void overwrite_recordOlderThanWindow_throwsDateOutOfRange() {
    WeightRecord record =
        WeightRecord.record(1L, TODAY.minusDays(60), TODAY, measurement("61.2", null));

    assertDateOutOfRange(
        () -> record.overwrite(measurement("61", null), TODAY.plusDays(1)),
        "只能记录今天及之前 60 天内的身体数据，当前为 2026-10-18");
  }

  /** 最新记录同步到档案：体重以记录为准，记录里没填的体脂率、腰围、臀围沿用档案原值. */
  @Test
  void recordMeasurement_latestRecord_keepsUnfilledFields() {
    BodyProfile profile =
        BodyProfile.create(
            1L,
            new PersonalInfo(Gender.FEMALE, 1999, new BigDecimal("164")),
            new BodyMeasurement(
                new BigDecimal("63.8"),
                new BigDecimal("29.1"),
                new BigDecimal("76"),
                new BigDecimal("95")),
            new BigDecimal("55"),
            new FitnessCondition(ActivityLevel.LIGHT, Set.of()));

    profile.recordMeasurement(
        new BodyMeasurement(new BigDecimal("61.2"), null, new BigDecimal("74"), null));

    BodyMeasurement synced = profile.getMeasurement();
    assertThat(synced.weightKg()).isEqualByComparingTo("61.2");
    assertThat(synced.bodyFatPct()).isEqualByComparingTo("29.1");
    assertThat(synced.waistCm()).isEqualByComparingTo("74");
    assertThat(synced.hipCm()).isEqualByComparingTo("95");
    assertThat(profile.weightChangeKg()).isEqualByComparingTo("-2.6");
    assertThat(profile.remainingToTargetKg()).isEqualByComparingTo("6.2");
  }

  /**
   * 构造体重与体脂率.
   *
   * @param weightKg 体重.
   * @param bodyFatPct 体脂率，可空.
   * @return 身体测量.
   */
  private static BodyMeasurement measurement(String weightKg, String bodyFatPct) {
    return new BodyMeasurement(
        new BigDecimal(weightKg),
        bodyFatPct == null ? null : new BigDecimal(bodyFatPct),
        null,
        null);
  }

  /**
   * 断言记录日期超出范围（3004）.
   *
   * @param action 被测动作.
   * @param message 期望的提示.
   */
  private static void assertDateOutOfRange(Runnable action, String message) {
    assertThatThrownBy(action::run)
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> {
              assertThat(e.getErrorCode()).isEqualTo(BodyErrorCode.RECORD_DATE_OUT_OF_RANGE);
              assertThat(e.getMessage()).isEqualTo(message);
            });
  }
}
