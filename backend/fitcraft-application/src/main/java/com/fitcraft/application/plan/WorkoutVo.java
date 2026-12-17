package com.fitcraft.application.plan;

import com.fitcraft.domain.training.WorkoutType;

/**
 * 训练类型视图.
 *
 * @param type 训练类型.
 * @param label 中文名称.
 * @param shortLabel 排期格子里的短名称.
 * @param durationMinutes 建议时长，单位分钟.
 * @param energyKcal 估算消耗，单位 kcal.
 * @param highImpact 是否含跳跃等高冲击动作.
 * @param focus 训练重点说明.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record WorkoutVo(
    WorkoutType type,
    String label,
    String shortLabel,
    int durationMinutes,
    int energyKcal,
    boolean highImpact,
    String focus) {}
