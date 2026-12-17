package com.fitcraft.domain.nutrition;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 用户调整过的某一天的饮食记录（聚合根）：没有记录的日子沿用方案推荐的餐单.
 *
 * <p>四餐总是按餐次顺序齐全；整体保存，用户清空某一餐时该餐为空而不是回到推荐.
 *
 * @author wbh.
 * @since 2026/12/17 02:12:00.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class DietDay {

  /** 主键，未持久化时为 null. */
  private final Long id;

  /** 所属用户 id. */
  private final Long userId;

  /** 日期（业务时区）. */
  private final LocalDate date;

  /** 四餐，按餐次顺序排列. */
  private List<Meal> meals;

  /**
   * 记录某一天调整后的餐单.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @param meals 各餐；缺少的餐次视为空，重复的餐次按出现顺序合并.
   * @return 新的饮食记录.
   */
  public static DietDay create(Long userId, LocalDate date, List<Meal> meals) {
    return new DietDay(
        null,
        Objects.requireNonNull(userId, "userId"),
        Objects.requireNonNull(date, "date"),
        normalize(meals));
  }

  /**
   * 整体替换当天的餐单.
   *
   * @param newMeals 各餐；缺少的餐次视为空，重复的餐次按出现顺序合并.
   */
  public void update(List<Meal> newMeals) {
    this.meals = normalize(newMeals);
  }

  /**
   * 往某一餐末尾追加食材，同一种食材不合并，与原型一致.
   *
   * @param slot 餐次.
   * @param items 追加的食材.
   */
  public void addItems(MealSlot slot, List<MealItem> items) {
    this.meals =
        meals.stream().map(meal -> meal.slot() == slot ? meal.append(items) : meal).toList();
  }

  /**
   * 用一整餐替换同餐次的原有食材，如应用餐食灵感.
   *
   * @param meal 新的一餐.
   */
  public void replaceMeal(Meal meal) {
    this.meals =
        meals.stream().map(existing -> existing.slot() == meal.slot() ? meal : existing).toList();
  }

  /**
   * 整理成按餐次顺序齐全的四餐.
   *
   * @param meals 各餐.
   * @return 四餐.
   */
  private static List<Meal> normalize(List<Meal> meals) {
    Map<MealSlot, List<MealItem>> itemsBySlot = new EnumMap<>(MealSlot.class);
    for (Meal meal : meals) {
      itemsBySlot.computeIfAbsent(meal.slot(), slot -> new ArrayList<>()).addAll(meal.items());
    }
    return Arrays.stream(MealSlot.values())
        .map(slot -> new Meal(slot, itemsBySlot.getOrDefault(slot, List.of())))
        .toList();
  }
}
