package com.fitcraft.domain.plan;

import com.fitcraft.domain.nutrition.MealSlot;
import java.util.Arrays;
import java.util.List;

/**
 * 一日餐单模板测试夹具：与种子迁移一致，标准版 7 份来自 {@code V4__seed_plan_reference_data.sql}（原型 {@code
 * data.js#DAILY_MEAL_TEMPLATES}），低钠版 7 份来自 {@code V12__seed_low_sodium_meal_templates.sql}，食材与顺序相同.
 *
 * @author wbh.
 * @since 2026/12/17 16:11:19.
 */
final class MealTemplateFixtures {

  /** 全部模板. */
  static final List<MealTemplate> TEMPLATES =
      List.of(
          template(
              MealTemplateKind.TRAIN_A,
              MealTemplateVariant.STANDARD,
              "BREAKFAST|oats|45",
              "BREAKFAST|skim_milk|250",
              "BREAKFAST|boiled_egg|100",
              "LUNCH|brown_rice|150",
              "LUNCH|chicken_breast|140",
              "LUNCH|broccoli|150",
              "LUNCH|olive_oil|6",
              "DINNER|purple_potato|130",
              "DINNER|shrimp|150",
              "DINNER|spinach|150",
              "SNACK|greek_yogurt|130",
              "SNACK|blueberry|70"),
          template(
              MealTemplateKind.TRAIN_B,
              MealTemplateVariant.STANDARD,
              "BREAKFAST|whole_wheat_bread|70",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|skim_milk|250",
              "LUNCH|quinoa_rice|150",
              "LUNCH|lean_beef|130",
              "LUNCH|mushrooms|160",
              "LUNCH|cherry_tomato|100",
              "DINNER|soba|140",
              "DINNER|basa_fish|150",
              "DINNER|asparagus|150",
              "SNACK|apple|160",
              "SNACK|mixed_nuts|15"),
          template(
              MealTemplateKind.TRAIN_C,
              MealTemplateVariant.STANDARD,
              "BREAKFAST|bagel|85",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|black_coffee|350",
              "LUNCH|brown_rice|140",
              "LUNCH|salmon|130",
              "LUNCH|broccoli|150",
              "LUNCH|cucumber|120",
              "DINNER|corn|140",
              "DINNER|chicken_breast|140",
              "DINNER|spinach|160",
              "SNACK|greek_yogurt|140",
              "SNACK|mixed_nuts|15"),
          template(
              MealTemplateKind.REST_A,
              MealTemplateVariant.STANDARD,
              "BREAKFAST|oats|35",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|cherry_tomato|120",
              "LUNCH|purple_potato|110",
              "LUNCH|shrimp|160",
              "LUNCH|mushrooms|160",
              "LUNCH|avocado|50",
              "DINNER|tofu|160",
              "DINNER|basa_fish|150",
              "DINNER|broccoli|170",
              "SNACK|greek_yogurt|120",
              "SNACK|blueberry|60"),
          template(
              MealTemplateKind.REST_B,
              MealTemplateVariant.STANDARD,
              "BREAKFAST|whole_wheat_bread|50",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|skim_milk|250",
              "LUNCH|poke_bowl|380",
              "DINNER|corn|100",
              "DINNER|lean_beef|120",
              "DINNER|asparagus|160",
              "DINNER|olive_oil|6",
              "SNACK|apple|150",
              "SNACK|mixed_nuts|15"),
          template(
              MealTemplateKind.FASTING_DAY,
              MealTemplateVariant.STANDARD,
              "BREAKFAST|black_coffee|350",
              "LUNCH|brown_rice|160",
              "LUNCH|salmon|140",
              "LUNCH|broccoli|160",
              "LUNCH|boiled_egg|100",
              "DINNER|purple_potato|130",
              "DINNER|chicken_breast|150",
              "DINNER|mushrooms|160",
              "DINNER|avocado|50",
              "SNACK|greek_yogurt|150",
              "SNACK|blueberry|70"),
          template(
              MealTemplateKind.BULK_DAY,
              MealTemplateVariant.STANDARD,
              "BREAKFAST|bagel|85",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|skim_milk|250",
              "BREAKFAST|avocado|50",
              "LUNCH|brown_rice|190",
              "LUNCH|salmon|140",
              "LUNCH|broccoli|150",
              "LUNCH|cherry_tomato|120",
              "DINNER|purple_potato|160",
              "DINNER|lean_beef|140",
              "DINNER|mushrooms|150",
              "DINNER|olive_oil|8",
              "SNACK|whey_protein|30",
              "SNACK|mixed_nuts|20",
              "SNACK|blueberry|80"),
          template(
              MealTemplateKind.TRAIN_A,
              MealTemplateVariant.LOW_SODIUM,
              "BREAKFAST|oats|45",
              "BREAKFAST|skim_milk|250",
              "BREAKFAST|boiled_egg|100",
              "LUNCH|brown_rice|150",
              "LUNCH|chicken_breast|140",
              "LUNCH|broccoli|150",
              "LUNCH|olive_oil|6",
              "DINNER|purple_potato|130",
              "DINNER|tofu|150",
              "DINNER|asparagus|150",
              "SNACK|greek_yogurt|130",
              "SNACK|blueberry|70"),
          template(
              MealTemplateKind.TRAIN_B,
              MealTemplateVariant.LOW_SODIUM,
              "BREAKFAST|oats|45",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|skim_milk|250",
              "LUNCH|quinoa_rice|150",
              "LUNCH|chicken_breast|150",
              "LUNCH|broccoli|160",
              "LUNCH|cherry_tomato|100",
              "DINNER|soba|140",
              "DINNER|salmon|110",
              "DINNER|asparagus|150",
              "SNACK|apple|160",
              "SNACK|mixed_nuts|15"),
          template(
              MealTemplateKind.TRAIN_C,
              MealTemplateVariant.LOW_SODIUM,
              "BREAKFAST|oats|60",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|black_coffee|350",
              "LUNCH|brown_rice|140",
              "LUNCH|salmon|130",
              "LUNCH|broccoli|150",
              "LUNCH|cherry_tomato|120",
              "DINNER|corn|140",
              "DINNER|chicken_breast|140",
              "DINNER|asparagus|160",
              "SNACK|greek_yogurt|140",
              "SNACK|mixed_nuts|15"),
          template(
              MealTemplateKind.REST_A,
              MealTemplateVariant.LOW_SODIUM,
              "BREAKFAST|oats|35",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|cherry_tomato|120",
              "LUNCH|purple_potato|110",
              "LUNCH|chicken_breast|110",
              "LUNCH|asparagus|160",
              "LUNCH|avocado|50",
              "DINNER|tofu|160",
              "DINNER|salmon|80",
              "DINNER|broccoli|170",
              "SNACK|greek_yogurt|120",
              "SNACK|blueberry|60"),
          template(
              MealTemplateKind.REST_B,
              MealTemplateVariant.LOW_SODIUM,
              "BREAKFAST|oats|35",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|skim_milk|250",
              "LUNCH|brown_rice|160",
              "LUNCH|chicken_breast|150",
              "LUNCH|broccoli|150",
              "DINNER|corn|100",
              "DINNER|salmon|100",
              "DINNER|asparagus|160",
              "SNACK|apple|150",
              "SNACK|mixed_nuts|15"),
          template(
              MealTemplateKind.FASTING_DAY,
              MealTemplateVariant.LOW_SODIUM,
              "BREAKFAST|black_coffee|350",
              "LUNCH|brown_rice|160",
              "LUNCH|salmon|140",
              "LUNCH|broccoli|160",
              "LUNCH|boiled_egg|100",
              "DINNER|purple_potato|130",
              "DINNER|chicken_breast|150",
              "DINNER|cherry_tomato|160",
              "DINNER|avocado|50",
              "SNACK|greek_yogurt|150",
              "SNACK|blueberry|70"),
          template(
              MealTemplateKind.BULK_DAY,
              MealTemplateVariant.LOW_SODIUM,
              "BREAKFAST|oats|60",
              "BREAKFAST|boiled_egg|100",
              "BREAKFAST|skim_milk|250",
              "BREAKFAST|avocado|50",
              "LUNCH|brown_rice|190",
              "LUNCH|salmon|140",
              "LUNCH|broccoli|150",
              "LUNCH|cherry_tomato|120",
              "DINNER|purple_potato|160",
              "DINNER|chicken_breast|160",
              "DINNER|asparagus|150",
              "DINNER|olive_oil|8",
              "SNACK|whey_protein|30",
              "SNACK|mixed_nuts|20",
              "SNACK|blueberry|80"));

  /** 测试辅助类不允许实例化. */
  private MealTemplateFixtures() {}

  /**
   * 按种子数据的行创建模板.
   *
   * @param kind 模板种类.
   * @param variant 模板版本.
   * @param specs 每行一份食材：餐次|食材编码|克重.
   * @return 模板.
   */
  private static MealTemplate template(
      MealTemplateKind kind, MealTemplateVariant variant, String... specs) {
    return new MealTemplate(
        kind,
        variant,
        Arrays.stream(specs)
            .map(spec -> spec.split("\\|"))
            .map(fields ->
                new MealTemplateItem(
                    MealSlot.valueOf(fields[0]), fields[1], Integer.parseInt(fields[2])))
            .toList());
  }
}
