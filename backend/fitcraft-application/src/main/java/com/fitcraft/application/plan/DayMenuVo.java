package com.fitcraft.application.plan;

import java.time.DayOfWeek;
import java.util.List;

/**
 * 一周执行日历里一天的视图：当天训练、饮食目标与四餐.
 *
 * @param dayOfWeek 星期几.
 * @param workout 当天排期的训练.
 * @param trainingDay 是否为训练日.
 * @param dietTag 当日饮食模式标签.
 * @param targetKcal 当日目标热量，单位 kcal.
 * @param plannedKcal 餐单合计热量，单位 kcal.
 * @param meals 四餐.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record DayMenuVo(
    DayOfWeek dayOfWeek,
    WorkoutVo workout,
    boolean trainingDay,
    String dietTag,
    int targetKcal,
    int plannedKcal,
    List<MealVo> meals) {}
