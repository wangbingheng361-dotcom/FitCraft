package com.fitcraft.application.nutrition;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.GlycemicIndex;
import com.fitcraft.domain.nutrition.Macronutrients;
import com.fitcraft.domain.nutrition.NutritionFacts;
import com.fitcraft.domain.nutrition.PortionUnit;
import com.fitcraft.domain.nutrition.SwapGroup;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link FoodAssembler} 转换测试.
 *
 * @author wbh.
 * @since 2026/12/15 05:34:33.
 */
class FoodAssemblerTest {

  /** 被测转换器. */
  private final FoodAssembler assembler = new FoodAssemblerImpl();

  /** 视图同时带每 100g 与推荐单份营养，单份由领域模型折算；份量描述与份数范围也由领域模型给出. */
  @Test
  void toVo_brownRice_includesPer100gAndDefaultPortion() {
    Food brownRice =
        Food.builder()
            .code("brown_rice")
            .name("糙米饭")
            .category(FoodCategory.CARB)
            .swapGroup(SwapGroup.STAPLE)
            .glycemicIndex(GlycemicIndex.LOW)
            .defaultGrams(150)
            .portionUnit(new PortionUnit("拳", new BigDecimal("150")))
            .tags(List.of("低GI", "慢碳"))
            .nutritionPer100g(
                new NutritionFacts(
                    116,
                    new Macronutrients(
                        new BigDecimal("2.6"), new BigDecimal("24.5"), new BigDecimal("0.9")),
                    new BigDecimal("1.8"),
                    4))
            .build();

    FoodVo vo = assembler.toVo(brownRice);

    assertThat(vo.per100g().energyKcal()).isEqualTo(116);
    assertThat(vo.per100g().proteinG()).isEqualByComparingTo("2.6");
    assertThat(vo.defaultPortion().energyKcal()).isEqualTo(174);
    assertThat(vo.defaultPortion().carbsG()).isEqualByComparingTo("36.8");
    assertThat(vo.tags()).containsExactly("低GI", "慢碳");
    assertThat(vo.handPortion()).isEqualTo("1拳");
    assertThat(vo.portionUnit().name()).isEqualTo("拳");
    assertThat(vo.portionUnit().minUnits()).isEqualByComparingTo("0.5");
    assertThat(vo.portionUnit().maxUnits()).isEqualByComparingTo("6.5");
  }
}
