package com.fitcraft.domain.plan;

import java.util.List;

/**
 * 餐单模板仓储端口，实现位于 infrastructure 层.
 *
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public interface MealTemplateRepository {

  /**
   * 查询全部餐单模板.
   *
   * @return 餐单模板，每个种类一份.
   */
  List<MealTemplate> findAll();
}
