package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.MealSlot;
import java.util.List;

/**
 * 一天里的一餐.
 *
 * @param slot 餐次.
 * @param slotLabel 餐次中文名称.
 * @param energyKcal 本餐热量，单位 kcal.
 * @param budgetKcal 本餐建议预算，单位 kcal，按当日目标与餐次占比给出.
 * @param items 本餐食材.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record DietMealVo(
    MealSlot slot, String slotLabel, int energyKcal, int budgetKcal, List<DietItemVo> items) {}
