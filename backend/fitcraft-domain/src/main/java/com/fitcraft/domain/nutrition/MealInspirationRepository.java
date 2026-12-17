package com.fitcraft.domain.nutrition;

import java.util.List;

/**
 * 餐食灵感仓储（只读参考数据）.
 *
 * @author wbh.
 * @since 2026/12/17 02:30:00.
 */
public interface MealInspirationRepository {

  /**
   * 查询全部餐食灵感.
   *
   * @return 灵感，按运营排序.
   */
  List<MealInspiration> findAll();
}
