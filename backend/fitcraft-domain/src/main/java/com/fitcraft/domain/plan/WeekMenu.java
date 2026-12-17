package com.fitcraft.domain.plan;

import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.nutrition.MealItem;
import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 一周餐单：周一到周日 7 天，可汇总为备餐采购清单.
 *
 * @param days 7 天的餐单，按周一到周日排列.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record WeekMenu(List<DayMenu> days) {

  /** 备餐清单的分组顺序；外食饮品不需要备餐，不列入. */
  private static final List<FoodCategory> PREP_CATEGORY_ORDER =
      List.of(FoodCategory.PROTEIN, FoodCategory.CARB, FoodCategory.VEGGIE, FoodCategory.FAT);

  /** 天数做不可变拷贝. */
  public WeekMenu {
    days = List.copyOf(days);
  }

  /**
   * 按星期取当天餐单.
   *
   * @param dayOfWeek 星期几.
   * @return 当天餐单.
   * @throws IllegalArgumentException 周餐单里没有这一天时.
   */
  public DayMenu day(DayOfWeek dayOfWeek) {
    return days.stream()
        .filter(day -> day.targets().dayOfWeek() == dayOfWeek)
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("周餐单缺少 " + dayOfWeek));
  }

  /**
   * 换入用户调整过的日子，其余日子保持方案推荐；备餐清单随之按调整后的餐单汇总.
   *
   * @param adjustedMeals 调整过的日子的四餐，按星期索引.
   * @return 新的周餐单.
   */
  public WeekMenu withAdjustedDays(Map<DayOfWeek, List<Meal>> adjustedMeals) {
    return new WeekMenu(
        days.stream()
            .map(day -> {
              List<Meal> meals = adjustedMeals.get(day.targets().dayOfWeek());
              return meals == null ? day : day.withMeals(meals);
            })
            .toList());
  }

  /**
   * 汇总一周备餐清单，口径与原型 {@code engine.js#calcWeeklyPrepSummary} 一致：按食材累计克重与餐数，按大类分组，组内按克重从多到少.
   *
   * @return 非空的分组，按蛋白质、主食、蔬果、油脂的顺序排列.
   */
  public List<PrepGroup> prepList() {
    Map<String, List<MealItem>> itemsByFood =
        days.stream()
            .flatMap(day -> day.meals().stream())
            .flatMap(meal -> meal.items().stream())
            .filter(item -> PREP_CATEGORY_ORDER.contains(item.food().getCategory()))
            .collect(
                Collectors.groupingBy(
                    item -> item.food().getCode(), LinkedHashMap::new, Collectors.toList()));
    List<PrepItem> prepItems =
        itemsByFood.values().stream()
            .map(items ->
                new PrepItem(
                    items.getFirst().food(),
                    items.stream().mapToInt(MealItem::grams).sum(),
                    items.size()))
            .toList();
    return PREP_CATEGORY_ORDER.stream()
        .map(category -> new PrepGroup(category, itemsOf(prepItems, category)))
        .filter(group -> !group.items().isEmpty())
        .toList();
  }

  /**
   * 取出某一大类的备餐食材，按克重从多到少排列（克重相同时保持首次出现的顺序）.
   *
   * @param prepItems 全部备餐食材.
   * @param category 食材大类.
   * @return 本类食材.
   */
  private static List<PrepItem> itemsOf(List<PrepItem> prepItems, FoodCategory category) {
    return prepItems.stream()
        .filter(item -> item.food().getCategory() == category)
        .sorted(Comparator.comparingInt(PrepItem::totalGrams).reversed())
        .toList();
  }
}
