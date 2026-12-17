package com.fitcraft.application.plan;

import com.fitcraft.domain.plan.Readiness;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 今日视图：当日状态、执行中的方案与当日目标.
 *
 * @param date 今天的日期（业务时区）.
 * @param readiness 当日身体状态.
 * @param readinessLabel 当日身体状态中文名称.
 * @param workoutDone 当日训练是否已完成.
 * @param plan 执行中的方案；尚未启用方案时为 null，目标按默认参数计算.
 * @param targets 当日目标.
 * @param waterMl 当日已饮水量，单位 ml.
 * @param waterTargetMl 每日饮水目标，单位 ml，来自身体档案的代谢指标.
 * @param sleepHours 昨晚睡眠时长，单位小时；今天还没记录时为 null.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record TodayVo(
    LocalDate date,
    Readiness readiness,
    String readinessLabel,
    boolean workoutDone,
    TodayPlanVo plan,
    DayTargetsVo targets,
    int waterMl,
    int waterTargetMl,
    BigDecimal sleepHours) {}
