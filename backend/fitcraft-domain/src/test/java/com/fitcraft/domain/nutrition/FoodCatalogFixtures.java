package com.fitcraft.domain.nutrition;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 食材库测试夹具：与种子迁移 {@code V2__seed_food_catalog.sql}（原型 {@code data.js#FOOD_DB}）的 35 种食材及顺序一致.
 *
 * @author wbh.
 * @since 2026/12/17 02:40:00.
 */
public final class FoodCatalogFixtures {

  /** 全部食材，按运营排序. */
  public static final List<Food> CATALOG =
      List.of(
          food(1, "brown_rice|糙米饭|CARB|STAPLE|116,2.6,24.5,0.9,1.8,4|LOW|150|"),
          food(2, "purple_potato|蒸紫薯|CARB|STAPLE|106,1.8,24.0,0.2,3.2,18|LOW|150|"),
          food(3, "oats|纯燕麦片|CARB|STAPLE_DRY|377,13.5,67.0,6.7,10.1,6|LOW|45|"),
          food(4, "whole_wheat_bread|全麦吐司|CARB|STAPLE_DRY|246,9.2,43.0,3.5,6.0,380|LOW|70|"),
          food(5, "soba|荞麦面(熟)|CARB|STAPLE|112,5.1,21.8,0.6,2.4,60|LOW|160|"),
          food(6, "corn|甜玉米|CARB|STAPLE|106,3.8,21.2,1.2,2.9,15|LOW|150|"),
          food(7, "quinoa_rice|三色藜麦饭|CARB|STAPLE|124,4.4,21.3,1.9,2.8,7|LOW|140|"),
          food(8, "white_rice|白米饭|CARB|STAPLE|116,2.6,25.9,0.3,0.3,2|HIGH|150|"),
          food(9, "bagel|全麦贝果|CARB|STAPLE_DRY|258,9.8,49.0,1.8,4.5,360|MID|85|"),
          food(10, "chicken_breast|香煎鸡胸肉|PROTEIN|LEAN_PROTEIN|133,24.6,1.2,3.1,0.0,180|LOW|150|"),
          food(11, "shrimp|白灼基围虾仁|PROTEIN|LEAN_PROTEIN|93,18.6,0.8,1.4,0.0,210|LOW|160|"),
          food(12, "lean_beef|卤牛腱肉|PROTEIN|LEAN_PROTEIN|152,26.8,1.5,4.2,0.0,420|LOW|120|"),
          food(13, "salmon|香煎三文鱼|PROTEIN|FATTY_PROTEIN|184,20.4,0.0,11.2,0.0,75|LOW|130|"),
          food(14, "boiled_egg|水煮鸡蛋|PROTEIN|EGG_DAIRY|144,12.6,1.1,9.6,0.0,131|LOW|100|"),
          food(15, "tofu|香煎北豆腐|PROTEIN|LEAN_PROTEIN|118,12.2,2.8,6.4,0.8,15|LOW|160|"),
          food(16, "greek_yogurt|无糖希腊酸奶|PROTEIN|EGG_DAIRY|65,9.5,4.0,1.0,0.0,42|LOW|150|"),
          food(17, "skim_milk|低脂纯牛奶|PROTEIN|EGG_DAIRY|46,3.4,4.8,1.4,0.0,45|LOW|250|"),
          food(18, "whey_protein|乳清蛋白粉|PROTEIN|LEAN_PROTEIN|380,78.0,8.0,4.5,0.0,190|LOW|30|"),
          food(19, "basa_fish|清蒸巴沙鱼柳|PROTEIN|LEAN_PROTEIN|96,16.5,0.5,2.8,0.0,160|LOW|150|"),
          food(20, "broccoli|白灼西兰花|VEGGIE|GREEN_VEG|34,2.8,6.6,0.4,2.6,33|LOW|150|"),
          food(21, "spinach|清炒菠菜|VEGGIE|GREEN_VEG|38,2.9,4.2,1.2,2.4,140|LOW|150|"),
          food(22, "asparagus|蒜蓉芦笋|VEGGIE|GREEN_VEG|28,2.4,4.1,0.5,2.1,90|LOW|150|"),
          food(23, "cherry_tomato|圣女果|VEGGIE|FRUIT_VEG|25,0.9,5.5,0.2,1.8,8|LOW|150|"),
          food(24, "cucumber|凉拌黄瓜|VEGGIE|GREEN_VEG|22,0.8,3.8,0.4,1.1,110|LOW|150|"),
          food(25, "mushrooms|干煸杂菌|VEGGIE|GREEN_VEG|42,3.1,6.0,0.8,3.4,120|LOW|150|"),
          food(26, "blueberry|蓝莓|VEGGIE|FRUIT_VEG|57,0.7,14.5,0.3,2.4,1|LOW|80|"),
          food(27, "apple|苹果|VEGGIE|FRUIT_VEG|53,0.3,13.7,0.2,2.4,2|LOW|180|"),
          food(28, "avocado|牛油果|FAT|HEALTHY_FAT|160,2.0,8.5,14.7,6.7,7|LOW|60|"),
          food(29, "mixed_nuts|原味坚果|FAT|HEALTHY_FAT|610,17.0,18.0,52.0,8.0,12|LOW|20|"),
          food(30, "olive_oil|橄榄油|FAT|HEALTHY_FAT|884,0.0,0.0,100.0,0.0,0|LOW|10|"),
          food(31, "poke_bowl|鸡肉荞麦波奇碗|DINING|MEAL_BOX|118,9.8,13.2,2.9,2.2,220|LOW|380|"),
          food(32, "malatang_clean|清汤自选麻辣烫|DINING|MEAL_BOX|88,6.5,9.0,2.8,2.1,420|MID|450|"),
          food(33, "black_coffee|无糖冰美式|DINING|DRINK|3,0.2,0.5,0.0,0.0,5|LOW|350|"),
          food(34, "milk_tea|全糖珍珠奶茶|DINING|INDULGE|108,1.5,19.5,2.8,0.0,65|HIGH|500|ADDED_SUGAR"),
          food(
              35,
              "fried_chicken|香辣炸鸡腿|DINING|INDULGE|278,16.5,12.8,18.2,0.3,680|MID|180|"
                  + "HIGH_FAT_SODIUM"));

  /** 全部食材，按编码索引. */
  public static final Map<String, Food> BY_CODE =
      CATALOG.stream().collect(Collectors.toMap(Food::getCode, Function.identity()));

  /** 工具类不实例化. */
  private FoodCatalogFixtures() {}

  /**
   * 按编码取食材.
   *
   * @param code 食材编码.
   * @return 食材.
   */
  public static Food food(String code) {
    return BY_CODE.get(code);
  }

  /**
   * 按编码与克重创建一份食材.
   *
   * @param code 食材编码.
   * @param grams 克重，单位 g.
   * @return 餐单食材.
   */
  public static MealItem item(String code, int grams) {
    return MealItem.of(food(code), grams);
  }

  /**
   * 按种子数据的一行创建食材.
   *
   * @param id 主键.
   * @param spec 编码|名称|大类|换菜分组|每 100g 热量,蛋白,碳水,脂肪,纤维,钠|升糖指数|推荐克重|放纵预警（可空）.
   * @return 食材.
   */
  public static Food food(long id, String spec) {
    String[] fields = spec.split("\\|", -1);
    String[] values = fields[4].split(",");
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
        .portionUnit(new PortionUnit("份", BigDecimal.valueOf(Integer.parseInt(fields[6]))))
        .tags(List.of())
        .warning(fields[7].isEmpty() ? null : FoodWarning.valueOf(fields[7]))
        .build();
  }
}
