package com.fitcraft.domain.plan;

import static com.fitcraft.domain.plan.MealTemplateKind.BULK_DAY;
import static com.fitcraft.domain.plan.MealTemplateKind.FASTING_DAY;
import static com.fitcraft.domain.plan.MealTemplateKind.REST_A;
import static com.fitcraft.domain.plan.MealTemplateKind.REST_B;
import static com.fitcraft.domain.plan.MealTemplateKind.TRAIN_A;
import static com.fitcraft.domain.plan.MealTemplateKind.TRAIN_B;
import static com.fitcraft.domain.plan.MealTemplateKind.TRAIN_C;
import static com.fitcraft.domain.training.WorkoutType.CARDIO;
import static com.fitcraft.domain.training.WorkoutType.CORE;
import static com.fitcraft.domain.training.WorkoutType.LOWER;
import static com.fitcraft.domain.training.WorkoutType.REST;
import static com.fitcraft.domain.training.WorkoutType.STRETCH;
import static com.fitcraft.domain.training.WorkoutType.UPPER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.nutrition.DietAlertLevel;
import com.fitcraft.domain.nutrition.DietEvaluator;
import com.fitcraft.domain.nutrition.DietTargets;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodCatalogFixtures;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.GlycemicIndex;
import com.fitcraft.domain.nutrition.Macronutrients;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.nutrition.MealItem;
import com.fitcraft.domain.nutrition.MealSlot;
import com.fitcraft.domain.nutrition.NutritionFacts;
import com.fitcraft.domain.nutrition.PortionUnit;
import com.fitcraft.domain.nutrition.SwapGroup;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * {@link WeekMenuPlanner} 的模板选择、克重缩放、加餐补量、安全下限兜底、低钠版切换与备餐汇总测试.
 *
 * <p>模板选择与缩放口径取自原型 engine.js#buildWeekMealsForPlan；缩放上限、加餐补量、安全下限兜底与低钠版切换和原型不同，见被测类注释.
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

  /** 测试食材索引：上面 6 种只关心能量的食材，加上种子数据里的 5 种加餐食材. */
  private static final Map<String, Food> FOODS =
      Stream.concat(
              Stream.of(RICE, CHICKEN, EGG, BROCCOLI, OIL, COFFEE),
              Stream.of("greek_yogurt", "oats", "whey_protein", "blueberry", "mixed_nuts")
                  .map(FoodCatalogFixtures::food))
          .collect(Collectors.toMap(Food::getCode, Function.identity()));

  /** 模板热量约 785 kcal 的搭配：林晚训练日目标 1594，放大到上限 2 倍后 1543 kcal，不低于目标的 95%，不需要加餐. */
  private static final List<MealTemplateItem> CAPPED_DAY =
      List.of(
          new MealTemplateItem(MealSlot.BREAKFAST, "black_coffee", 350),
          new MealTemplateItem(MealSlot.BREAKFAST, "boiled_egg", 120),
          new MealTemplateItem(MealSlot.LUNCH, "brown_rice", 200),
          new MealTemplateItem(MealSlot.LUNCH, "chicken_breast", 200),
          new MealTemplateItem(MealSlot.LUNCH, "olive_oil", 6),
          new MealTemplateItem(MealSlot.DINNER, "broccoli", 150));

  /** 模板热量约 547 kcal 的小份搭配：放大到上限 2 倍后只有 1065 kcal，远低于林晚训练日目标 1594 的 95%（1515 kcal）. */
  private static final List<MealTemplateItem> TINY_DAY =
      List.of(
          new MealTemplateItem(MealSlot.BREAKFAST, "black_coffee", 350),
          new MealTemplateItem(MealSlot.BREAKFAST, "boiled_egg", 50),
          new MealTemplateItem(MealSlot.LUNCH, "brown_rice", 150),
          new MealTemplateItem(MealSlot.LUNCH, "chicken_breast", 140),
          new MealTemplateItem(MealSlot.LUNCH, "olive_oil", 6),
          new MealTemplateItem(MealSlot.DINNER, "broccoli", 150));

  /** 新旧两版内置方案. */
  private static final List<PlanSettings> BUILTIN_PLANS =
      List.of(
          PlanFixtures.gentleCut(),
          PlanFixtures.kneeSafe(),
          PlanFixtures.office30(),
          PlanFixtures.homeTone(),
          PlanFixtures.leanBulk(),
          PlanFixtures.starter(),
          PlanFixtures.shortCut(),
          PlanFixtures.balancedCut(),
          PlanFixtures.homeStrength(),
          PlanFixtures.splitGain());

  /** 原型的 3 个示例人设. */
  private static final List<BodySnapshot> PERSONAS =
      List.of(PlanFixtures.linWan(), PlanFixtures.chenHao(), PlanFixtures.suHe());

  /** 种子数据中的全部食材. */
  private static final Map<String, Food> CATALOG = FoodCatalogFixtures.BY_CODE;

  /** 被测装配器. */
  private final WeekMenuPlanner planner = new WeekMenuPlanner(new DayTargetCalculator());

  /** 温和减脂按星期轮换模板：训练日 A/B/C 轮换，休息日（含拉伸）A/B 轮换. */
  @Test
  void plan_regularFatLoss_rotatesTemplatesByWeekday() {
    WeekMenu menu =
        planner.plan(
            PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(CAPPED_DAY), FOODS);

    assertThat(menu.days())
        .extracting(DayMenu::template)
        .containsExactly(TRAIN_A, TRAIN_B, REST_A, TRAIN_A, TRAIN_B, REST_B, REST_A);
  }

  /** 16+8 轻断食每天都用轻断食模板. */
  @Test
  void plan_fasting_usesFastingTemplateEveryDay() {
    WeekMenu menu =
        planner.plan(PlanFixtures.office30(), PlanFixtures.linWan(), sameForAll(CAPPED_DAY), FOODS);

    assertThat(menu.days()).extracting(DayMenu::template).containsOnly(FASTING_DAY);
  }

  /** 增肌训练日用增肌模板，休息日用训练日 B. */
  @Test
  void plan_muscleGain_usesBulkOnTrainingDays() {
    WeekMenu menu =
        planner.plan(PlanFixtures.leanBulk(), PlanFixtures.suHe(), sameForAll(CAPPED_DAY), FOODS);

    assertThat(menu.days())
        .extracting(DayMenu::template)
        .containsExactly(BULK_DAY, BULK_DAY, TRAIN_B, BULK_DAY, BULK_DAY, TRAIN_B, TRAIN_B);
  }

  /** 放大受 2 倍上限约束（周一 1594 / 785 ≈ 2.03）并按 10g 取整，最少 10g；黑咖啡这类零卡饮品保持原克重. */
  @Test
  void plan_smallTemplate_scalesUpToCapAndRoundsToTenGrams() {
    WeekMenu menu =
        planner.plan(
            PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(CAPPED_DAY), FOODS);

    assertThat(menu.days().getFirst().meals())
        .flatExtracting(Meal::items)
        .extracting(item -> item.food().getCode(), MealItem::grams)
        .containsExactly(
            tuple("black_coffee", 350),
            tuple("boiled_egg", 240),
            tuple("brown_rice", 400),
            tuple("chicken_breast", 400),
            tuple("olive_oil", 10),
            tuple("broccoli", 300));
    assertThat(menu.days().getFirst().energyKcal()).isEqualTo(1543);
  }

  /**
   * 放大到上限后仍低于目标的 95%（1065 &lt; 1515）：不再放大克重，按希腊酸奶、燕麦、乳清蛋白、蓝莓、坚果的顺序往加餐里各加一份，加到坚果时为 1615 kcal， 不低于
   * 1515 后停止.
   */
  @Test
  void plan_targetBeyondScaleCap_addsSnackServingsInOrder() {
    DayMenu monday =
        planner
            .plan(PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(TINY_DAY), FOODS)
            .day(DayOfWeek.MONDAY);

    assertThat(monday.meals().getFirst().items())
        .extracting(item -> item.food().getCode(), MealItem::grams)
        .containsExactly(tuple("black_coffee", 350), tuple("boiled_egg", 100));
    assertThat(monday.meals().get(3).items())
        .extracting(item -> item.food().getCode(), MealItem::grams)
        .containsExactly(
            tuple("greek_yogurt", 150),
            tuple("oats", 45),
            tuple("whey_protein", 30),
            tuple("blueberry", 80),
            tuple("mixed_nuts", 20));
    assertThat(monday.energyKcal()).isEqualTo(1615);
  }

  /** 加餐里已有的食材增加份数而不是重复列出：模板加餐有希腊酸奶 100g（放大后 200g），加一份后为 350g，再加燕麦、乳清蛋白到 1577 kcal. */
  @Test
  void plan_snackAlreadyHasServingFood_addsToSameItem() {
    var day = new ArrayList<MealTemplateItem>(TINY_DAY);
    day.add(new MealTemplateItem(MealSlot.SNACK, "greek_yogurt", 100));

    DayMenu monday =
        planner
            .plan(PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(day), FOODS)
            .day(DayOfWeek.MONDAY);

    assertThat(monday.meals().get(3).items())
        .extracting(item -> item.food().getCode(), MealItem::grams)
        .containsExactly(tuple("greek_yogurt", 350), tuple("oats", 45), tuple("whey_protein", 30));
    assertThat(monday.energyKcal()).isEqualTo(1577);
  }

  /**
   * 目标被安全下限托底的日子，取整丢掉的热量会补回来：林晚执行缺口 600 的均衡控卡，每天目标都是安全下限 1341； 周二训练日 B 按 10g 取整后只有 1314 kcal，全麦吐司
   * 70→80g、鸡蛋 90→100g 后为 1353 kcal.
   */
  @Test
  void plan_targetHeldAtSafeMin_topsUpRoundingLoss() {
    PlanSettings deepCut =
        PlanFixtures.fatLoss(
            DietStrategy.BALANCED,
            600,
            "0.6",
            WeeklySchedule.of(UPPER, CARDIO, REST, LOWER, CORE, REST, STRETCH));

    DayMenu tuesday =
        planner
            .plan(deepCut, PlanFixtures.linWan(), MealTemplateFixtures.TEMPLATES, CATALOG)
            .day(DayOfWeek.TUESDAY);

    assertThat(tuesday.targets().targetKcal()).isEqualTo(1341);
    assertThat(tuesday.template()).isEqualTo(TRAIN_B);
    assertThat(tuesday.energyKcal()).isEqualTo(1353);
    assertThat(tuesday.meals().getFirst().items())
        .extracting(item -> item.food().getCode(), MealItem::grams)
        .containsExactly(
            tuple("whole_wheat_bread", 80), tuple("boiled_egg", 100), tuple("skim_milk", 240));
  }

  /** 大基数人设放大超过原型的 1.45 倍：陈浩温和减脂周三目标 2078 kcal，按 1.45 倍封顶只有 1770，现在约 1.70 倍为 2085. */
  @Test
  void plan_largeBodyRestDay_scalesBeyondPrototypeCap() {
    DayMenu wednesday =
        planner
            .plan(
                PlanFixtures.gentleCut(),
                PlanFixtures.chenHao(),
                MealTemplateFixtures.TEMPLATES,
                CATALOG)
            .day(DayOfWeek.WEDNESDAY);

    assertThat(wednesday.targets().targetKcal()).isEqualTo(2078);
    assertThat(wednesday.template()).isEqualTo(REST_A);
    assertThat(wednesday.energyKcal()).isEqualTo(2085);
  }

  /** 维持目标练休同一能量基线，整周轮换常规餐单，休息日不切到低能量模板. */
  @Test
  void plan_maintenance_rotatesFullMenusOnRestDays() {
    WeekMenu menu =
        planner.plan(
            PlanFixtures.starter(), PlanFixtures.linWan(), MealTemplateFixtures.TEMPLATES, CATALOG);

    assertThat(menu.days())
        .extracting(DayMenu::template)
        .containsExactly(TRAIN_A, TRAIN_B, TRAIN_C, TRAIN_A, TRAIN_B, TRAIN_C, TRAIN_A);
    assertThat(menu.day(DayOfWeek.SUNDAY).targets().trainingDay()).isFalse();
  }

  /** 新旧两版内置方案、3 个示例人设的每一天，推荐餐单都不低于安全热量下限，不会被饮食评分判为“低于基础代谢底线”. */
  @Test
  void plan_builtinPlansForAllPersonas_neverBelowSafeMin() {
    for (BodySnapshot body : PERSONAS) {
      for (PlanSettings settings : BUILTIN_PLANS) {
        WeekMenu menu = planner.plan(settings, body, MealTemplateFixtures.TEMPLATES, CATALOG);

        assertThat(menu.days())
            .allSatisfy(day ->
                assertThat(day.energyKcal()).isGreaterThanOrEqualTo(body.metrics().safeMinKcal()));
      }
    }
  }

  /**
   * 标准版缩放后钠超标时换同种类的低钠版：陈浩温和减脂周二用训练日 B，标准版放大到 2266 kcal 时钠 2777mg，低钠版（卤牛腱换鸡胸、全麦吐司换燕麦、
   * 杂菌换西兰花、巴沙鱼换三文鱼）为 2296 kcal、钠 1418mg.
   */
  @Test
  void plan_standardMenuTooSalty_switchesToLowSodium() {
    DayMenu tuesday =
        planner
            .plan(
                PlanFixtures.gentleCut(),
                PlanFixtures.chenHao(),
                MealTemplateFixtures.TEMPLATES,
                CATALOG)
            .day(DayOfWeek.TUESDAY);

    assertThat(tuesday.template()).isEqualTo(TRAIN_B);
    assertThat(tuesday.variant()).isEqualTo(MealTemplateVariant.LOW_SODIUM);
    assertThat(tuesday.energyKcal()).isEqualTo(2296);
    assertThat(sodiumOf(tuesday)).isEqualTo(1418);
    assertThat(tuesday.meals().get(1).items())
        .extracting(item -> item.food().getCode(), MealItem::grams)
        .containsExactly(
            tuple("quinoa_rice", 240),
            tuple("chicken_breast", 240),
            tuple("broccoli", 250),
            tuple("cherry_tomato", 160));
  }

  /** 标准版不超标时保留原型搭配：林晚温和减脂周二同样用训练日 B，放大到 1634 kcal 时钠 1968mg，仍用标准版. */
  @Test
  void plan_standardMenuWithinSodium_keepsStandard() {
    DayMenu tuesday =
        planner
            .plan(
                PlanFixtures.gentleCut(),
                PlanFixtures.linWan(),
                MealTemplateFixtures.TEMPLATES,
                CATALOG)
            .day(DayOfWeek.TUESDAY);

    assertThat(tuesday.template()).isEqualTo(TRAIN_B);
    assertThat(tuesday.variant()).isEqualTo(MealTemplateVariant.STANDARD);
    assertThat(tuesday.energyKcal()).isEqualTo(1634);
    assertThat(sodiumOf(tuesday)).isEqualTo(1968);
  }

  /** 新旧两版内置方案、3 个示例人设的每一天，推荐餐单的钠都不超过“钠偏高”提醒线 2200mg. */
  @Test
  void plan_builtinPlansForAllPersonas_neverHighSodium() {
    for (BodySnapshot body : PERSONAS) {
      for (PlanSettings settings : BUILTIN_PLANS) {
        WeekMenu menu = planner.plan(settings, body, MealTemplateFixtures.TEMPLATES, CATALOG);

        assertThat(menu.days())
            .allSatisfy(day ->
                assertThat(sodiumOf(day)).isLessThanOrEqualTo(DietEvaluator.SODIUM_ALERT_MG));
      }
    }
  }

  /** 体重达到建档上限 250kg 时，各方案每天的推荐餐单（放大到上限并加餐后，按需换低钠版）钠都不超过 2200mg. */
  @Test
  void plan_heaviestBody_neverHighSodium() {
    assertThat(heaviestWeek(MealTemplateFixtures.TEMPLATES))
        .allSatisfy(
            day -> assertThat(sodiumOf(day)).isLessThanOrEqualTo(DietEvaluator.SODIUM_ALERT_MG));
  }

  /** 7 份低钠版本身的余量：体重 250kg、只用低钠版时，各方案每天（覆盖全部 7 种模板）钠也不超过 2200mg. */
  @Test
  void plan_heaviestBodyWithLowSodiumOnly_neverHighSodium() {
    List<MealTemplate> lowSodiumOnly =
        MealTemplateFixtures.TEMPLATES.stream()
            .filter(template -> template.variant() == MealTemplateVariant.LOW_SODIUM)
            .map(template ->
                new MealTemplate(template.kind(), MealTemplateVariant.STANDARD, template.items()))
            .toList();

    List<DayMenu> days = heaviestWeek(lowSodiumOnly);

    assertThat(days).extracting(DayMenu::template).containsOnly(MealTemplateKind.values());
    assertThat(days)
        .allSatisfy(
            day -> assertThat(sodiumOf(day)).isLessThanOrEqualTo(DietEvaluator.SODIUM_ALERT_MG));
  }

  /**
   * 体重达到建档上限 250kg 时，2 倍缩放上限远远不够（休息日目标约 4250 kcal），靠加餐补到目标的 95% 以上，各方案每天的饮食评分都没有提醒（不低于下限、
   * 蛋白不缺、钠不超标）.
   */
  @Test
  void plan_heaviestBody_reachesTargetWithoutAlerts() {
    BodySnapshot body = PlanFixtures.heaviest();
    DietEvaluator evaluator = new DietEvaluator();
    for (PlanSettings settings : BUILTIN_PLANS) {
      WeekMenu menu = planner.plan(settings, body, MealTemplateFixtures.TEMPLATES, CATALOG);

      assertThat(menu.days())
          .allSatisfy(day -> {
            assertThat(day.energyKcal() * 100)
                .isGreaterThanOrEqualTo(day.targets().targetKcal() * 95);
            assertThat(evaluator.evaluate(day.meals(), dietTargetsOf(day, body)).status())
                .isEqualTo(DietAlertLevel.GREEN);
          });
    }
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
        .flatExtracting(Meal::items)
        .extracting(MealItem::grams)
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
        .flatExtracting(Meal::items)
        .extracting(MealItem::grams)
        .containsExactly(450, 150);
  }

  /** 备餐清单按蛋白质、主食、蔬果、油脂分组，组内按一周克重从多到少，外食饮品不列入. */
  @Test
  void prepList_groupsByCategoryAndSortsByTotalGrams() {
    WeekMenu menu =
        planner.plan(
            PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(CAPPED_DAY), FOODS);

    List<PrepGroup> groups = menu.prepList();

    assertThat(groups)
        .extracting(PrepGroup::category)
        .containsExactly(
            FoodCategory.PROTEIN, FoodCategory.CARB, FoodCategory.VEGGIE, FoodCategory.FAT);
    assertThat(groups.getFirst().items())
        .extracting(item -> item.food().getCode(), PrepItem::totalGrams, PrepItem::times)
        .containsExactly(tuple("chicken_breast", 2650, 7), tuple("boiled_egg", 1590, 7));
    assertThat(groups.get(3).items()).extracting(PrepItem::totalGrams).containsExactly(70);
  }

  /** 用户调整过的日子换入周餐单，备餐清单按调整后的餐单汇总. */
  @Test
  void prepList_adjustedDay_aggregatesAdjustedMeals() {
    WeekMenu planned =
        planner.plan(
            PlanFixtures.gentleCut(), PlanFixtures.linWan(), sameForAll(CAPPED_DAY), FOODS);
    List<Meal> wednesday = List.of(new Meal(MealSlot.LUNCH, List.of(MealItem.of(CHICKEN, 500))));

    WeekMenu adjusted = planned.withAdjustedDays(Map.of(DayOfWeek.WEDNESDAY, wednesday));

    assertThat(adjusted.day(DayOfWeek.WEDNESDAY).meals()).isEqualTo(wednesday);
    assertThat(adjusted.day(DayOfWeek.THURSDAY)).isEqualTo(planned.day(DayOfWeek.THURSDAY));
    assertThat(adjusted.prepList().getFirst().items())
        .extracting(item -> item.food().getCode(), PrepItem::totalGrams, PrepItem::times)
        .containsExactly(tuple("chicken_breast", 2800, 7), tuple("boiled_egg", 1380, 6));
  }

  /**
   * 体重 250kg 的用户依次执行新旧两版内置方案，汇总每一天的推荐餐单.
   *
   * @param templates 餐单模板.
   * @return 10 周共 70 天的餐单.
   */
  private List<DayMenu> heaviestWeek(List<MealTemplate> templates) {
    return BUILTIN_PLANS.stream()
        .flatMap(settings ->
            planner.plan(settings, PlanFixtures.heaviest(), templates, CATALOG).days().stream())
        .toList();
  }

  /**
   * 取饮食评分所需的目标.
   *
   * @param day 当天餐单.
   * @param body 身体状况.
   * @return 饮食评分目标.
   */
  private static DietTargets dietTargetsOf(DayMenu day, BodySnapshot body) {
    DayTargets targets = day.targets();
    return new DietTargets(
        targets.targetKcal(),
        body.metrics().safeMinKcal(),
        targets.proteinG(),
        targets.fatG(),
        targets.fiberG(),
        targets.dietTag());
  }

  /**
   * 合计当天推荐餐单的钠.
   *
   * @param day 当天餐单.
   * @return 钠，单位 mg.
   */
  private static int sodiumOf(DayMenu day) {
    return day.meals().stream().mapToInt(meal -> meal.nutrition().sodiumMg()).sum();
  }

  /**
   * 每种模板都使用同一份标准版搭配，便于单独验证选择或缩放规则.
   *
   * @param items 模板食材.
   * @return 全部种类的模板.
   */
  private static List<MealTemplate> sameForAll(List<MealTemplateItem> items) {
    return Arrays.stream(MealTemplateKind.values())
        .map(kind -> new MealTemplate(kind, MealTemplateVariant.STANDARD, items))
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
        .portionUnit(new PortionUnit("份", BigDecimal.valueOf(100)))
        .tags(List.of())
        .build();
  }
}
