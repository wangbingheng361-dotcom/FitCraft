package com.fitcraft.infrastructure.persistence.plan;

import static com.fitcraft.infrastructure.persistence.plan.table.MealTemplateItemRowTableDef.MEAL_TEMPLATE_ITEM_ROW;

import com.fitcraft.domain.plan.MealTemplate;
import com.fitcraft.domain.plan.MealTemplateItem;
import com.fitcraft.domain.plan.MealTemplateKind;
import com.fitcraft.domain.plan.MealTemplateRepository;
import com.fitcraft.domain.plan.MealTemplateVariant;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 餐单模板仓储的 MyBatis-Flex 实现：一次查出全部模板食材后按模板种类与版本分组.
 *
 * @author wbh.
 * @since 2026/12/16 23:02:40.
 */
@Repository
@RequiredArgsConstructor
public class MealTemplateRepositoryImpl implements MealTemplateRepository {

  /** meal_template_item Mapper. */
  private final MealTemplateItemMapper itemMapper;

  /** 领域模型与 Row 的转换. */
  private final PlanRowConverter converter;

  /**
   * 查询全部餐单模板.
   *
   * @return 餐单模板，每个种类的每个版本一份，模板内食材按运营排序.
   */
  @Override
  public List<MealTemplate> findAll() {
    QueryWrapper query =
        QueryWrapper.create()
            .orderBy(
                MEAL_TEMPLATE_ITEM_ROW.TEMPLATE.asc(),
                MEAL_TEMPLATE_ITEM_ROW.VARIANT.asc(),
                MEAL_TEMPLATE_ITEM_ROW.SORT_ORDER.asc());
    Map<MealTemplateKind, Map<MealTemplateVariant, List<MealTemplateItem>>> itemsByKind =
        itemMapper.selectListByQuery(query).stream()
            .collect(
                Collectors.groupingBy(
                    MealTemplateItemRow::getTemplate,
                    LinkedHashMap::new,
                    Collectors.groupingBy(
                        MealTemplateItemRow::getVariant,
                        LinkedHashMap::new,
                        Collectors.mapping(converter::toTemplateItem, Collectors.toList()))));
    return itemsByKind.entrySet().stream()
        .flatMap(kind ->
            kind.getValue().entrySet().stream()
                .map(variant ->
                    new MealTemplate(kind.getKey(), variant.getKey(), variant.getValue())))
        .toList();
  }
}
