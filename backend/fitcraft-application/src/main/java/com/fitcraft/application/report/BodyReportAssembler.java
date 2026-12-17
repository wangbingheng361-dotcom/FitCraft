package com.fitcraft.application.report;

import com.fitcraft.application.body.BodyAssembler;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.report.BodyReport;
import com.fitcraft.domain.report.DimensionScore;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 身体报告的对象转换：领域报告 → Vo.
 *
 * @author wbh.
 * @since 2026/12/17 17:44:38.
 */
@Mapper(uses = BodyAssembler.class)
public interface BodyReportAssembler {

  /**
   * 报告转视图.
   *
   * @param report 领域报告.
   * @param body 身体档案快照.
   * @param plan 当前方案.
   * @param period 统计区间.
   * @param streakDays 连续打卡天数.
   * @return 报告视图.
   */
  @Mapping(target = "planName", source = "plan.name")
  @Mapping(target = "planStartDate", source = "plan.startDate")
  @Mapping(target = "statsFrom", source = "period.from")
  @Mapping(target = "statsTo", source = "period.to")
  @Mapping(target = "streakDays", source = "streakDays")
  @Mapping(target = "overallScore", source = "report.overallScore")
  @Mapping(target = "scores", source = "report.scores")
  @Mapping(target = "currentWeightKg", source = "body.profile.measurement.weightKg")
  @Mapping(target = "weightChangeKg", source = "report.weightChangeKg")
  @Mapping(target = "bodyFatChangePct", source = "report.bodyFatChangePct")
  @Mapping(target = "musclePreservationLabel", source = "report.musclePreservationLabel")
  @Mapping(target = "plateau", source = "report.plateau")
  @Mapping(target = "workoutDone", source = "report.workoutDone")
  @Mapping(target = "workoutDue", source = "report.workoutDue")
  @Mapping(target = "avgSleepHours", source = "report.avgSleepHours")
  @Mapping(target = "avgWaterMl", source = "report.avgWaterMl")
  @Mapping(target = "metrics", source = "body.metrics")
  @Mapping(target = "prescriptions", source = "report.prescriptions")
  BodyReportVo toVo(
      BodyReport report, BodySnapshot body, UserPlan plan, ReportPeriod period, int streakDays);

  /**
   * 单个维度得分转视图.
   *
   * @param score 维度得分.
   * @return 得分视图.
   */
  @Mapping(target = "label", source = "dimension.label")
  ReportScoreVo toVo(DimensionScore score);
}
