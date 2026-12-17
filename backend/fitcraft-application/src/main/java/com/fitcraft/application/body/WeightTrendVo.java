package com.fitcraft.application.body;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 体重趋势视图：建档、当前与目标体重，以及最近 90 天的记录.
 *
 * @param today 今天.
 * @param earliestRecordDate 最早可以补记的日期（今天往前 60 天）.
 * @param startWeightKg 建档体重，单位 kg.
 * @param currentWeightKg 当前体重（最新一次记录），单位 kg.
 * @param targetWeightKg 目标体重，单位 kg.
 * @param changeKg 当前体重减去建档体重，单位 kg，负数表示减轻.
 * @param remainingKg 距目标体重还差多少，单位 kg.
 * @param records 最近 90 天的记录，按日期升序.
 * @author wbh.
 * @since 2026/12/17 17:44:16.
 */
public record WeightTrendVo(
    LocalDate today,
    LocalDate earliestRecordDate,
    BigDecimal startWeightKg,
    BigDecimal currentWeightKg,
    BigDecimal targetWeightKg,
    BigDecimal changeKg,
    BigDecimal remainingKg,
    List<WeightRecordVo> records) {}
