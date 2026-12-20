package com.fitcraft.application.plan;

import com.fitcraft.domain.training.WorkoutType;

/**
 * 方案预览中单日的建议训练与营养预算.
 *
 * @param recommendedWorkout 结合身体状况调整后的训练.
 * @param targetKcal 目标能量，单位 kcal.
 * @param proteinG 蛋白质目标，单位 g.
 * @param carbsG 碳水化合物目标，单位 g.
 * @param fatG 脂肪目标，单位 g.
 * @param fiberG 膳食纤维目标，单位 g.
 * @author Codex.
 * @since 2026/12/20 01:01:31.
 */
public record TemplateDayVo(
    WorkoutType recommendedWorkout,
    int targetKcal,
    int proteinG,
    int carbsG,
    int fatG,
    int fiberG) {}
