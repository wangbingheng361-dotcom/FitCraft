package com.fitcraft.infrastructure.persistence.nutrition;

import static com.fitcraft.infrastructure.persistence.nutrition.table.FoodRowTableDef.FOOD_ROW;

import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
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

  /** 自定义食材的排序值：排在系统食材（从 10 开始）之前，同为 0 时按添加顺序. */
  private static final int CUSTOM_SORT_ORDER = 0;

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
  public List<Food> findVisibleTo(Long userId, FoodCategory category) {
    QueryWrapper query =
        QueryWrapper.create()
            .where(FOOD_ROW.ENABLED.eq(true))
            .and(FOOD_ROW.OWNER_USER_ID.isNull().or(FOOD_ROW.OWNER_USER_ID.eq(userId)));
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

  @Override
  public Optional<Food> findEnabledByCode(String code) {
    QueryWrapper query =
        QueryWrapper.create().where(FOOD_ROW.CODE.eq(code)).and(FOOD_ROW.ENABLED.eq(true));
    return Optional.ofNullable(foodMapper.selectOneByQuery(query)).map(converter::toDomain);
  }

  @Override
  public int countCustom(Long ownerUserId) {
    return Math.toIntExact(foodMapper.selectCountByQuery(ownedEnabled(ownerUserId)));
  }

  @Override
  public boolean existsCustomName(Long ownerUserId, String name) {
    return foodMapper.selectCountByQuery(ownedEnabled(ownerUserId).and(FOOD_ROW.NAME.eq(name))) > 0;
  }

  @Override
  public Food save(Food food) {
    FoodRow row = converter.toRow(food);
    row.setSortOrder(CUSTOM_SORT_ORDER);
    row.setEnabled(true);
    foodMapper.insertSelective(row);
    return converter.toDomain(row);
  }

  @Override
  public void remove(Food food) {
    FoodRow row = new FoodRow();
    row.setId(food.getId());
    row.setEnabled(false);
    foodMapper.update(row);
  }

  /**
   * 用户启用中的自定义食材的查询条件.
   *
   * @param ownerUserId 用户 id.
   * @return 查询条件.
   */
  private static QueryWrapper ownedEnabled(Long ownerUserId) {
    return QueryWrapper.create()
        .where(FOOD_ROW.OWNER_USER_ID.eq(ownerUserId))
        .and(FOOD_ROW.ENABLED.eq(true));
  }
}
