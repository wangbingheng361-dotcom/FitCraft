package com.fitcraft.application.plan;

import com.fitcraft.domain.plan.CheckStatus;
import java.util.List;

/**
 * 方案安全把关结果视图.
 *
 * @param status 总体结论：BLOCKED 时不允许启用.
 * @param statusLabel 总体结论中文名称.
 * @param score 把关得分，25~100.
 * @param trainingDayKcal 训练日热量，单位 kcal.
 * @param restDayKcal 休息日热量，单位 kcal.
 * @param trainingDays 每周训练日数量.
 * @param estimatedWeeks 预计达成目标体重的周数.
 * @param issues 各项结果.
 * @param suggestedSettings 一键修正后的参数.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record PlanCheckVo(
    CheckStatus status,
    String statusLabel,
    int score,
    int trainingDayKcal,
    int restDayKcal,
    int trainingDays,
    int estimatedWeeks,
    List<PlanIssueVo> issues,
    PlanSettingsVo suggestedSettings) {}
