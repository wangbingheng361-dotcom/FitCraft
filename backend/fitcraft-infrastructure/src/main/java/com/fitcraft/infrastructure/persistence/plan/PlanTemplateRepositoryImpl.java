package com.fitcraft.infrastructure.persistence.plan;

import static com.fitcraft.infrastructure.persistence.plan.table.PlanTemplatePhaseRowTableDef.PLAN_TEMPLATE_PHASE_ROW;
import static com.fitcraft.infrastructure.persistence.plan.table.PlanTemplateRowTableDef.PLAN_TEMPLATE_ROW;

import com.fitcraft.domain.plan.PlanPhase;
import com.fitcraft.domain.plan.PlanTemplate;
import com.fitcraft.domain.plan.PlanTemplateRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 内置方案仓储的 MyBatis-Flex 实现：方案与分周阶段分两次批量查询后在内存组装.
 *
 * @author wbh.
 * @since 2026/12/16 23:02:40.
 */
@Repository
@RequiredArgsConstructor
public class PlanTemplateRepositoryImpl implements PlanTemplateRepository {

  /** plan_template Mapper. */
  private final PlanTemplateMapper templateMapper;

  /** plan_template_phase Mapper. */
  private final PlanTemplatePhaseMapper phaseMapper;

  /** 领域模型与 Row 的转换. */
  private final PlanRowConverter converter;

  /**
   * 查询上架中的内置方案，按运营排序返回.
   *
   * @return 内置方案列表.
   */
  @Override
  public List<PlanTemplate> findEnabled() {
    QueryWrapper query =
        QueryWrapper.create()
            .where(PLAN_TEMPLATE_ROW.ENABLED.eq(true))
            .orderBy(PLAN_TEMPLATE_ROW.SORT_ORDER.asc(), PLAN_TEMPLATE_ROW.ID.asc());
    return withPhases(templateMapper.selectListByQuery(query));
  }

  /**
   * 按编码查询上架中的内置方案.
   *
   * @param code 方案编码.
   * @return 方案；不存在或已下架时为空.
   */
  @Override
  public Optional<PlanTemplate> findEnabledByCode(String code) {
    QueryWrapper query =
        QueryWrapper.create()
            .where(PLAN_TEMPLATE_ROW.CODE.eq(code))
            .and(PLAN_TEMPLATE_ROW.ENABLED.eq(true));
    return findOne(query);
  }

  /**
   * 按编码查询内置方案（含已下架）.
   *
   * @param code 方案编码.
   * @return 方案；不存在时为空.
   */
  @Override
  public Optional<PlanTemplate> findByCode(String code) {
    return findOne(QueryWrapper.create().where(PLAN_TEMPLATE_ROW.CODE.eq(code)));
  }

  /**
   * 查询单个方案并附带分周阶段.
   *
   * @param query 查询条件.
   * @return 方案；查不到时为空.
   */
  private Optional<PlanTemplate> findOne(QueryWrapper query) {
    return Optional.ofNullable(templateMapper.selectOneByQuery(query))
        .flatMap(row -> withPhases(List.of(row)).stream().findFirst());
  }

  /**
   * 一次查出这些方案的全部分周阶段，按方案编码组装.
   *
   * @param rows 方案 Row.
   * @return 内置方案，顺序与入参一致.
   */
  private List<PlanTemplate> withPhases(List<PlanTemplateRow> rows) {
    if (rows.isEmpty()) {
      return List.of();
    }
    List<String> codes = rows.stream().map(PlanTemplateRow::getCode).toList();
    QueryWrapper phaseQuery =
        QueryWrapper.create()
            .where(PLAN_TEMPLATE_PHASE_ROW.TEMPLATE_CODE.in(codes))
            .orderBy(PLAN_TEMPLATE_PHASE_ROW.WEEK_NO.asc());
    Map<String, List<PlanPhase>> phasesByCode =
        phaseMapper.selectListByQuery(phaseQuery).stream()
            .collect(
                Collectors.groupingBy(
                    PlanTemplatePhaseRow::getTemplateCode,
                    Collectors.mapping(converter::toPhase, Collectors.toList())));
    return rows.stream()
        .map(row -> converter.toTemplate(row, phasesByCode.getOrDefault(row.getCode(), List.of())))
        .toList();
  }
}
