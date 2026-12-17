package com.fitcraft.domain.plan;

import static com.fitcraft.domain.plan.MealTemplateKind.BULK_DAY;
import static com.fitcraft.domain.plan.MealTemplateKind.FASTING_DAY;
import static com.fitcraft.domain.plan.MealTemplateKind.REST_A;
import static com.fitcraft.domain.plan.MealTemplateKind.REST_B;
import static com.fitcraft.domain.plan.MealTemplateKind.TRAIN_A;
import static com.fitcraft.domain.plan.MealTemplateKind.TRAIN_B;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.GlycemicIndex;
import com.fitcraft.domain.nutrition.Macronutrients;
import com.fitcraft.domain.nutrition.MealSlot;
import com.fitcraft.domain.nutrition.NutritionFacts;
import com.fitcraft.domain.nutrition.SwapGroup;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * {@link WeekMenuPlanner} 的模板选择、克重缩放与备餐汇总测试，缩放口径与原型 engine.js#buildWeekMealsForPlan 一致.
 *
 * @author wbh.
 * @since 2026/12/16 22:44:30.
 */
class WeekMenuPlannerTest {

  /** 糙米饭：116 kcal/100g. */
  private static final Food RICE = food("brown_rice", FoodCategory.CARB, 116);

  /** 鸡胸肉：133 kcal/100g. */
  private static final Food CHICKEN = food("chicken_breast", FoodCategory.PROTEIN, 133);

  /** 水煮蛋：144 kcal/100g. */
  private static final Food EGG = food("boiled_egg", FoodCategory.PROTEIN, 144);

  /** 西兰花：34 kcal/100g. */
  private static final Food BROCCOLI = food("broccoli", FoodCategory.VEGGIE, 34);

  /** 橄榄油：884 kcal/100g. */
  private static final Food OIL = food("olive_oil", FoodCategory.FAT, 884);

  /** 黑咖啡：3 kcal/100g，属于外食饮品，不缩放也不进备餐清单. */
  private static final Food COFFEE = food("black_coffee", FoodCategory.DINING, 3);

  /** 测试食材索引. */
  private static final Map<String, Food> FOODS =
      Stream.of(RICE, CHICKEN, EGG, BROCCOLI, OIL, COFFEE)
          .collect(Collectors.toMap(Food::getCode, Function.identity()));

  /** 模板热量约 547 kcal 的小份搭配，任何人设的目标热量都会把它放大到上限 1.45 倍. */
  private static final List<MealTemplateItem> SMALL_DAY =
      List.of(
          new MealTemplateItem(MealSlot.BREAKFAST, "black_coffee", 350),
          new MealTemplateItem(MealSlot.BREAKFAST, "boiled_egg", 50),
          new MealTemplateItem(MealSlot.LUNCH, "brown_rice", 150),
          new MealTemplateItem(MealSlot.LUNCH, "chicken_breast", 140),
          new MealTemplateItem(MealSlot.LUNCH, "olive_oil", 6),
          new MealTemplateItem(MealSlot.DINNER, "broccoli", 150));

  /** 被测装配器. */
  private final WeekMenuPlanner planner = new WeekMenuPlanner(new DayTargetCalculator());

  /** 温和减脂按星期轮换模板：训练日 A/B/C 轮换，休息日（含拉伸）A/B 轮换. */
  @Test
  void plan_regularFatLoss_rotatesTemplatesByWeekday() {
    WeekMenu menu =
        planner.plan(PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(SMALL_DAY), FOODS);

    assertThat(menu.days())
        .extracting(DayMenu::template)
        .containsExactly(TRAIN_A, TRAIN_B, REST_A, TRAIN_A, TRAIN_B, REST_B, REST_A);
  }

  /** 16+8 轻断食每天都用轻断食模板. */
  @Test
  void plan_fasting_usesFastingTemplateEveryDay() {
    WeekMenu menu =
        planner.plan(PlanFixtures.office30(), PlanFixtures.linWan(), sameForAll(SMALL_DAY), FOODS);

    assertThat(menu.days()).extracting(DayMenu::template).containsOnly(FASTING_DAY);
  }

  /** 增肌训练日用增肌模板，休息日用训练日 B. */
  @Test
  void plan_muscleGain_usesBulkOnTrainingDays() {
    WeekMenu menu =
        planner.plan(PlanFixtures.leanBulk(), PlanFixtures.suHe(), sameForAll(SMALL_DAY), FOODS);

    assertThat(menu.days())
        .extracting(DayMenu::template)
        .containsExactly(BULK_DAY, BULK_DAY, TRAIN_B, BULK_DAY, BULK_DAY, TRAIN_B, TRAIN_B);
  }

  /** 放大受 1.45 倍上限约束并按 10g 取整，最少 10g；黑咖啡这类零卡饮品保持原克重. */
  @Test
  void plan_smallTemplate_scalesUpToCapAndRoundsToTenGrams() {
    WeekMenu menu =
        planner.plan(PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(SMALL_DAY), FOODS);

    assertThat(menu.days().getFirst().meals())
        .flatExtracting(PlannedMeal::items)
        .extracting(item -> item.food().getCode(), PlannedItem::grams)
        .containsExactly(
            tuple("black_coffee", 350),
            tuple("boiled_egg", 70),
            tuple("brown_rice", 220),
            tuple("chicken_breast", 200),
            tuple("olive_oil", 10),
            tuple("broccoli", 220));
  }

  /** 目标热量在 0.75~1.45 倍之间时按实际比例缩放：周一 1594 / 1291 ≈ 1.2347. */
  @Test
  void plan_mediumTemplate_scalesByTargetRatio() {
    List<MealTemplateItem> day =
        List.of(
            new MealTemplateItem(MealSlot.LUNCH, "brown_rice", 300),
            new MealTemplateItem(MealSlot.LUNCH, "chicken_breast", 300),
            new MealTemplateItem(MealSlot.DINNER, "olive_oil", 50),
            new MealTemplateItem(MealSlot.DINNER, "broccoli", 300));

    WeekMenu menu =
        planner.plan(PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(day), FOODS);

    assertThat(menu.days().getFirst().meals())
        .flatExtracting(PlannedMeal::items)
        .extracting(PlannedItem::grams)
        .containsExactly(370, 370, 60, 370);
  }

  /** 缩小受 0.75 倍下限约束（周一 1594 / 2522 ≈ 0.63），单份不超过 450g. */
  @Test
  void plan_largeTemplate_shrinksToFloorAndCapsGrams() {
    List<MealTemplateItem> day =
        List.of(
            new MealTemplateItem(MealSlot.LUNCH, "brown_rice", 650),
            new MealTemplateItem(MealSlot.DINNER, "olive_oil", 200));

    WeekMenu menu =
        planner.plan(PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(day), FOODS);

    assertThat(menu.days().getFirst().meals())
        .flatExtracting(PlannedMeal::items)
        .extracting(PlannedItem::grams)
        .containsExactly(450, 150);
  }

  /** 备餐清单按蛋白质、主食、蔬果、油脂分组，组内按一周克重从多到少，外食饮品不列入. */
  @Test
  void prepList_groupsByCategoryAndSortsByTotalGrams() {
    WeekMenu menu =
        planner.plan(PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(SMALL_DAY), FOODS);

    List<PrepGroup> groups = menu.prepList();

    assertThat(groups)
        .extracting(PrepGroup::category)
        .containsExactly(
            FoodCategory.PROTEIN, FoodCategory.CARB, FoodCategory.VEGGIE, FoodCategory.FAT);
    assertThat(groups.getFirst().items())
        .extracting(item -> item.food().getCode(), PrepItem::totalGrams, PrepItem::times)
        .containsExactly(tuple("chicken_breast", 1400, 7), tuple("boiled_egg", 490, 7));
    assertThat(groups.get(3).items()).extracting(PrepItem::totalGrams).containsExactly(70);
  }

  /**
   * 每种模板都使用同一份搭配，便于单独验证选择或缩放规则.
   *
   * @param items 模板食材.
   * @return 全部种类的模板.
   */
  private static List<MealTemplate> sameForAll(List<MealTemplateItem> items) {
    return Arrays.stream(MealTemplateKind.values())
        .map(kind -> new MealTemplate(kind, items))
        .toList();
  }

  /**
   * 构造只关心能量的测试食材.
   *
   * @param code 食材编码.
   * @param category 食材大类.
   * @param kcalPer100g 每 100g 能量，单位 kcal.
   * @return 食材.
   */
  private static Food food(String code, FoodCategory category, int kcalPer100g) {
    Macronutrients none = new Macronutrients(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    return Food.builder()
        .code(code)
        .name(code)
        .category(category)
        .swapGroup(SwapGroup.STAPLE)
        .nutritionPer100g(new NutritionFacts(kcalPer100g, none, BigDecimal.ZERO, 0))
        .glycemicIndex(GlycemicIndex.LOW)
        .defaultGrams(100)
        .handPortion("1份")
        .tags(List.of())
        .build();
  }
}
