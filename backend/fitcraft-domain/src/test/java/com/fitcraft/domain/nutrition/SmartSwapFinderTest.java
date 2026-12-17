package com.fitcraft.domain.nutrition;

import static com.fitcraft.domain.nutrition.FoodCatalogFixtures.CATALOG;
import static com.fitcraft.domain.nutrition.FoodCatalogFixtures.item;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import org.junit.jupiter.api.Test;

/**
 * 等值换菜测试：候选与克重和原型 {@code engine.js#findSmartSwaps} 的计算结果一致.
 *
 * @author wbh.
 * @since 2026/12/17 02:46:00.
 */
class SmartSwapFinderTest {

  /** 被测领域服务. */
  private final SmartSwapFinder finder = new SmartSwapFinder();

  /** 主食按热量等值换算，按 10g 取整. */
  @Test
  void findSwaps_staple_convertsByEnergy() {
    assertThat(finder.findSwaps(item("brown_rice", 150), CATALOG))
        .extracting(option -> option.food().getCode(), SwapOption::grams, SwapOption::kcalDiff)
        .containsExactly(
            tuple("purple_potato", 160, -4),
            tuple("oats", 50, 15),
            tuple("whole_wheat_bread", 70, -2),
            tuple("soba", 160, 5),
            tuple("corn", 160, -4),
            tuple("quinoa_rice", 140, 0));
  }

  /** 蛋白类按蛋白等值换算，换算结果超过 350g 时封顶. */
  @Test
  void findSwaps_protein_convertsByProteinAndCapsGrams() {
    assertThat(finder.findSwaps(item("chicken_breast", 150), CATALOG))
        .extracting(option -> option.food().getCode(), SwapOption::grams)
        .containsExactly(
            tuple("shrimp", 200),
            tuple("lean_beef", 140),
            tuple("salmon", 180),
            tuple("boiled_egg", 290),
            tuple("tofu", 300),
            tuple("greek_yogurt", 350));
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
