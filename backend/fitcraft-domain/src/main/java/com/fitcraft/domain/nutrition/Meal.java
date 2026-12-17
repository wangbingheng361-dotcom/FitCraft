package com.fitcraft.domain.nutrition;

import com.fitcraft.domain.shared.BusinessException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * 一餐：方案推荐餐单与用户饮食记录共用.
 *
 * @param slot 餐次.
 * @param items 本餐食材，按添加顺序排列.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record Meal(MealSlot slot, List<MealItem> items) {

  /** 每餐最多的食材数. */
  public static final int MAX_ITEMS = 20;

  /**
   * 校验餐次必填、食材数不超过上限，食材做不可变拷贝.
   *
   * @throws BusinessException 食材数超过上限时，错误码为 MEAL_OUT_OF_RANGE.
   */
  public Meal {
    Objects.requireNonNull(slot, "slot");
    items = List.copyOf(items);
    if (items.size() > MAX_ITEMS) {
      throw new BusinessException(
          NutritionErrorCode.MEAL_OUT_OF_RANGE,
          slot.getLabel() + "最多 " + MAX_ITEMS + " 种食材，当前为 " + items.size() + " 种");
    }
  }

  /**
   * 四餐都为空的一天.
   *
   * @return 按餐次顺序排列的四个空餐.
   */
  public static List<Meal> emptyDay() {
    return Arrays.stream(MealSlot.values()).map(slot -> new Meal(slot, List.of())).toList();
  }

  /**
   * 在末尾追加食材.
   *
   * @param extra 追加的食材.
   * @return 追加后的一餐.
   */
  public Meal append(List<MealItem> extra) {
    return new Meal(slot, Stream.concat(items.stream(), extra.stream()).toList());
  }

  /**
   * 合计本餐热量.
   *
   * @return 本餐热量，单位 kcal.
   */
  public int energyKcal() {
    return items.stream().mapToInt(item -> item.nutrition().energyKcal()).sum();
  }

  /**
   * 合计本餐营养.
   *
   * @return 本餐营养成分.
   */
  public NutritionFacts nutrition() {
    return NutritionFacts.sum(items.stream().map(MealItem::nutrition).toList());
  }
}
