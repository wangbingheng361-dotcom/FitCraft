package com.fitcraft.application.training;

import java.util.List;

/**
 * 训练课视图：训练类型、按当前用户伤病调整后的动作，以及伤病安全提示.
 *
 * @param workout 训练类型.
 * @param totalSets 实际执行动作的组数合计.
 * @param exercises 动作，按执行顺序排列.
 * @param safetyNotice 伤病安全提示：系统按通用做法做的调整、系统局限与就医建议；用户没有伤病时为 null.
 * @author wbh.
 * @since 2026/12/17 00:30:20.
 */
public record WorkoutRoutineVo(
    WorkoutVo workout, int totalSets, List<ExerciseVo> exercises, String safetyNotice) {}
