package com.fitcraft.domain.nutrition;

import java.util.List;

/**
 * 食材仓储端口，实现位于 infrastructure 层.
 *
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
public interface FoodRepository {

  /**
   * 查询启用中的食材，按大类与运营排序返回.
   *
   * @param category 食材大类；为 null 时返回全部大类.
   * @return 食材列表，没有数据时为空列表.
   */
  List<Food> findEnabled(FoodCategory category);
}
