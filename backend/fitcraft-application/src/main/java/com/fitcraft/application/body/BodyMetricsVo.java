package com.fitcraft.application.body;

import com.fitcraft.domain.body.BmiLevel;
import java.math.BigDecimal;

/**
 * 基础代谢指标视图，供今日页热量卡片与身体报告展示.
 *
 * @param bmi 体质指数.
 * @param bmiLevel BMI 分级.
 * @param bmiLevelLabel BMI 分级中文名称.
 * @param bmrKcal 基础代谢，单位 kcal.
 * @param tdeeKcal 每日总消耗，单位 kcal.
 * @param safeMinKcal 每日最低安全摄入，单位 kcal.
 * @param idealWeightMinKg 理想体重下限，单位 kg.
 * @param idealWeightMaxKg 理想体重上限，单位 kg.
 * @param waistHipRatio 腰臀比，无法计算时为 null.
 * @param waistHipRiskHigh 腰臀比是否偏高.
 * @param targetWaterMl 每日建议饮水量，单位 ml.
 * @author wbh.
 * @since 2026/12/15 05:38:52.
 */
public record BodyMetricsVo(
    BigDecimal bmi,
    BmiLevel bmiLevel,
    String bmiLevelLabel,
    int bmrKcal,
    int tdeeKcal,
    int safeMinKcal,
    BigDecimal idealWeightMinKg,
    BigDecimal idealWeightMaxKg,
    BigDecimal waistHipRatio,
    boolean waistHipRiskHigh,
    int targetWaterMl) {}
