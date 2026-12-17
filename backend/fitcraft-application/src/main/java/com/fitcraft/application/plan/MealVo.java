package com.fitcraft.application.plan;

import com.fitcraft.domain.nutrition.MealSlot;
import java.util.List;

/**
 * 餐单里一餐的视图.
 *
 * @param slot 餐次.
 * @param slotLabel 餐次中文名称.
 * @param energyKcal 本餐热量，单位 kcal.
 * @param items 本餐食材.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record MealVo(MealSlot slot, String slotLabel, int energyKcal, List<MealItemVo> items) {}
