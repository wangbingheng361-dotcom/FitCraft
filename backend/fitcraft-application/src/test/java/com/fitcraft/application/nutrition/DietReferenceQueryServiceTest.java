package com.fitcraft.application.nutrition;

import static com.fitcraft.application.nutrition.DietTestFixtures.FOODS;
import static com.fitcraft.application.nutrition.DietTestFixtures.FOODS_BY_CODE;
import static com.fitcraft.application.nutrition.DietTestFixtures.OTHER_USER_ID;
import static com.fitcraft.application.nutrition.DietTestFixtures.customMeatballs;
import static com.fitcraft.application.nutrition.DietTestFixtures.foods;
import static com.fitcraft.application.plan.PlanTestFixtures.USER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

import com.fitcraft.application.plan.PlanAssemblerImpl;
import com.fitcraft.domain.nutrition.EatingOutGuideRepository;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodPortion;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.MealInspiration;
import com.fitcraft.domain.nutrition.MealInspirationRepository;
import com.fitcraft.domain.nutrition.MealSlot;
import com.fitcraft.domain.nutrition.NutritionErrorCode;
import com.fitcraft.domain.nutrition.SmartSwapFinder;
import com.fitcraft.domain.shared.BusinessException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 饮食工具与参考数据查询测试.
 *
 * @author wbh.
 * @since 2026/12/17 04:12:00.
 */
@ExtendWith(MockitoExtension.class)
class DietReferenceQueryServiceTest {

  /** 食材仓储. */
  @Mock private FoodRepository foodRepository;

  /** 餐食灵感仓储. */
  @Mock private MealInspirationRepository mealInspirationRepository;

  /** 外食指南仓储. */
  @Mock private EatingOutGuideRepository eatingOutGuideRepository;

  /** 被测服务. */
  private DietReferenceQueryService service;

  /** 组装被测服务：真实的换菜领域服务与 MapStruct 生成的转换器. */
  @BeforeEach
  void setUp() {
    service =
        new DietReferenceQueryService(
            foodRepository,
            mealInspirationRepository,
            eatingOutGuideRepository,
            new SmartSwapFinder(),
            new DietAssemblerImpl(new PlanAssemblerImpl()));
  }

  /** 糙米饭 150g 按热量等值换成主食，同为熟主食的白米饭在前；候选只来自用户能看到的启用中食材. */
  @Test
  void findSwaps_brownRice_returnsEnergyEquivalentStaples() {
    when(foodRepository.findByCodes(List.of("brown_rice"))).thenReturn(foods("brown_rice"));
    when(foodRepository.findVisibleTo(USER_ID, null)).thenReturn(FOODS);

    List<SwapOptionVo> options = service.findSwaps(USER_ID, "brown_rice", 150);

    assertThat(options)
        .extracting(SwapOptionVo::foodCode, SwapOptionVo::grams, SwapOptionVo::kcalDiff)
        .containsExactly(
            tuple("white_rice", 150, 0), tuple("oats", 50, 15), tuple("whole_wheat_bread", 70, -2));
  }

  /** 换菜候选的份量描述按换算后的克重生成：50g 燕麦约 4.5平勺，而不是固定的推荐单份描述. */
  @Test
  void findSwaps_brownRice_describesSwappedGrams() {
    when(foodRepository.findByCodes(List.of("brown_rice"))).thenReturn(foods("brown_rice"));
    when(foodRepository.findVisibleTo(USER_ID, null)).thenReturn(FOODS);

    List<SwapOptionVo> options = service.findSwaps(USER_ID, "brown_rice", 150);

    assertThat(options).extracting(SwapOptionVo::handPortion).containsExactly("1拳", "约4.5平勺", "2片");
  }

  /** 克重超出范围时由领域层拒绝. */
  @Test
  void findSwaps_gramsOutOfRange_throwsMealOutOfRange() {
    when(foodRepository.findByCodes(List.of("brown_rice"))).thenReturn(foods("brown_rice"));

    assertThatThrownBy(() -> service.findSwaps(USER_ID, "brown_rice", 5))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.MEAL_OUT_OF_RANGE));
  }

  /** 本人的自定义食材也是换菜候选，并标明是自定义的（前端不找食材图片）. */
  @Test
  void findSwaps_ownCustomFoodInGroup_isCandidate() {
    when(foodRepository.findByCodes(List.of("chicken_breast"))).thenReturn(foods("chicken_breast"));
    List<Food> visible = new ArrayList<>(FOODS);
    visible.add(customMeatballs(USER_ID));
    when(foodRepository.findVisibleTo(USER_ID, null)).thenReturn(visible);

    List<SwapOptionVo> options = service.findSwaps(USER_ID, "chicken_breast", 150);

    assertThat(options)
        .extracting(SwapOptionVo::foodCode, SwapOptionVo::custom)
        .contains(tuple("c_meatballs", true), tuple("shrimp", false));
  }

  /** 别人的自定义食材按不存在处理，不透露它是否存在. */
  @Test
  void findSwaps_otherUsersCustomFood_throwsFoodNotFound() {
    when(foodRepository.findByCodes(List.of("c_meatballs")))
        .thenReturn(List.of(customMeatballs(OTHER_USER_ID)));

    assertThatThrownBy(() -> service.findSwaps(USER_ID, "c_meatballs", 120))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.FOOD_NOT_FOUND));
  }

  /** 大餐对冲：超出 500 kcal 时每天微调 138 kcal、快走 25 分钟. */
  @Test
  void rescue_500Kcal_returnsGentlePlan() {
    CheatMealRescueVo rescue = service.rescue(500);

    assertThat(rescue.perDayTrimKcal()).isEqualTo(138);
    assertThat(rescue.walkMinutes()).isEqualTo(25);
    assertThat(rescue.steps()).hasSize(3);
  }

  /** 餐食灵感解析食材并合计热量，食材只批量查询一次. */
  @Test
  void listInspirations_resolvesFoodsAndEnergy() {
    MealInspiration snack =
        new MealInspiration(
            "snack_a",
            MealSlot.SNACK,
            "下午防馋",
            "酸奶坚果",
            List.of(new FoodPortion("greek_yogurt", 120), new FoodPortion("mixed_nuts", 15)));
    when(mealInspirationRepository.findAll()).thenReturn(List.of(snack));
    when(foodRepository.findByCodes(anyCollection()))
        .thenReturn(List.of(FOODS_BY_CODE.get("greek_yogurt"), FOODS_BY_CODE.get("mixed_nuts")));

    List<MealInspirationVo> inspirations = service.listInspirations();

    assertThat(inspirations)
        .extracting(
            MealInspirationVo::code, MealInspirationVo::slotLabel, MealInspirationVo::energyKcal)
        .containsExactly(tuple("snack_a", "加餐", 170));
    assertThat(inspirations.getFirst().items())
        .extracting(DietItemVo::foodName)
        .containsExactly("无糖希腊酸奶", "原味坚果");
  }
}
