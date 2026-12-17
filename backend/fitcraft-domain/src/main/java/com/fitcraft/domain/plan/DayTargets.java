package com.fitcraft.domain.plan;

import com.fitcraft.domain.training.WorkoutType;
import java.time.DayOfWeek;
import java.util.List;
import lombok.Builder;

/**
 * 某一天的练与吃目标，口径与原型 {@code engine.js#calcDayTargets} 一致.
 *
 * @param dayOfWeek 星期几.
 * @param scheduledWorkout 方案排期的训练类型.
 * @param recommendedWorkout 结合当日状态建议执行的训练；疲惫或生理期时为拉伸恢复.
 * @param trainingDay 按排期是否为训练日，决定缺口增量与碳水占比.
 * @param dietStrategy 饮食策略.
 * @param dietTag 当日饮食模式标签.
 * @param dayDeficitKcal 当日热量缺口，单位 kcal，负数表示盈余.
 * @param extraBurnKcal 已完成训练的消耗，单位 kcal；未完成为 0.
 * @param targetKcal 当日目标热量，单位 kcal，不低于安全底线.
 * @param proteinG 蛋白质目标，单位 g.
 * @param carbsG 碳水目标，单位 g.
 * @param fatG 脂肪目标，单位 g.
 * @param fiberG 膳食纤维目标，单位 g.
 * @param adjustmentNote 状态或护栏调整说明；无调整时为 null.
 * @param mealBudgets 四餐热量预算，按餐次顺序排列.
 * @author wbh.
 * @since 2026/12/16 22:04:15.
 */
@Builder
public record DayTargets(
    DayOfWeek dayOfWeek,
    WorkoutType scheduledWorkout,
    WorkoutType recommendedWorkout,
    boolean trainingDay,
    DietStrategy dietStrategy,
    String dietTag,
    int dayDeficitKcal,
    int extraBurnKcal,
    int targetKcal,
    int proteinG,
    int carbsG,
    int fatG,
    int fiberG,
    String adjustmentNote,
    List<MealBudget> mealBudgets) {}
