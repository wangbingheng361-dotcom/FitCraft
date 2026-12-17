package com.fitcraft.domain.nutrition;

import static com.fitcraft.domain.nutrition.FoodCatalogFixtures.item;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 饮食评分测试：数值与原型 {@code engine.js#evaluateDiet} 对林晚（温和减脂周一）的计算结果逐项核对.
 *
 * @author wbh.
 * @since 2026/12/17 02:44:00.
 */
class DietEvaluatorTest {

  /** 林晚温和减脂周一（训练日）的目标. */
  private static final DietTargets LIN_WAN_MONDAY =
      new DietTargets(1594, 1341, 101, 44, 25, "训练日 · 中高碳供能");

  /** 被测领域服务. */
  private final DietEvaluator evaluator = new DietEvaluator();

  /**
   * 方案推荐的周一餐单营养均衡，满分 S 级并通过把关.
   *
   * <p>原型算得纤维 23.9g、99 分：JS 的 {@code (5.05).toFixed(1)} 受二进制浮点误差影响得 5.0（燕麦 50g），后端按十进制四舍五入得 5.1， 全天
   * 24.0g，纤维分 15.
   */
  @Test
  void evaluate_planDefaultMenu_scoresSAndPasses() {
    DietEvaluation result = evaluator.evaluate(linWanMondayMenu(), LIN_WAN_MONDAY);

    assertThat(result.totals())
        .isEqualTo(
            new NutritionFacts(
                1617,
                new Macronutrients(
                    new BigDecimal("139.6"), new BigDecimal("169.3"), new BigDecimal("43.3")),
                new BigDecimal("24.0"),
                1384));
    assertThat(result.dimensions())
        .extracting(DimensionScore::score)
        .containsExactly(30, 25, 20, 15, 10);
    assertThat(result.score()).isEqualTo(100);
    assertThat(result.grade()).isEqualTo(DietGrade.S);
    assertThat(result.uniqueFoods()).isEqualTo(12);
    assertThat(result.alerts())
        .extracting(DietAlert::code, DietAlert::detail)
        .containsExactly(tuple(DietAlertCode.ALL_GOOD, "符合训练日 · 中高碳供能目标 · 食材 12 种"));
    assertThat(result.status()).isEqualTo(DietAlertLevel.GREEN);
  }

  /** 极端节食低于安全下限：红色拦截并提示蛋白缺口，32 分 D 级. */
  @Test
  void evaluate_starvation_alertsBelowBmrAndLowProtein() {
    List<Meal> meals =
        List.of(
            new Meal(
                MealSlot.BREAKFAST, List.of(item("boiled_egg", 50), item("black_coffee", 350))),
            new Meal(MealSlot.LUNCH, List.of(item("broccoli", 150), item("chicken_breast", 80))),
            new Meal(MealSlot.DINNER, List.of(item("cucumber", 150))));

    DietEvaluation result = evaluator.evaluate(meals, LIN_WAN_MONDAY);

    assertThat(result.dimensions())
        .extracting(DimensionScore::score)
        .containsExactly(4, 6, 7, 5, 10);
    assertThat(result.score()).isEqualTo(32);
    assertThat(result.grade()).isEqualTo(DietGrade.D);
    assertThat(result.alerts())
        .extracting(DietAlert::code, DietAlert::title, DietAlert::detail)
        .containsExactly(
            tuple(DietAlertCode.BELOW_BMR, "低于基础代谢底线 1068 kcal", "最低需 1341 kcal，避免掉肌肉与代谢下降"),
            tuple(DietAlertCode.LOW_PROTEIN, "蛋白缺口 69g", "目标 101g，防肌肉流失"));
    assertThat(result.status()).isEqualTo(DietAlertLevel.RED);
  }

  /** 加餐换成奶茶炸鸡：超预算 919 kcal（可一键对冲）、含放纵食物、钠偏高，53 分 C 级. */
  @Test
  void evaluate_cheatSnack_alertsOverBudgetIndulgenceAndSodium() {
    var meals = new ArrayList<Meal>(linWanMondayMenu().subList(0, 3));
    meals.add(new Meal(MealSlot.SNACK, List.of(item("milk_tea", 500), item("fried_chicken", 180))));

    DietEvaluation result = evaluator.evaluate(meals, LIN_WAN_MONDAY);

    assertThat(result.totals().energyKcal()).isEqualTo(2513);
    assertThat(result.dimensions())
        .extracting(DimensionScore::score)
        .containsExactly(8, 19, 11, 14, 1);
    assertThat(result.score()).isEqualTo(53);
    assertThat(result.grade()).isEqualTo(DietGrade.C);
    assertThat(result.alerts())
        .extracting(DietAlert::code, DietAlert::title, DietAlert::excessKcal)
        .containsExactly(
            tuple(DietAlertCode.OVER_BUDGET, "超出该日预算 919 kcal", 919),
            tuple(DietAlertCode.INDULGE_DETECTED, "含高糖/高油食物", null),
            tuple(DietAlertCode.HIGH_SODIUM, "钠偏高 (2869mg)", null));
  }

  /** 只吃纯蛋白：脂肪、碳水双双过低且没有纤维，红色提醒按原型顺序排列. */
  @Test
  void evaluate_proteinOnly_alertsLowFatLowCarbAndLowFiber() {
    List<Meal> meals =
        List.of(
            new Meal(MealSlot.BREAKFAST, List.of(item("skim_milk", 300))),
            new Meal(MealSlot.LUNCH, List.of(item("chicken_breast", 400))),
            new Meal(MealSlot.DINNER, List.of(item("shrimp", 300))));

    DietEvaluation result = evaluator.evaluate(meals, LIN_WAN_MONDAY);

    assertThat(result.score()).isEqualTo(45);
    assertThat(result.dimensions())
        .extracting(DimensionScore::score)
        .containsExactly(8, 19, 7, 1, 10);
    assertThat(result.alerts())
        .extracting(DietAlert::code, DietAlert::title)
        .containsExactly(
            tuple(DietAlertCode.BELOW_BMR, "低于基础代谢底线 392 kcal"),
            tuple(DietAlertCode.LOW_FAT, "脂肪偏低 (20.8g < 30g)"),
            tuple(DietAlertCode.EXTREME_LOW_CARB, "碳水过低 (21.6g)"),
            tuple(DietAlertCode.LOW_FIBER, "膳食纤维不足 (0g)"));
  }

  /** 白米饭和贝果为主：高 GI 占比偏高扣碳脂分并提醒换成低 GI 主食，77 分 B 级. */
  @Test
  void evaluate_refinedStaples_alertsHighGi() {
    List<Meal> meals =
        List.of(
            new Meal(MealSlot.BREAKFAST, List.of(item("bagel", 120))),
            new Meal(MealSlot.LUNCH, List.of(item("white_rice", 300), item("chicken_breast", 200))),
            new Meal(MealSlot.DINNER, List.of(item("white_rice", 250), item("salmon", 150))));

    DietEvaluation result = evaluator.evaluate(meals, LIN_WAN_MONDAY);

    assertThat(result.dimensions())
        .extracting(DimensionScore::score)
        .containsExactly(30, 25, 8, 4, 10);
    assertThat(result.score()).isEqualTo(77);
    assertThat(result.grade()).isEqualTo(DietGrade.B);
    assertThat(result.uniqueFoods()).isEqualTo(4);
    assertThat(result.alerts())
        .extracting(DietAlert::code)
        .containsExactly(DietAlertCode.LOW_FAT, DietAlertCode.LOW_FIBER, DietAlertCode.HIGH_GI);
  }

  /** 还没有添加食材时不评分，只提示推荐预算. */
  @Test
  void evaluate_emptyDay_isPendingWithBudgetHint() {
    DietEvaluation result = evaluator.evaluate(Meal.emptyDay(), LIN_WAN_MONDAY);

    assertThat(result.score()).isZero();
    assertThat(result.grade()).isEqualTo(DietGrade.PENDING);
    assertThat(result.dimensions()).extracting(DimensionScore::score).containsOnly(0);
    assertThat(result.alerts())
        .extracting(DietAlert::code, DietAlert::detail)
        .containsExactly(tuple(DietAlertCode.EMPTY_DAY, "推荐预算 1594 kcal，蛋白 101g"));
    assertThat(result.status()).isEqualTo(DietAlertLevel.INFO);
  }

  /**
   * 原型为林晚温和减脂周一生成的推荐餐单.
   *
   * @return 四餐.
   */
  private static List<Meal> linWanMondayMenu() {
    return List.of(
        new Meal(
            MealSlot.BREAKFAST,
            List.of(item("oats", 50), item("skim_milk", 290), item("boiled_egg", 120))),
        new Meal(
            MealSlot.LUNCH,
            List.of(
                item("brown_rice", 180),
                item("chicken_breast", 170),
                item("broccoli", 180),
                item("olive_oil", 10))),
        new Meal(
            MealSlot.DINNER,
            List.of(item("purple_potato", 150), item("shrimp", 180), item("spinach", 180))),
        new Meal(MealSlot.SNACK, List.of(item("greek_yogurt", 150), item("blueberry", 80))));
  }
}
