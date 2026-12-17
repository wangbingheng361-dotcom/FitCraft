package com.fitcraft.infrastructure.persistence.nutrition;

import com.fitcraft.domain.nutrition.DietDay;
import com.fitcraft.domain.nutrition.EatingOutGuide;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodPortion;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.nutrition.MealInspiration;
import com.fitcraft.domain.nutrition.MealItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.mapstruct.Mapper;

/**
 * 饮食记录与饮食参考数据的 Row ↔ 领域对象转换.
 *
 * <p>聚合由多张表的行组装而成，用手写的 default 方法完成；{@link MealItem} 的营养由领域方法按克重计算，不落库.
 *
 * @author wbh.
 * @since 2026/12/17 03:24:00.
 */
@Mapper
public interface DietRowConverter {

  /**
   * Row 重建外食指南.
   *
   * @param row 表映射对象.
   * @return 外食指南.
   */
  EatingOutGuide toGuide(EatingOutGuideRow row);

  /**
   * 批量重建外食指南.
   *
   * @param rows 表映射对象列表.
   * @return 外食指南.
   */
  List<EatingOutGuide> toGuides(List<EatingOutGuideRow> rows);

  /**
   * 由每日餐单行与它的食材行重建饮食记录.
   *
   * @param row 每日餐单行.
   * @param itemRows 该日的食材行，按餐内顺序排列.
   * @param foodsByCode 食材，按编码索引.
   * @return 饮食记录.
   * @throws IllegalStateException 引用的食材不在食材库时（数据不完整，属于系统问题）.
   */
  default DietDay toDietDay(
      DietDayRow row, List<DietDayItemRow> itemRows, Map<String, Food> foodsByCode) {
    List<Meal> meals = new ArrayList<>();
    for (DietDayItemRow itemRow : itemRows) {
      Food food = foodsByCode.get(itemRow.getFoodCode());
      if (food == null) {
        throw new IllegalStateException("饮食记录引用了不存在的食材: " + itemRow.getFoodCode());
      }
      meals.add(new Meal(itemRow.getMealSlot(), List.of(MealItem.of(food, itemRow.getGrams()))));
    }
    DietDay merged = DietDay.create(row.getUserId(), row.getDietDate(), meals);
    return DietDay.builder()
        .id(row.getId())
        .userId(row.getUserId())
        .date(row.getDietDate())
        .meals(merged.getMeals())
        .build();
  }

  /**
   * 饮食记录拆成食材行，餐内顺序从 0 开始.
   *
   * @param dietDay 饮食记录.
   * @param dietDayId 每日餐单行的 id.
   * @return 食材行.
   */
  default List<DietDayItemRow> toItemRows(DietDay dietDay, Long dietDayId) {
    List<DietDayItemRow> rows = new ArrayList<>();
    for (Meal meal : dietDay.getMeals()) {
      for (int index = 0; index < meal.items().size(); index++) {
        MealItem item = meal.items().get(index);
        DietDayItemRow row = new DietDayItemRow();
        row.setDietDayId(dietDayId);
        row.setMealSlot(meal.slot());
        row.setFoodCode(item.food().getCode());
        row.setGrams(item.grams());
        row.setSortOrder(index);
        rows.add(row);
      }
    }
    return rows;
  }

  /**
   * 由灵感行与它的食材行重建餐食灵感.
   *
   * @param row 灵感行.
   * @param itemRows 该灵感的食材行，按顺序排列.
   * @return 餐食灵感.
   */
  default MealInspiration toInspiration(
      MealInspirationRow row, List<MealInspirationItemRow> itemRows) {
    List<FoodPortion> portions =
        itemRows.stream()
            .map(itemRow -> new FoodPortion(itemRow.getFoodCode(), itemRow.getGrams()))
            .toList();
    return new MealInspiration(
        row.getCode(), row.getMealSlot(), row.getScene(), row.getTitle(), portions);
  }
}
