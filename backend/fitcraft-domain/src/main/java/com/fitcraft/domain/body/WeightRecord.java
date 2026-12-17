package com.fitcraft.domain.body;

import com.fitcraft.domain.shared.BusinessException;
import java.time.LocalDate;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 体重记录聚合根：用户某一天的体重，可附带体脂率与腰围，每人每天一条，再次记录时整体覆盖.
 *
 * <p>最新一条记录与身体档案的当前测量保持一致（见 {@link BodyProfile#recordMeasurement}）；{@code builder()} 只供仓储重建.
 *
 * @author wbh.
 * @since 2026/12/17 17:37:42.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class WeightRecord {

  /** 最多可以补记多少天以前的数据. */
  public static final int BACKFILL_DAYS = 60;

  /** 主键，未持久化时为 null. */
  private final Long id;

  /** 所属用户 id. */
  private final Long userId;

  /** 记录日期（业务时区）. */
  private final LocalDate date;

  /** 测量值：体重必填，体脂率、腰围可空，不含臀围. */
  private BodyMeasurement measurement;

  /**
   * 新建某一天的体重记录.
   *
   * @param userId 用户 id.
   * @param date 记录日期.
   * @param today 今天.
   * @param measurement 测量值，臀围不记录.
   * @return 未持久化的记录.
   * @throws BusinessException 日期晚于今天或早于 60 天前时，错误码为 RECORD_DATE_OUT_OF_RANGE.
   */
  public static WeightRecord record(
      Long userId, LocalDate date, LocalDate today, BodyMeasurement measurement) {
    checkDate(Objects.requireNonNull(date, "date"), today);
    return new WeightRecord(
        null,
        Objects.requireNonNull(userId, "userId"),
        date,
        Objects.requireNonNull(measurement, "measurement").withoutHip());
  }

  /**
   * 同一天再次记录：整体覆盖，这次没填的体脂率、腰围不再保留.
   *
   * @param newMeasurement 新的测量值.
   * @param today 今天.
   * @throws BusinessException 这条记录已早于 60 天前时，错误码为 RECORD_DATE_OUT_OF_RANGE.
   */
  public void overwrite(BodyMeasurement newMeasurement, LocalDate today) {
    checkDate(date, today);
    this.measurement = Objects.requireNonNull(newMeasurement, "measurement").withoutHip();
  }

  /**
   * 校验记录日期在今天及之前 60 天内.
   *
   * @param date 记录日期.
   * @param today 今天.
   * @throws BusinessException 超出范围时，错误码为 RECORD_DATE_OUT_OF_RANGE.
   */
  private static void checkDate(LocalDate date, LocalDate today) {
    Objects.requireNonNull(today, "today");
    if (date.isAfter(today) || date.isBefore(today.minusDays(BACKFILL_DAYS))) {
      throw new BusinessException(
          BodyErrorCode.RECORD_DATE_OUT_OF_RANGE,
          "只能记录今天及之前 " + BACKFILL_DAYS + " 天内的身体数据，当前为 " + date);
    }
  }
}
