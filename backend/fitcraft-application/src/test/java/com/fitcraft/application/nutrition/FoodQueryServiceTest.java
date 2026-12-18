package com.fitcraft.application.nutrition;

import static com.fitcraft.application.nutrition.DietTestFixtures.OTHER_USER_ID;
import static com.fitcraft.application.nutrition.DietTestFixtures.customMeatballs;
import static com.fitcraft.application.nutrition.DietTestFixtures.foods;
import static com.fitcraft.application.plan.PlanTestFixtures.USER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.NutritionErrorCode;
import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.CommonErrorCode;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 食材库查询测试：份量预览按克重或份数换算营养.
 *
 * @author wbh.
 * @since 2026/12/18 00:51:41.
 */
@ExtendWith(MockitoExtension.class)
class FoodQueryServiceTest {

  /** 食材仓储. */
  @Mock private FoodRepository foodRepository;

  /** 被测服务. */
  private FoodQueryService service;

  /** 组装被测服务：MapStruct 生成的转换器. */
  @BeforeEach
  void setUp() {
    service = new FoodQueryService(foodRepository, new FoodAssemblerImpl());
  }

  /** 按份数记“一拳半米饭”：白米饭 1拳 150g，1.5拳换算为 225g、261 kcal. */
  @Test
  void previewPortion_units_convertsToGramsAndNutrition() {
    when(foodRepository.findByCodes(List.of("white_rice"))).thenReturn(foods("white_rice"));

    PortionPreviewVo preview =
        service.previewPortion(
            USER_ID, new FoodPortionQuery("white_rice", null, new BigDecimal("1.5")));

    assertThat(preview.grams()).isEqualTo(225);
    assertThat(preview.units()).isEqualByComparingTo("1.5");
    assertThat(preview.handPortion()).isEqualTo("1.5拳");
    assertThat(preview.nutrition().energyKcal()).isEqualTo(261);
  }

  /** 按克重精确到 1g：230g 白米饭折回约 1.5拳，热量 267 kcal. */
  @Test
  void previewPortion_grams_describesNearestHalf() {
    when(foodRepository.findByCodes(List.of("white_rice"))).thenReturn(foods("white_rice"));

    PortionPreviewVo preview =
        service.previewPortion(USER_ID, new FoodPortionQuery("white_rice", 230, null));

    assertThat(preview.grams()).isEqualTo(230);
    assertThat(preview.units()).isEqualByComparingTo("1.5");
    assertThat(preview.handPortion()).isEqualTo("约1.5拳");
    assertThat(preview.nutrition().energyKcal()).isEqualTo(267);
  }

  /** 克重与份数须二选一：都没给或都给了时按参数不合法处理. */
  @Test
  void previewPortion_neitherOrBoth_throwsParamInvalid() {
    assertParamInvalid(new FoodPortionQuery("white_rice", null, null));
    assertParamInvalid(new FoodPortionQuery("white_rice", 150, BigDecimal.ONE));
  }

  /** 别人的自定义食材按不存在处理，不透露是否存在. */
  @Test
  void previewPortion_othersCustomFood_throwsNotFound() {
    when(foodRepository.findByCodes(List.of("c_meatballs")))
        .thenReturn(List.of(customMeatballs(OTHER_USER_ID)));

    assertThatThrownBy(
            () -> service.previewPortion(USER_ID, new FoodPortionQuery("c_meatballs", 120, null)))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.FOOD_NOT_FOUND));
  }

  /**
   * 断言抛出参数不合法.
   *
   * @param query 查询条件.
   */
  private void assertParamInvalid(FoodPortionQuery query) {
    assertThatThrownBy(() -> service.previewPortion(USER_ID, query))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> {
              assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.PARAM_INVALID);
              assertThat(e.getMessage()).isEqualTo("请提供克重或份数（二选一）");
            });
  }
}
