package com.fitcraft.domain.nutrition;

import static com.fitcraft.domain.nutrition.FoodCatalogFixtures.item;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitcraft.domain.shared.BusinessException;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 饮食记录与餐单校验测试.
 *
 * @author wbh.
 * @since 2026/12/17 02:50:00.
 */
class DietDayTest {

  /** 测试日期：周四. */
  private static final LocalDate THURSDAY = LocalDate.of(2026, 12, 17);

  /** 只给出部分餐次时补齐为按顺序排列的四餐，缺少的为空. */
  @Test
  void create_partialSlots_fillsFourSlotsInOrder() {
    DietDay day =
        DietDay.create(
            1L, THURSDAY, List.of(new Meal(MealSlot.DINNER, List.of(item("shrimp", 150)))));

    assertThat(day.getMeals())
        .extracting(Meal::slot)
        .containsExactly(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.DINNER, MealSlot.SNACK);
    assertThat(day.getMeals().get(2).items()).extracting(MealItem::grams).containsExactly(150);
    assertThat(day.getMeals().get(0).items()).isEmpty();
  }

  /** 同一餐次出现多次时按出现顺序合并. */
  @Test
  void update_duplicateSlots_mergesInOrder() {
    DietDay day = DietDay.create(1L, THURSDAY, Meal.emptyDay());

    day.update(
        List.of(
            new Meal(MealSlot.LUNCH, List.of(item("brown_rice", 150))),
            new Meal(MealSlot.LUNCH, List.of(item("broccoli", 150)))));

    assertThat(day.getMeals().get(1).items())
        .extracting(mealItem -> mealItem.food().getCode())
        .containsExactly("brown_rice", "broccoli");
  }

  /** 一键补足往指定餐次末尾追加食材，已有的同种食材不合并. */
  @Test
  void addItems_existingFood_appendsWithoutMerging() {
    DietDay day =
        DietDay.create(
            1L, THURSDAY, List.of(new Meal(MealSlot.DINNER, List.of(item("broccoli", 150)))));

    day.addItems(MealSlot.DINNER, List.of(item("broccoli", 150), item("shrimp", 150)));

    assertThat(day.getMeals().get(2).items())
        .extracting(mealItem -> mealItem.food().getCode(), MealItem::grams)
        .containsExactly(tuple("broccoli", 150), tuple("broccoli", 150), tuple("shrimp", 150));
    assertThat(day.getMeals().get(1).items()).isEmpty();
  }

  /** 应用餐食灵感替换同餐次的全部食材，其它餐次不变. */
  @Test
  void replaceMeal_inspiration_replacesOnlyThatSlot() {
    DietDay day =
        DietDay.create(
            1L,
            THURSDAY,
            List.of(
                new Meal(MealSlot.BREAKFAST, List.of(item("oats", 50))),
                new Meal(MealSlot.LUNCH, List.of(item("brown_rice", 150)))));

    day.replaceMeal(new Meal(MealSlot.BREAKFAST, List.of(item("whole_wheat_bread", 70))));

    assertThat(day.getMeals())
        .extracting(meal -> meal.items().stream().map(i -> i.food().getCode()).toList())
        .containsExactly(List.of("whole_wheat_bread"), List.of("brown_rice"), List.of(), List.of());
  }

  /** 克重超出 10~1000g 时拒绝并说明食材与合理范围. */
  @Test
  void mealItem_gramsOutOfRange_throwsWithFoodName() {
    assertThatThrownBy(() -> item("oats", 1200))
        .isInstanceOf(BusinessException.class)
        .hasMessage("纯燕麦片的克重须在 10~1000g 之间，当前为 1200g");
  }

  /** 餐食灵感按食材库解析为一餐. */
  @Test
  void toMeal_inspiration_resolvesFoods() {
    MealInspiration inspiration =
        new MealInspiration(
            "quick_b",
            MealSlot.BREAKFAST,
            "居家快手",
            "燕麦牛奶水煮蛋",
            List.of(new FoodPortion("oats", 45), new FoodPortion("skim_milk", 250)));

    Meal meal = inspiration.toMeal(FoodCatalogFixtures.BY_CODE);

    assertThat(meal.slot()).isEqualTo(MealSlot.BREAKFAST);
    assertThat(meal.items())
        .extracting(mealItem -> mealItem.food().getCode(), MealItem::grams)
        .containsExactly(tuple("oats", 45), tuple("skim_milk", 250));
  }
}
