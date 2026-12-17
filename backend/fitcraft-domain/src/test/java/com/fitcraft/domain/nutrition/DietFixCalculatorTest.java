package com.fitcraft.domain.nutrition;

import static com.fitcraft.domain.nutrition.FoodCatalogFixtures.item;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitcraft.domain.shared.BusinessException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link DietFixCalculator} 测试：目标取林晚周一（目标 1594 kcal、安全下限 1341 kcal），补足加餐的整份为全麦吐司 70g（172 kcal）、希腊酸奶
 * 150g（98 kcal）、坚果 15g（92 kcal）.
 *
 * @author wbh.
 * @since 2026/12/17 16:15:42.
 */
class DietFixCalculatorTest {

  /** 林晚周一的目标. */
  private static final DietTargets LIN_WAN_MONDAY =
      new DietTargets(1594, 1341, 101, 44, 25, "训练日 · 中高碳供能");

  /** 补足加餐的整份. */
  private static final List<MealItem> BELOW_BMR_PORTIONS =
      List.of(item("whole_wheat_bread", 70), item("greek_yogurt", 150), item("mixed_nuts", 15));

  /** 被测计算. */
  private final DietFixCalculator calculator = new DietFixCalculator();

  /** 只差 8 kcal（1333 kcal）：只补全麦吐司 10g（25 kcal），不再整份追加 362 kcal 冲过预算. */
  @Test
  void fixItems_belowBmrSmallGap_addsOnlyWhatCoversGap() {
    List<Meal> meals = dayOf(item("boiled_egg", 170), item("tofu", 130));

    List<MealItem> items =
        calculator.fixItems(DietAlertCode.BELOW_BMR, BELOW_BMR_PORTIONS, meals, LIN_WAN_MONDAY);

    assertThat(energyOf(meals)).isEqualTo(1333);
    assertThat(items)
        .extracting(fix -> fix.food().getCode(), MealItem::grams)
        .containsExactly(tuple("whole_wheat_bread", 10));
  }

  /** 差 321 kcal（1020 kcal）：吐司、酸奶整份共 270 kcal，剩余 51 kcal 由坚果 10g（61 kcal）补足. */
  @Test
  void fixItems_belowBmrMediumGap_addsInOrderAndTrimsLast() {
    List<Meal> meals = dayOf(item("purple_potato", 80));

    List<MealItem> items =
        calculator.fixItems(DietAlertCode.BELOW_BMR, BELOW_BMR_PORTIONS, meals, LIN_WAN_MONDAY);

    assertThat(energyOf(meals)).isEqualTo(1020);
    assertThat(items)
        .extracting(fix -> fix.food().getCode(), MealItem::grams)
        .containsExactly(
            tuple("whole_wheat_bread", 70), tuple("greek_yogurt", 150), tuple("mixed_nuts", 10));
  }

  /** 极端节食差 1068 kcal：缺口超过整份，与原型一致补完整份，提醒仍保留. */
  @Test
  void fixItems_belowBmrLargeGap_addsFullPortions() {
    List<Meal> meals =
        List.of(
            new Meal(
                MealSlot.BREAKFAST, List.of(item("boiled_egg", 50), item("black_coffee", 350))),
            new Meal(MealSlot.LUNCH, List.of(item("broccoli", 150), item("chicken_breast", 80))),
            new Meal(MealSlot.DINNER, List.of(item("cucumber", 150))));

    List<MealItem> items =
        calculator.fixItems(DietAlertCode.BELOW_BMR, BELOW_BMR_PORTIONS, meals, LIN_WAN_MONDAY);

    assertThat(items).isEqualTo(BELOW_BMR_PORTIONS);
  }

  /** 已不低于安全下限时没有缺口可补，拒绝. */
  @Test
  void fixItems_belowBmrWithoutGap_throwsNotApplicable() {
    List<Meal> meals = dayOf(item("boiled_egg", 170), item("tofu", 140));

    assertThatThrownBy(() ->
            calculator.fixItems(DietAlertCode.BELOW_BMR, BELOW_BMR_PORTIONS, meals, LIN_WAN_MONDAY))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> {
              assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.FIX_NOT_APPLICABLE);
              assertThat(e.getMessage()).isEqualTo("当天热量已不低于安全下限（1341 kcal），无需补足加餐");
            });
  }

  /** 其它提醒按营养素补充，追加固定份量：蛋白不足补虾仁 150g. */
  @Test
  void fixItems_lowProtein_addsFixedPortion() {
    List<MealItem> shrimp = List.of(item("shrimp", 150));

    List<MealItem> items =
        calculator.fixItems(DietAlertCode.LOW_PROTEIN, shrimp, dayOf(), LIN_WAN_MONDAY);

    assertThat(items).isEqualTo(shrimp);
  }

  /** 高 GI 提醒没有可追加的食材，拒绝. */
  @Test
  void fixItems_highGi_throwsNotApplicable() {
    assertThatThrownBy(
            () -> calculator.fixItems(DietAlertCode.HIGH_GI, List.of(), dayOf(), LIN_WAN_MONDAY))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.FIX_NOT_APPLICABLE));
  }

  /**
   * 构造一天：固定的燕麦牛奶、糙米鸡胸西兰花、虾仁菠菜（共 935 kcal），晚餐再加上给定食材.
   *
   * @param extra 晚餐追加的食材.
   * @return 四餐中的前三餐.
   */
  private static List<Meal> dayOf(MealItem... extra) {
    var dinner = new ArrayList<MealItem>(List.of(item("shrimp", 160), item("spinach", 150)));
    dinner.addAll(List.of(extra));
    return List.of(
        new Meal(MealSlot.BREAKFAST, List.of(item("oats", 50), item("skim_milk", 250))),
        new Meal(
            MealSlot.LUNCH,
            List.of(item("brown_rice", 150), item("chicken_breast", 150), item("broccoli", 150))),
        new Meal(MealSlot.DINNER, dinner));
  }

  /**
   * 合计一天的热量.
   *
   * @param meals 各餐.
   * @return 热量，单位 kcal.
   */
  private static int energyOf(List<Meal> meals) {
    return meals.stream().mapToInt(Meal::energyKcal).sum();
  }
}
