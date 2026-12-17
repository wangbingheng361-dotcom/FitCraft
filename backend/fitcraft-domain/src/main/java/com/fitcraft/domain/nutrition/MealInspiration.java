package com.fitcraft.domain.nutrition;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 场景餐食灵感：一键填入某一餐的搭配，来自原型 {@code data.js#MEAL_INSPIRATIONS}，参考数据由迁移写入.
 *
 * @param code 灵感编码.
 * @param slot 适用的餐次.
 * @param scene 场景，如“便利店通勤”.
 * @param title 名称，如“全麦吐司蛋奶组合”.
 * @param portions 食材与克重，按展示顺序排列.
 * @author wbh.
 * @since 2026/12/17 02:30:00.
 */
public record MealInspiration(
    String code, MealSlot slot, String scene, String title, List<FoodPortion> portions) {

  /** 校验必填，食材做不可变拷贝. */
  public MealInspiration {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(slot, "slot");
    Objects.requireNonNull(scene, "scene");
    Objects.requireNonNull(title, "title");
    portions = List.copyOf(portions);
  }

  /**
   * 用食材库解析为一餐.
   *
   * @param foodsByCode 食材，按编码索引.
   * @return 一餐.
   * @throws IllegalStateException 引用的食材不在食材库时（参考数据不完整，属于系统问题）.
   */
  public Meal toMeal(Map<String, Food> foodsByCode) {
    return new Meal(
        slot,
        portions.stream()
            .map(portion -> {
              Food food = foodsByCode.get(portion.foodCode());
              if (food == null) {
                throw new IllegalStateException("餐食灵感引用了不存在的食材: " + portion.foodCode());
              }
              return MealItem.of(food, portion.grams());
            })
            .toList());
  }
}
