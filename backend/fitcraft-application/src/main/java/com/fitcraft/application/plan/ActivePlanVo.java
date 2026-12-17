package com.fitcraft.application.plan;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/**
 * 用户正在执行的方案视图.
 *
 * @param templateCode 来源内置方案编码；自定义方案为 null.
 * @param custom 是否为自定义方案.
 * @param name 方案名称.
 * @param durationWeeks 周期周数.
 * @param currentWeek 今天处于第几周.
 * @param completed 是否已走完整个周期.
 * @param todayDayOfWeek 今天是星期几（业务时区），一周日历据此默认选中当天.
 * @param startDate 开始执行日期.
 * @param settings 练与吃参数.
 * @param phases 分周阶段.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record ActivePlanVo(
    String templateCode,
    boolean custom,
    String name,
    int durationWeeks,
    int currentWeek,
    boolean completed,
    DayOfWeek todayDayOfWeek,
    LocalDate startDate,
    PlanSettingsVo settings,
    List<PlanPhaseVo> phases) {}
