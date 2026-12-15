package com.fitcraft.application.nutrition;

import java.math.BigDecimal;

/**
 * 营养成分视图；食材库中表示每 100g 含量，餐单中表示单份或合计含量.
 *
 * @param energyKcal 能量，单位 kcal.
 * @param proteinG 蛋白质，单位 g.
 * @param carbsG 碳水化合物，单位 g.
 * @param fatG 脂肪，单位 g.
 * @param fiberG 膳食纤维，单位 g.
 * @param sodiumMg 钠，单位 mg.
 * @author wbh.
 * @since 2026/12/15 05:44:20.
 */
public record NutritionVo(
    int energyKcal,
    BigDecimal proteinG,
    BigDecimal carbsG,
    BigDecimal fatG,
    BigDecimal fiberG,
    int sodiumMg) {}
