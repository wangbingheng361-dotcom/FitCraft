package com.fitcraft.application.report;

import com.fitcraft.application.body.BodyMetricsVo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 阶段身体报告视图.
 *
 * @param planName 当前方案名称.
 * @param planStartDate 方案开始日期，体重变化从这里算起.
 * @param statsFrom 饮食、训练、睡眠饮水的统计起始日期.
 * @param statsTo 统计截止日期，即今天.
 * @param streakDays 连续打卡天数.
 * @param overallScore 综合评分，0~100.
 * @param scores 五维得分.
 * @param currentWeightKg 当前体重，单位 kg.
 * @param weightChangeKg 本周期体重变化，单位 kg，负数表示减轻；没有记录时为 null.
 * @param bodyFatChangePct 本周期体脂率变化，单位 %；记录不足两次时为 null.
 * @param musclePreservationLabel 保肌评价.
 * @param plateau 是否进入平台期.
 * @param workoutDone 本周已完成训练次数.
 * @param workoutDue 本周到今天为止应完成的训练次数.
 * @param avgSleepHours 平均睡眠，单位小时；没有记录时为 null.
 * @param avgWaterMl 平均饮水，单位 ml；没有记录时为 null.
 * @param metrics 基础代谢指标（BMR、TDEE、BMI、腰臀比、饮水目标等）.
 * @param prescriptions 下阶段调整建议.
 * @author wbh.
 * @since 2026/12/17 17:44:38.
 */
public record BodyReportVo(
    String planName,
    LocalDate planStartDate,
    LocalDate statsFrom,
    LocalDate statsTo,
    int streakDays,
    int overallScore,
    List<ReportScoreVo> scores,
    BigDecimal currentWeightKg,
    BigDecimal weightChangeKg,
    BigDecimal bodyFatChangePct,
    String musclePreservationLabel,
    boolean plateau,
    int workoutDone,
    int workoutDue,
    BigDecimal avgSleepHours,
    Integer avgWaterMl,
    BodyMetricsVo metrics,
    List<String> prescriptions) {}
