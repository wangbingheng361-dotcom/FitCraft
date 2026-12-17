package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.MealSlot;
import java.util.List;

/**
 * 场景餐食灵感：一键填入对应餐次.
 *
 * @param code 灵感编码；应用灵感时作为接口路径参数.
 * @param slot 适用餐次.
 * @param slotLabel 餐次中文名称.
 * @param scene 场景.
 * @param title 名称.
 * @param energyKcal 合计热量，单位 kcal.
 * @param items 食材与克重.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record MealInspirationVo(
    String code,
    MealSlot slot,
    String slotLabel,
    String scene,
    String title,
    int energyKcal,
    List<DietItemVo> items) {}
