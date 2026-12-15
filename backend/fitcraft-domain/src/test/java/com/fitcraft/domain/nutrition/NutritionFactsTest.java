package com.fitcraft.domain.nutrition;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * {@link NutritionFacts} 克重换算测试，期望值与原型 calcItemMacros 一致.
 *
 * @author wbh.
 * @since 2026/12/15 05:21:40.
 */
class NutritionFactsTest {

  /** 糙米饭每 100g 营养成分. */
  private static final NutritionFacts BROWN_RICE =
      new NutritionFacts(
          116,
          new Macronutrients(new BigDecimal("2.6"), new BigDecimal("24.5"), new BigDecimal("0.9")),
          new BigDecimal("1.8"),
          4);

  /** 150g 糙米饭按 1.5 倍换算，克数保留 1 位小数. */
  @Test
  void forGrams_150g_scalesAllNutrients() {
    NutritionFacts portion = BROWN_RICE.forGrams(150);

    assertThat(portion.energyKcal()).isEqualTo(174);
    assertThat(portion.macros().proteinG()).isEqualByComparingTo("3.9");
    assertThat(portion.macros().carbsG()).isEqualByComparingTo("36.8");
    assertThat(portion.macros().fatG()).isEqualByComparingTo("1.4");
    assertThat(portion.fiberG()).isEqualByComparingTo("2.7");
    assertThat(portion.sodiumMg()).isEqualTo(6);
  }

  /** 0g 时全部营养为 0. */
  @Test
  void forGrams_zero_returnsZero() {
    NutritionFacts portion = BROWN_RICE.forGrams(0);

    assertThat(portion.energyKcal()).isZero();
    assertThat(portion.macros().proteinG()).isEqualByComparingTo("0");
  }
}
