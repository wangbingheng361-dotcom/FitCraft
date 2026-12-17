package com.fitcraft.application.body;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 一次体重记录的视图.
 *
 * @param date 记录日期.
 * @param weightKg 体重，单位 kg.
 * @param bodyFatPct 体脂率，单位 %，未测为 null.
 * @param waistCm 腰围，单位 cm，未测为 null.
 * @author wbh.
 * @since 2026/12/17 17:44:16.
 */
public record WeightRecordVo(
    LocalDate date, BigDecimal weightKg, BigDecimal bodyFatPct, BigDecimal waistCm) {}
