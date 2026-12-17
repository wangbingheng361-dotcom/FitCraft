package com.fitcraft.domain.plan;

import java.util.List;
import lombok.Builder;

/**
 * 方案安全把关结果，口径与原型 {@code engine.js#validateCustomPlan} 一致.
 *
 * @param status 总体结论.
 * @param score 把关得分，满分 100，最低 25.
 * @param trainingDayKcal 训练日热量（不含训练消耗回补），单位 kcal.
 * @param restDayKcal 休息日热量，单位 kcal.
 * @param trainingDays 每周训练日数量.
 * @param estimatedWeeks 按当前缺口预计达成目标体重的周数.
 * @param issues 各项结果；全部通过时只有一条绿色结论.
 * @param suggestedSettings 一键修正后的参数；全部通过时与原参数相同.
 * @author wbh.
 * @since 2026/12/16 22:08:30.
 */
@Builder
public record PlanCheckResult(
    CheckStatus status,
    int score,
    int trainingDayKcal,
    int restDayKcal,
    int trainingDays,
    int estimatedWeeks,
    List<PlanIssue> issues,
    PlanSettings suggestedSettings) {

  /**
   * 判断是否允许启用方案.
   *
   * @return 不存在红色拦截项时返回 true.
   */
  public boolean allowsActivation() {
    return status != CheckStatus.BLOCKED;
  }

  /**
   * 列出红色拦截项的结论，用于拒绝启用时的提示.
   *
   * @return 红色拦截项的结论.
   */
  public List<String> blockingTitles() {
    return issues.stream()
        .filter(issue -> issue.level() == IssueLevel.RED)
        .map(PlanIssue::title)
        .toList();
  }
}
