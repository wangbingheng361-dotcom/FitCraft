package com.fitcraft.application.plan;

import com.fitcraft.application.training.WorkoutVo;
import com.fitcraft.domain.plan.DietStrategy;
import java.time.DayOfWeek;
import java.util.List;

/**
 * 某一天的练与吃目标视图.
 *
 * @param dayOfWeek 星期几.
 * @param scheduledWorkout 方案排期的训练.
 * @param recommendedWorkout 结合当日状态建议执行的训练.
 * @param trainingDay 按排期是否为训练日.
 * @param dietStrategy 饮食策略.
 * @param dietStrategyLabel 饮食策略中文名称.
 * @param dietTag 当日饮食模式标签.
 * @param dayDeficitKcal 当日热量缺口，单位 kcal，负数表示盈余.
 * @param extraBurnKcal 已完成训练的消耗，单位 kcal.
 * @param targetKcal 当日目标热量，单位 kcal.
 * @param proteinG 蛋白质目标，单位 g.
 * @param carbsG 碳水目标，单位 g.
 * @param fatG 脂肪目标，单位 g.
 * @param fiberG 膳食纤维目标，单位 g.
 * @param adjustmentNote 状态或护栏调整说明，无调整时为 null.
 * @param mealBudgets 四餐热量预算.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record DayTargetsVo(
    DayOfWeek dayOfWeek,
    WorkoutVo scheduledWorkout,
    WorkoutVo recommendedWorkout,
    boolean trainingDay,
    DietStrategy dietStrategy,
    String dietStrategyLabel,
    String dietTag,
    int dayDeficitKcal,
    int extraBurnKcal,
    int targetKcal,
    int proteinG,
    int carbsG,
    int fatG,
    int fiberG,
    String adjustmentNote,
    List<MealBudgetVo> mealBudgets) {}
