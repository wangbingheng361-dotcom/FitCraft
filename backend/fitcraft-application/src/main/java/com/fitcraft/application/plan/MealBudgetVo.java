package com.fitcraft.application.plan;

import com.fitcraft.domain.nutrition.MealSlot;

/**
 * 一餐热量预算视图.
 *
 * @param slot 餐次.
 * @param slotLabel 餐次中文名称.
 * @param energyKcal 预算热量，单位 kcal.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record MealBudgetVo(MealSlot slot, String slotLabel, int energyKcal) {}
