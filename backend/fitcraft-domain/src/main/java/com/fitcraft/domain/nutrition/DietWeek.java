package com.fitcraft.domain.nutrition;

import com.fitcraft.domain.shared.BusinessException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * 饮食记录的一周：周一到周日；用户只能查看和调整今天所在的这一周.
 *
 * @param monday 周一的日期.
 * @author wbh.
 * @since 2026/12/17 02:12:00.
 */
public record DietWeek(LocalDate monday) {

  /** 一周的天数. */
  private static final int DAYS = 7;

  /**
   * 校验周一必填且确实是周一.
   *
   * @throws IllegalArgumentException 给出的日期不是周一时.
   */
  public DietWeek {
    Objects.requireNonNull(monday, "monday");
    if (monday.getDayOfWeek() != DayOfWeek.MONDAY) {
      throw new IllegalArgumentException("一周须从周一开始：" + monday);
    }
  }

  /**
   * 取某天所在的一周.
   *
   * @param date 日期，通常是业务时区的今天.
   * @return 所在的一周.
   */
  public static DietWeek containing(LocalDate date) {
    return new DietWeek(date.with(DayOfWeek.MONDAY));
  }

  /**
   * 返回周日的日期.
   *
   * @return 周日.
   */
  public LocalDate sunday() {
    return monday.plusDays(DAYS - 1);
  }

  /**
   * 列出周一到周日的日期.
   *
   * @return 7 个日期，按顺序排列.
   */
  public List<LocalDate> dates() {
    return IntStream.range(0, DAYS).mapToObj(monday::plusDays).toList();
  }

  /**
   * 校验日期在本周内.
   *
   * @param date 要查看或调整的日期.
   * @throws BusinessException 日期不在本周时，错误码为 DATE_OUT_OF_WEEK.
   */
  public void checkContains(LocalDate date) {
    if (date.isBefore(monday) || date.isAfter(sunday())) {
      throw new BusinessException(
          NutritionErrorCode.DATE_OUT_OF_WEEK,
          "只能调整本周（" + monday + " ~ " + sunday() + "）的餐单，当前为 " + date);
    }
  }
}
