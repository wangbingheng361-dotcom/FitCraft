package com.fitcraft.application.plan;

import com.fitcraft.domain.plan.DietStrategy;
import com.fitcraft.domain.plan.PlanGoal;
import com.fitcraft.domain.training.WorkoutType;
import java.math.BigDecimal;
import java.util.List;

/**
 * 方案的练与吃参数视图；自定义方案编辑器可直接回填这些字段.
 *
 * @param goal 方案目标.
 * @param goalLabel 方案目标中文名称.
 * @param dietStrategy 饮食策略.
 * @param dietStrategyLabel 饮食策略中文名称.
 * @param deficitKcal 基础热量缺口，单位 kcal，负数表示盈余.
 * @param weeklyRateKg 期望每周减重，单位 kg，负数表示增重.
 * @param sessionMinutes 单次训练时长，单位分钟.
 * @param durationLabel 课表中正式训练的时长范围.
 * @param schedule 周一到周日的训练类型.
 * @param trainingDays 每周训练日数量.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record PlanSettingsVo(
    PlanGoal goal,
    String goalLabel,
    DietStrategy dietStrategy,
    String dietStrategyLabel,
    int deficitKcal,
    BigDecimal weeklyRateKg,
    int sessionMinutes,
    String durationLabel,
    List<WorkoutType> schedule,
    int trainingDays) {}
