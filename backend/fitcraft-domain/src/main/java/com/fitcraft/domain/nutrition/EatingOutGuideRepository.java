package com.fitcraft.domain.nutrition;

import java.util.List;

/**
 * 外食指南仓储（只读参考数据）.
 *
 * @author wbh.
 * @since 2026/12/17 02:30:00.
 */
public interface EatingOutGuideRepository {

  /**
   * 查询全部外食指南.
   *
   * @return 指南，按运营排序.
   */
  List<EatingOutGuide> findAll();
}
