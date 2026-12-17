package com.fitcraft.application.plan;

import com.fitcraft.domain.nutrition.FoodCategory;
import java.util.List;

/**
 * 备餐清单里一类食材的视图.
 *
 * @param category 食材大类.
 * @param categoryLabel 食材大类中文名称.
 * @param items 本类食材，按一周克重从多到少排列.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record PrepGroupVo(FoodCategory category, String categoryLabel, List<PrepItemVo> items) {}
