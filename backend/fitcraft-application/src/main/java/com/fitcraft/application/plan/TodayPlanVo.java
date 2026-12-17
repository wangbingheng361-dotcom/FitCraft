package com.fitcraft.application.plan;

/**
 * 今日页顶部展示的执行中方案摘要.
 *
 * @param name 方案名称.
 * @param currentWeek 今天处于第几周.
 * @param durationWeeks 周期周数.
 * @param custom 是否为自定义方案.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record TodayPlanVo(String name, int currentWeek, int durationWeeks, boolean custom) {}
