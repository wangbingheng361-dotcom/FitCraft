package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodWarning;

/**
 * 一餐里的一份食材.
 *
 * @param foodCode 食材编码.
 * @param foodName 食材名称.
 * @param category 食材大类.
 * @param grams 克重，单位 g.
 * @param handPortion 按克重生成的份量描述，如 2个、约1.5拳.
 * @param portionUnit 份量单位，按份量调整时使用.
 * @param nutrition 该克重的营养.
 * @param highGi 是否为高 GI 食材.
 * @param warning 放纵预警；没有时为 null.
 * @param warningLabel 放纵预警中文名称；没有时为 null.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record DietItemVo(
    String foodCode,
    String foodName,
    FoodCategory category,
    int grams,
    String handPortion,
    PortionUnitVo portionUnit,
    NutritionVo nutrition,
    boolean highGi,
    FoodWarning warning,
    String warningLabel) {}
