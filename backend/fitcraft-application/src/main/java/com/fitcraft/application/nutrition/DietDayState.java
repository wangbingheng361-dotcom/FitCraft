package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.DietEvaluation;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.plan.DayTargets;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * 某一天饮食的计算结果，供组装视图：目标、生效的餐单（调整过的或方案推荐的）与评分.
 *
 * @param date 日期.
 * @param today 是否为今天.
 * @param customized 是否调整过.
 * @param targets 当日目标.
 * @param meals 生效的四餐.
 * @param evaluation 评分结果.
 * @author wbh.
 * @since 2026/12/17 03:45:00.
 */
public record DietDayState(
    LocalDate date,
    boolean today,
    boolean customized,
    DayTargets targets,
    List<Meal> meals,
    DietEvaluation evaluation) {

  /** 校验必填，餐单做不可变拷贝. */
  public DietDayState {
    Objects.requireNonNull(date, "date");
    Objects.requireNonNull(targets, "targets");
    Objects.requireNonNull(evaluation, "evaluation");
    meals = List.copyOf(meals);
  }
}
