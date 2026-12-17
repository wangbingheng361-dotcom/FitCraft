package com.fitcraft.domain.nutrition;

import java.util.Collection;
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

  /**
   * 按编码批量查询食材（含已下架的），用于方案餐单引用的食材.
   *
   * @param codes 食材编码.
   * @return 查到的食材；编码不存在时不返回对应项.
   */
  List<Food> findByCodes(Collection<String> codes);
}
