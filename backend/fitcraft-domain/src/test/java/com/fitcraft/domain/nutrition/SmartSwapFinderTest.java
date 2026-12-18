package com.fitcraft.domain.nutrition;

import static com.fitcraft.domain.nutrition.FoodCatalogFixtures.CATALOG;
import static com.fitcraft.domain.nutrition.FoodCatalogFixtures.item;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 等值换菜测试：克重与原型 {@code engine.js#findSmartSwaps} 的计算结果一致.
 *
 * <p>候选顺序与原型不同：原型按食材库顺序取前 6 个同分组或同大类的候选，食材库扩充后改为同分组优先、再按食材库顺序.
 *
 * @author wbh.
 * @since 2026/12/17 02:46:00.
 */
class SmartSwapFinderTest {

  /** 被测领域服务. */
  private final SmartSwapFinder finder = new SmartSwapFinder();

  /** 主食按热量等值换算、按 10g 取整；同分组的熟主食排在同大类的干主食之前. */
  @Test
  void findSwaps_staple_prefersSameGroupAndConvertsByEnergy() {
    assertThat(finder.findSwaps(item("brown_rice", 150), CATALOG))
        .extracting(option -> option.food().getCode(), SwapOption::grams, SwapOption::kcalDiff)
        .containsExactly(
            tuple("purple_potato", 160, -4),
            tuple("soba", 160, 5),
            tuple("corn", 160, -4),
            tuple("quinoa_rice", 140, 0),
            tuple("white_rice", 150, 0),
            tuple("oats", 50, 15));
  }

  /** 蛋白类按蛋白等值换算、超过 350g 时封顶；同为低脂蛋白的排在其它蛋白之前. */
  @Test
  void findSwaps_protein_prefersSameGroupAndConvertsByProtein() {
    assertThat(finder.findSwaps(item("chicken_breast", 150), CATALOG))
        .extracting(option -> option.food().getCode(), SwapOption::grams)
        .containsExactly(
            tuple("shrimp", 200),
            tuple("lean_beef", 140),
            tuple("tofu", 300),
            tuple("whey_protein", 50),
            tuple("basa_fish", 220),
            tuple("salmon", 180));
  }

  /** 饮品优先换成其它饮品：食材库里外食套餐排在饮品之前，也不会挤掉同分组的饮品. */
  @Test
  void findSwaps_drink_prefersOtherDrinksOverMealBoxes() {
    List<Food> catalog =
        List.of(
            FoodCatalogFixtures.food("poke_bowl"),
            FoodCatalogFixtures.food("malatang_clean"),
            FoodCatalogFixtures.food(
                101,
                "shaxian_chicken_rice|沙县鸡腿饭|DINING|MEAL_BOX|172,8.0,22.0,5.8,0.6,380|HIGH|450|"),
            FoodCatalogFixtures.food("black_coffee"),
            FoodCatalogFixtures.food(
                102, "oolong_tea|无糖乌龙茶|DINING|DRINK|0,0.0,0.0,0.0,0.0,10|LOW|500|"),
            FoodCatalogFixtures.food(
                103, "latte|无糖拿铁|DINING|DRINK|48,2.6,3.8,2.5,0.0,40|LOW|350|"));

    assertThat(finder.findSwaps(item("black_coffee", 350), catalog))
        .extracting(option -> option.food().getCode())
        .containsExactly(
            "oolong_tea", "latte", "poke_bowl", "malatang_clean", "shaxian_chicken_rice");
  }

  /** 放纵食物只推荐非放纵的外食替代，不会推荐另一种放纵食物. */
  @Test
  void findSwaps_indulgence_excludesOtherIndulgences() {
    assertThat(finder.findSwaps(item("milk_tea", 500), CATALOG))
        .extracting(option -> option.food().getCode(), SwapOption::grams, SwapOption::kcalDiff)
        .containsExactly(
            tuple("poke_bowl", 350, -127),
            tuple("malatang_clean", 350, -232),
            tuple("black_coffee", 350, -529));
  }
}
