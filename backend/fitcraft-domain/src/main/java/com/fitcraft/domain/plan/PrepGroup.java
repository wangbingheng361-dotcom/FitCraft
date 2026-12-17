package com.fitcraft.domain.plan;

import com.fitcraft.domain.nutrition.FoodCategory;
import java.util.List;
import java.util.Objects;

/**
 * 备餐清单里的一类食材，按一周合计克重从多到少排列.
 *
 * @param category 食材大类.
 * @param items 本类食材.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record PrepGroup(FoodCategory category, List<PrepItem> items) {

  /** 校验大类必填，食材做不可变拷贝. */
  public PrepGroup {
    Objects.requireNonNull(category, "category");
    items = List.copyOf(items);
  }
}
