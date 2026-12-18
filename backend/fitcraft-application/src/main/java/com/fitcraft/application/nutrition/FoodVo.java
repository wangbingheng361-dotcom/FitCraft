package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodWarning;
import com.fitcraft.domain.nutrition.GlycemicIndex;
import com.fitcraft.domain.nutrition.SwapGroup;
import java.util.List;

/**
 * 食材库条目视图.
 *
 * @param code 食材编码，前端据此定位食材图片（自定义食材没有图片）.
 * @param name 食材名称.
 * @param category 食材大类.
 * @param swapGroup 等值换菜分组.
 * @param glycemicIndex 升糖指数等级.
 * @param defaultGrams 推荐单份克重，单位 g.
 * @param handPortion 推荐单份的份量描述，如 1拳、半个.
 * @param portionUnit 份量单位，按份量记录时使用.
 * @param tags 展示标签.
 * @param warning 放纵食物预警，普通食材为 null.
 * @param per100g 每 100g 营养成分.
 * @param defaultPortion 推荐单份的营养成分，由领域模型折算，前端直接展示.
 * @param custom 是否为本人的自定义食材；可修改、删除，没有食材图片.
 * @author wbh.
 * @since 2026/12/15 05:44:20.
 */
public record FoodVo(
    String code,
    String name,
    FoodCategory category,
    SwapGroup swapGroup,
    GlycemicIndex glycemicIndex,
    int defaultGrams,
    String handPortion,
    PortionUnitVo portionUnit,
    List<String> tags,
    FoodWarning warning,
    NutritionVo per100g,
    NutritionVo defaultPortion,
    boolean custom) {}
