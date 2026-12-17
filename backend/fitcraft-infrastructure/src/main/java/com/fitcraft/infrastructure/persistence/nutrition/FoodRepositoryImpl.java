package com.fitcraft.infrastructure.persistence.nutrition;

import static com.fitcraft.infrastructure.persistence.nutrition.table.FoodRowTableDef.FOOD_ROW;

import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 食材仓储的 MyBatis-Flex 实现.
 *
 * @author wbh.
 * @since 2026/12/15 06:09:12.
 */
@Repository
@RequiredArgsConstructor
public class FoodRepositoryImpl implements FoodRepository {

  /** food Mapper. */
  private final FoodMapper foodMapper;

  /** Row 与领域模型的转换. */
  private final FoodRowConverter converter;

  /**
   * 查询启用中的食材，按运营排序返回.
   *
   * @param category 食材大类；为 null 时返回全部大类.
   * @return 食材列表.
   */
  @Override
  public List<Food> findEnabled(FoodCategory category) {
    QueryWrapper query = QueryWrapper.create().where(FOOD_ROW.ENABLED.eq(true));
    if (category != null) {
      query.and(FOOD_ROW.CATEGORY.eq(category.name()));
    }
    query.orderBy(FOOD_ROW.SORT_ORDER.asc(), FOOD_ROW.ID.asc());
    return converter.toDomains(foodMapper.selectListByQuery(query));
  }

  /**
   * 按编码批量查询食材（含已下架的）.
   *
   * @param codes 食材编码.
   * @return 查到的食材.
   */
  @Override
  public List<Food> findByCodes(Collection<String> codes) {
    if (codes.isEmpty()) {
      return List.of();
    }
    QueryWrapper query = QueryWrapper.create().where(FOOD_ROW.CODE.in(codes));
    return converter.toDomains(foodMapper.selectListByQuery(query));
  }
}
