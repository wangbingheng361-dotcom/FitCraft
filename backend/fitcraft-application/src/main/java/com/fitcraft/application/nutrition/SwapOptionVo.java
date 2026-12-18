package com.fitcraft.application.nutrition;

/**
 * 一个等值换菜候选.
 *
 * @param foodCode 候选食材编码.
 * @param foodName 候选食材名称.
 * @param grams 换算后的克重，单位 g.
 * @param handPortion 按换算后克重生成的份量描述，如 约1.5拳.
 * @param nutrition 换算后克重的营养.
 * @param kcalDiff 与原食材的热量差，单位 kcal，正数表示更高.
 * @param custom 是否为本人的自定义食材（没有食材图片）.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record SwapOptionVo(
    String foodCode,
    String foodName,
    int grams,
    String handPortion,
    NutritionVo nutrition,
    int kcalDiff,
    boolean custom) {}
