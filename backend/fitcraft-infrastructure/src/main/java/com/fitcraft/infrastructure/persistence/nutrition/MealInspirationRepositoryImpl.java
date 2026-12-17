package com.fitcraft.infrastructure.persistence.nutrition;

import static com.fitcraft.infrastructure.persistence.nutrition.table.MealInspirationItemRowTableDef.MEAL_INSPIRATION_ITEM_ROW;
import static com.fitcraft.infrastructure.persistence.nutrition.table.MealInspirationRowTableDef.MEAL_INSPIRATION_ROW;

import com.fitcraft.domain.nutrition.MealInspiration;
import com.fitcraft.domain.nutrition.MealInspirationRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 餐食灵感仓储的 MyBatis-Flex 实现（只读参考数据）.
 *
 * @author wbh.
 * @since 2026/12/17 03:24:00.
 */
@Repository
@RequiredArgsConstructor
public class MealInspirationRepositoryImpl implements MealInspirationRepository {

  /** meal_inspiration Mapper. */
  private final MealInspirationMapper inspirationMapper;

  /** meal_inspiration_item Mapper. */
  private final MealInspirationItemMapper itemMapper;

  /** Row 与领域模型的转换. */
  private final DietRowConverter converter;

  /**
   * 查询全部餐食灵感：灵感与食材各查一次，在内存中组装.
   *
   * @return 灵感，按运营排序.
   */
  @Override
  public List<MealInspiration> findAll() {
    List<MealInspirationRow> rows =
        inspirationMapper.selectListByQuery(
            QueryWrapper.create()
                .orderBy(MEAL_INSPIRATION_ROW.SORT_ORDER.asc(), MEAL_INSPIRATION_ROW.ID.asc()));
    Map<String, List<MealInspirationItemRow>> itemsByCode =
        itemMapper
            .selectListByQuery(
                QueryWrapper.create().orderBy(MEAL_INSPIRATION_ITEM_ROW.SORT_ORDER.asc()))
            .stream()
            .collect(Collectors.groupingBy(MealInspirationItemRow::getInspirationCode));
    return rows.stream()
        .map(
            row -> converter.toInspiration(row, itemsByCode.getOrDefault(row.getCode(), List.of())))
        .toList();
  }
}
