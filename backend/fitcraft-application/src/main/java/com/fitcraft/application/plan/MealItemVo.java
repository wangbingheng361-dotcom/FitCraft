package com.fitcraft.application.plan;

/**
 * 餐单里一份食材的视图.
 *
 * @param foodCode 食材编码，前端据此定位图片.
 * @param foodName 食材名称.
 * @param grams 克重，单位 g.
 * @param energyKcal 热量，单位 kcal.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record MealItemVo(String foodCode, String foodName, int grams, int energyKcal) {}
