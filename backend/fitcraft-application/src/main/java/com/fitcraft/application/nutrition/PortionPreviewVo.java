package com.fitcraft.application.nutrition;

import java.math.BigDecimal;

/**
 * 份量预览：调整份量时实时展示的克重、份数与营养，由领域模型换算.
 *
 * @param foodCode 食材编码.
 * @param grams 克重，单位 g；按份数预览时为换算后的克重，保存餐单时直接使用.
 * @param units 最接近的份数，精度 0.5；不到四分之一份时为 0.
 * @param handPortion 份量描述，如 1拳、约1.5拳.
 * @param nutrition 该克重的营养.
 * @author wbh.
 * @since 2026/12/18 00:51:41.
 */
public record PortionPreviewVo(
    String foodCode, int grams, BigDecimal units, String handPortion, NutritionVo nutrition) {}
