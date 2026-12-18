package com.fitcraft.application.nutrition;

import java.math.BigDecimal;

/**
 * 份量预览的查询条件：按克重或按份数二选一.
 *
 * @param foodCode 食材编码.
 * @param grams 克重，单位 g；按份数预览时为 null.
 * @param units 份数，按半份调整；按克重预览时为 null.
 * @author wbh.
 * @since 2026/12/18 00:51:41.
 */
public record FoodPortionQuery(String foodCode, Integer grams, BigDecimal units) {}
