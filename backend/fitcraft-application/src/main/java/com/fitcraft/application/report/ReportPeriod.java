package com.fitcraft.application.report;

import java.time.LocalDate;
import java.util.Objects;

/**
 * 身体报告的统计区间：本周一到今天；方案晚于周一开始时从方案开始日算起.
 *
 * @param from 起始日期（含）.
 * @param to 结束日期（含），即今天.
 * @author wbh.
 * @since 2026/12/17 17:44:38.
 */
public record ReportPeriod(LocalDate from, LocalDate to) {

  /** 校验起止日期. */
  public ReportPeriod {
    Objects.requireNonNull(from, "from");
    Objects.requireNonNull(to, "to");
  }

  /**
   * 判断日期是否在统计区间内.
   *
   * @param date 日期.
   * @return 在区间内时返回 true.
   */
  public boolean contains(LocalDate date) {
    return !date.isBefore(from) && !date.isAfter(to);
  }
}
