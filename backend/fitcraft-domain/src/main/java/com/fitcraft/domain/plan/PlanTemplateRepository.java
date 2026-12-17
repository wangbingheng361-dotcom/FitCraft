package com.fitcraft.domain.plan;

import java.util.List;
import java.util.Optional;

/**
 * 内置方案仓储端口，实现位于 infrastructure 层.
 *
 * @author wbh.
 * @since 2026/12/16 21:59:40.
 */
public interface PlanTemplateRepository {

  /**
   * 查询上架中的内置方案，按运营排序返回，附带分周阶段.
   *
   * @return 内置方案列表.
   */
  List<PlanTemplate> findEnabled();

  /**
   * 按编码查询上架中的内置方案，用于启用.
   *
   * @param code 方案编码.
   * @return 方案；不存在或已下架时为空.
   */
  Optional<PlanTemplate> findEnabledByCode(String code);

  /**
   * 按编码查询内置方案（含已下架），用于展示用户正在执行的方案.
   *
   * @param code 方案编码.
   * @return 方案；不存在时为空.
   */
  Optional<PlanTemplate> findByCode(String code);
}
