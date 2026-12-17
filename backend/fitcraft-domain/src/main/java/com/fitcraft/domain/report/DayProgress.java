package com.fitcraft.domain.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * 身体报告统计用的单日执行情况，由应用层从当天的饮食评估、当日目标和打卡汇总而来.
 *
 * @param date 日期.
 * @param dietScore 当天的饮食评分，0 表示没有可评分的饮食.
 * @param proteinG 当天吃到的蛋白质，单位 g.
 * @param targetProteinG 当天的蛋白目标，单位 g.
 * @param trainingDay 按方案当天是否是训练日（休息、拉伸不算）.
 * @param workoutDone 当天是否已完成训练.
 * @param waterMl 当天饮水量，单位 ml，0 表示没有记录.
 * @param sleepHours 当天记录的昨晚睡眠，单位小时；没有记录时为 null.
 * @author wbh.
 * @since 2026/12/17 17:38:20.
 */
public record DayProgress(
    LocalDate date,
    int dietScore,
    BigDecimal proteinG,
    int targetProteinG,
    boolean trainingDay,
    boolean workoutDone,
    int waterMl,
    BigDecimal sleepHours) {

  /** 校验日期与蛋白质必填. */
  public DayProgress {
    Objects.requireNonNull(date, "date");
    Objects.requireNonNull(proteinG, "proteinG");
  }
}
