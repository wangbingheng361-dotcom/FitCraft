package com.fitcraft.application.body;

import com.fitcraft.domain.body.ActivityLevel;
import com.fitcraft.domain.body.Gender;
import com.fitcraft.domain.body.Injury;
import java.math.BigDecimal;
import java.util.Set;

/**
 * 身体档案视图，字段与档案编辑表单一一对应.
 *
 * @param gender 生理性别.
 * @param birthYear 出生年份.
 * @param heightCm 身高，单位 cm.
 * @param weightKg 当前体重，单位 kg.
 * @param bodyFatPct 体脂率，单位 %，未测量时为 null.
 * @param waistCm 腰围，单位 cm，未测量时为 null.
 * @param hipCm 臀围，单位 cm，未测量时为 null.
 * @param startWeightKg 建档体重，单位 kg.
 * @param targetWeightKg 目标体重，单位 kg.
 * @param activityLevel 日常活动水平.
 * @param injuries 伤病与敏感部位.
 * @param injuryNotice 伤病安全提示：系统按通用做法做的训练调整、系统局限与就医建议；无伤病时为 null.
 * @author wbh.
 * @since 2026/12/15 05:38:52.
 */
public record BodyProfileVo(
    Gender gender,
    int birthYear,
    BigDecimal heightCm,
    BigDecimal weightKg,
    BigDecimal bodyFatPct,
    BigDecimal waistCm,
    BigDecimal hipCm,
    BigDecimal startWeightKg,
    BigDecimal targetWeightKg,
    ActivityLevel activityLevel,
    Set<Injury> injuries,
    String injuryNotice) {}
