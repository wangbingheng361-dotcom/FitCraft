package com.fitcraft.infrastructure.persistence.nutrition;

import static com.fitcraft.infrastructure.persistence.nutrition.table.DietDayItemRowTableDef.DIET_DAY_ITEM_ROW;
import static com.fitcraft.infrastructure.persistence.nutrition.table.DietDayRowTableDef.DIET_DAY_ROW;

import com.fitcraft.domain.nutrition.DietDay;
import com.fitcraft.domain.nutrition.DietDayRepository;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 饮食记录仓储的 MyBatis-Flex 实现：一天一行 diet_day，食材存在 diet_day_item；保存时整体覆盖当天的食材.
 *
 * @author wbh.
 * @since 2026/12/17 03:24:00.
 */
@Repository
@RequiredArgsConstructor
public class DietDayRepositoryImpl implements DietDayRepository {

  /** diet_day Mapper. */
  private final DietDayMapper dayMapper;

  /** diet_day_item Mapper. */
  private final DietDayItemMapper itemMapper;

  /** 食材仓储，用于批量取回食材（含已下架的）. */
  private final FoodRepository foodRepository;

  /** Row 与领域模型的转换. */
  private final DietRowConverter converter;

  /**
   * 查询某天的饮食记录.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @return 饮食记录；当天没有调整过时为空.
   */
  @Override
  public Optional<DietDay> findByUserIdAndDate(Long userId, LocalDate date) {
    return findDayRow(userId, date).map(row -> assemble(List.of(row)).getFirst());
  }

  /**
   * 查询一段日期内的饮食记录.
   *
   * @param userId 用户 id.
   * @param from 起始日期（含）.
   * @param to 结束日期（含）.
   * @return 饮食记录，按日期排列.
   */
  @Override
  public List<DietDay> findByUserIdBetween(Long userId, LocalDate from, LocalDate to) {
    QueryWrapper query =
        QueryWrapper.create()
            .where(DIET_DAY_ROW.USER_ID.eq(userId))
            .and(DIET_DAY_ROW.DIET_DATE.between(from, to))
            .orderBy(DIET_DAY_ROW.DIET_DATE.asc());
    return assemble(dayMapper.selectListByQuery(query));
  }

  /**
   * 保存饮食记录：新建时插入每日餐单行，已存在时删掉旧食材行；再整体写入当天的食材行.
   *
   * @param dietDay 饮食记录.
   * @return 持久化后的饮食记录（带 id）.
   */
  @Override
  public DietDay save(DietDay dietDay) {
    DietDayRow row = new DietDayRow();
    row.setId(dietDay.getId());
    row.setUserId(dietDay.getUserId());
    row.setDietDate(dietDay.getDate());
    if (row.getId() == null) {
      dayMapper.insertSelective(row);
    } else {
      itemMapper.deleteByQuery(
          QueryWrapper.create().where(DIET_DAY_ITEM_ROW.DIET_DAY_ID.eq(row.getId())));
    }
    List<DietDayItemRow> itemRows = converter.toItemRows(dietDay, row.getId());
    if (!itemRows.isEmpty()) {
      itemMapper.insertBatch(itemRows);
    }
    return DietDay.builder()
        .id(row.getId())
        .userId(dietDay.getUserId())
        .date(dietDay.getDate())
        .meals(dietDay.getMeals())
        .build();
  }

  /**
   * 删除某天的饮食记录及其食材行.
   *
   * @param userId 用户 id.
   * @param date 日期.
   */
  @Override
  public void deleteByUserIdAndDate(Long userId, LocalDate date) {
    findDayRow(userId, date)
        .ifPresent(row -> {
          itemMapper.deleteByQuery(
              QueryWrapper.create().where(DIET_DAY_ITEM_ROW.DIET_DAY_ID.eq(row.getId())));
          dayMapper.deleteById(row.getId());
        });
  }

  /**
   * 查询某天的每日餐单行.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @return 每日餐单行；没有时为空.
   */
  private Optional<DietDayRow> findDayRow(Long userId, LocalDate date) {
    QueryWrapper query =
        QueryWrapper.create()
            .where(DIET_DAY_ROW.USER_ID.eq(userId))
            .and(DIET_DAY_ROW.DIET_DATE.eq(date));
    return Optional.ofNullable(dayMapper.selectOneByQuery(query));
  }

  /**
   * 批量取回食材行与食材，组装为饮食记录：不论多少天都只查两次.
   *
   * @param dayRows 每日餐单行.
   * @return 饮食记录，顺序与入参一致.
   */
  private List<DietDay> assemble(List<DietDayRow> dayRows) {
    if (dayRows.isEmpty()) {
      return List.of();
    }
    List<Long> dayIds = dayRows.stream().map(DietDayRow::getId).toList();
    QueryWrapper itemQuery =
        QueryWrapper.create()
            .where(DIET_DAY_ITEM_ROW.DIET_DAY_ID.in(dayIds))
            .orderBy(DIET_DAY_ITEM_ROW.SORT_ORDER.asc(), DIET_DAY_ITEM_ROW.ID.asc());
    Map<Long, List<DietDayItemRow>> itemsByDay =
        itemMapper.selectListByQuery(itemQuery).stream()
            .collect(Collectors.groupingBy(DietDayItemRow::getDietDayId));
    Set<String> foodCodes =
        itemsByDay.values().stream()
            .flatMap(List::stream)
            .map(DietDayItemRow::getFoodCode)
            .collect(Collectors.toSet());
    Map<String, Food> foodsByCode =
        foodRepository.findByCodes(foodCodes).stream()
            .collect(Collectors.toMap(Food::getCode, Function.identity()));
    return dayRows.stream()
        .map(row ->
            converter.toDietDay(row, itemsByDay.getOrDefault(row.getId(), List.of()), foodsByCode))
        .toList();
  }
}
