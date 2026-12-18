package com.fitcraft.application.nutrition;

import com.fitcraft.application.plan.PlanTestFixtures;
import com.fitcraft.application.plan.PlannedWeek;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.nutrition.CustomFoodSpec;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodWarning;
import com.fitcraft.domain.nutrition.GlycemicIndex;
import com.fitcraft.domain.nutrition.Macronutrients;
import com.fitcraft.domain.nutrition.MealSlot;
import com.fitcraft.domain.nutrition.NutritionFacts;
import com.fitcraft.domain.nutrition.PortionUnit;
import com.fitcraft.domain.nutrition.SwapGroup;
import com.fitcraft.domain.plan.DayTargetCalculator;
import com.fitcraft.domain.plan.MealTemplate;
import com.fitcraft.domain.plan.MealTemplateItem;
import com.fitcraft.domain.plan.MealTemplateKind;
import com.fitcraft.domain.plan.MealTemplateVariant;
import com.fitcraft.domain.plan.PlanSelection;
import com.fitcraft.domain.plan.PlanSettings;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.WeekMenu;
import com.fitcraft.domain.plan.WeekMenuPlanner;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 饮食应用层测试数据：食材营养取自种子迁移 {@code V2__seed_food_catalog.sql}，档案与方案复用林晚的温和减脂.
 *
 * @author wbh.
 * @since 2026/12/17 04:05:00.
 */
public final class DietTestFixtures {

  /** 另一位用户，用于验证自定义食材只有本人可见. */
  static final Long OTHER_USER_ID = 8L;

  /** 测试用到的食材. */
  static final List<Food> FOODS =
      List.of(
          food(1, "brown_rice|糙米饭|CARB|STAPLE|116,2.6,24.5,0.9,1.8,4|LOW|150||拳:150"),
          food(2, "oats|纯燕麦片|CARB|STAPLE_DRY|377,13.5,67.0,6.7,10.1,6|LOW|45||平勺:11.25"),
          food(3, "whole_wheat_bread|全麦吐司|CARB|STAPLE_DRY|246,9.2,43.0,3.5,6.0,380|LOW|70||片:35"),
          food(4, "white_rice|白米饭|CARB|STAPLE|116,2.6,25.9,0.3,0.3,2|HIGH|150||拳:150"),
          food(
              5,
              "chicken_breast|香煎鸡胸肉|PROTEIN|LEAN_PROTEIN|133,24.6,1.2,3.1,0.0,180|LOW|150||掌心:150"),
          food(6, "shrimp|白灼基围虾仁|PROTEIN|LEAN_PROTEIN|93,18.6,0.8,1.4,0.0,210|LOW|160||只:13.33"),
          food(7, "boiled_egg|水煮鸡蛋|PROTEIN|EGG_DAIRY|144,12.6,1.1,9.6,0.0,131|LOW|100||个:50"),
          food(8, "greek_yogurt|无糖希腊酸奶|PROTEIN|EGG_DAIRY|65,9.5,4.0,1.0,0.0,42|LOW|150||小杯:150"),
          food(9, "skim_milk|低脂纯牛奶|PROTEIN|EGG_DAIRY|46,3.4,4.8,1.4,0.0,45|LOW|250||盒:250"),
          food(10, "broccoli|白灼西兰花|VEGGIE|GREEN_VEG|34,2.8,6.6,0.4,2.6,33|LOW|150||捧:75"),
          food(11, "mixed_nuts|原味坚果|FAT|HEALTHY_FAT|610,17.0,18.0,52.0,8.0,12|LOW|20||小把:20"),
          food(
              12,
              "milk_tea|全糖珍珠奶茶|DINING|INDULGE|108,1.5,19.5,2.8,0.0,65|HIGH|500|"
                  + "ADDED_SUGAR|大杯:500"));

  /** 测试用到的食材，按编码索引. */
  static final Map<String, Food> FOODS_BY_CODE =
      FOODS.stream().collect(Collectors.toMap(Food::getCode, Function.identity()));

  /** 每种餐单模板都使用的搭配：燕麦牛奶、糙米鸡胸西兰花、虾仁西兰花、希腊酸奶. */
  private static final List<MealTemplateItem> TEMPLATE_ITEMS =
      List.of(
          new MealTemplateItem(MealSlot.BREAKFAST, "oats", 50),
          new MealTemplateItem(MealSlot.BREAKFAST, "skim_milk", 250),
          new MealTemplateItem(MealSlot.LUNCH, "brown_rice", 150),
          new MealTemplateItem(MealSlot.LUNCH, "chicken_breast", 150),
          new MealTemplateItem(MealSlot.LUNCH, "broccoli", 150),
          new MealTemplateItem(MealSlot.DINNER, "shrimp", 160),
          new MealTemplateItem(MealSlot.DINNER, "broccoli", 150),
          new MealTemplateItem(MealSlot.SNACK, "greek_yogurt", 150));

  /** 工具类不实例化. */
  private DietTestFixtures() {}

  /**
   * 林晚执行温和减脂方案时的一周推荐餐单.
   *
   * @return 推荐餐单及其依据.
   */
  public static PlannedWeek linWanPlannedWeek() {
    PlanSettings settings =
        UserPlan.start(
                PlanTestFixtures.USER_ID,
                PlanSelection.of(PlanTestFixtures.gentleCut()),
                PlanTestFixtures.TODAY)
            .getSettings();
    List<MealTemplate> templates =
        Arrays.stream(MealTemplateKind.values())
            .map(kind -> new MealTemplate(kind, MealTemplateVariant.STANDARD, TEMPLATE_ITEMS))
            .toList();
    BodySnapshot body = PlanTestFixtures.linWan();
    WeekMenu menu =
        new WeekMenuPlanner(new DayTargetCalculator())
            .plan(settings, body, templates, FOODS_BY_CODE);
    return new PlannedWeek(body, settings, menu);
  }

  /**
   * 某位用户的自定义食材“自制鸡肉丸”：低脂蛋白，每 100g 150 kcal、蛋白 20.3g，推荐单份 120g.
   *
   * @param ownerUserId 所属用户 id.
   * @return 未持久化的自定义食材.
   */
  static Food customMeatballs(Long ownerUserId) {
    Macronutrients macros =
        new Macronutrients(new BigDecimal("20.3"), new BigDecimal("5.0"), new BigDecimal("5.5"));
    CustomFoodSpec spec =
        new CustomFoodSpec(
            "自制鸡肉丸",
            SwapGroup.LEAN_PROTEIN,
            new NutritionFacts(150, macros, new BigDecimal("0.8"), 300),
            GlycemicIndex.LOW,
            120,
            null,
            null);
    return Food.createCustom("c_meatballs", ownerUserId, spec);
  }

  /**
   * 按编码取出测试食材.
   *
   * @param codes 食材编码.
   * @return 食材.
   */
  static List<Food> foods(String... codes) {
    return Arrays.stream(codes).map(FOODS_BY_CODE::get).toList();
  }

  /**
   * 按种子数据的一行创建食材.
   *
   * @param id 主键.
   * @param spec 编码|名称|大类|换菜分组|每 100g 热量,蛋白,碳水,脂肪,纤维,钠|升糖指数|推荐克重|放纵预警（可空）|份量单位:每单位克重，取值与 V17 迁移一致.
   * @return 食材.
   */
  private static Food food(long id, String spec) {
    String[] fields = spec.split("\\|", -1);
    String[] values = fields[4].split(",");
    String[] unit = fields[8].split(":");
    NutritionFacts nutrition =
        new NutritionFacts(
            Integer.parseInt(values[0]),
            new Macronutrients(
                new BigDecimal(values[1]), new BigDecimal(values[2]), new BigDecimal(values[3])),
            new BigDecimal(values[4]),
            Integer.parseInt(values[5]));
    return Food.builder()
        .id(id)
        .code(fields[0])
        .name(fields[1])
        .category(FoodCategory.valueOf(fields[2]))
        .swapGroup(SwapGroup.valueOf(fields[3]))
        .nutritionPer100g(nutrition)
        .glycemicIndex(GlycemicIndex.valueOf(fields[5]))
        .defaultGrams(Integer.parseInt(fields[6]))
        .portionUnit(new PortionUnit(unit[0], new BigDecimal(unit[1])))
        .tags(List.of())
        .warning(fields[7].isEmpty() ? null : FoodWarning.valueOf(fields[7]))
        .build();
  }
}
