package com.fitcraft.domain.report;

import com.fitcraft.domain.body.BmiLevel;
import com.fitcraft.domain.body.WeightRecord;
import com.fitcraft.domain.plan.PlanGoal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * 生成身体报告所需的输入.
 *
 * @param goal 当前方案的目标.
 * @param bmiLevel 当前 BMI 分级.
 * @param targetWaterMl 每日饮水目标，单位 ml.
 * @param today 今天.
 * @param days 本周一到今天的执行情况.
 * @param weights 本周期的体重记录：方案开始前最后一条（没有则为开始后第一条）到最新一条.
 * @author wbh.
 * @since 2026/12/17 17:38:20.
 */
public record BodyReportInput(
    PlanGoal goal,
    BmiLevel bmiLevel,
    int targetWaterMl,
    LocalDate today,
    List<DayProgress> days,
    List<WeightRecord> weights) {

  /** 校验必填项，集合做不可变拷贝. */
  public BodyReportInput {
    Objects.requireNonNull(goal, "goal");
    Objects.requireNonNull(bmiLevel, "bmiLevel");
    Objects.requireNonNull(today, "today");
    days = List.copyOf(days);
    weights = List.copyOf(weights);
  }
}
