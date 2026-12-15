package com.fitcraft.domain.body;

import com.fitcraft.domain.shared.DecimalRange;
import java.math.BigDecimal;
import lombok.Builder;

/**
 * 由身体档案推算的基础代谢指标，是每日热量预算与安全把关的输入.
 *
 * @param bmi 体质指数，保留 1 位小数.
 * @param bmiLevel BMI 分级.
 * @param bmrKcal 基础代谢（Mifflin-St Jeor），单位 kcal.
 * @param tdeeKcal 每日总消耗 = BMR × 活动系数，单位 kcal.
 * @param safeMinKcal 每日最低安全摄入 = max(BMR, 性别绝对底线)，单位 kcal.
 * @param idealWeightRange 理想体重区间（BMI 19.5–23.5 对应的体重），单位 kg.
 * @param waistHipRatio 腰臀比，保留 2 位小数；腰围或臀围缺失时为 null.
 * @param waistHipRiskHigh 腰臀比是否达到性别风险阈值；无法计算时为 false.
 * @param targetWaterMl 每日建议饮水量 = 体重 × 33，单位 ml.
 * @author wbh.
 * @since 2026/12/15 05:10:32.
 */
@Builder
public record BodyMetrics(
    BigDecimal bmi,
    BmiLevel bmiLevel,
    int bmrKcal,
    int tdeeKcal,
    int safeMinKcal,
    DecimalRange idealWeightRange,
    BigDecimal waistHipRatio,
    boolean waistHipRiskHigh,
    int targetWaterMl) {}
