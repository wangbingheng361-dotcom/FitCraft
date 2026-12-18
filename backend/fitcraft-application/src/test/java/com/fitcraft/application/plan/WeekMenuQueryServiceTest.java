package com.fitcraft.application.plan;

import static com.fitcraft.application.plan.PlanTestFixtures.CLOCK;
import static com.fitcraft.application.plan.PlanTestFixtures.TODAY;
import static com.fitcraft.application.plan.PlanTestFixtures.USER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.nutrition.DietDay;
import com.fitcraft.domain.nutrition.DietDayRepository;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.GlycemicIndex;
import com.fitcraft.domain.nutrition.Macronutrients;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.nutrition.MealItem;
import com.fitcraft.domain.nutrition.MealSlot;
import com.fitcraft.domain.nutrition.NutritionFacts;
import com.fitcraft.domain.nutrition.PortionUnit;
import com.fitcraft.domain.nutrition.SwapGroup;
import com.fitcraft.domain.plan.DayTargetCalculator;
import com.fitcraft.domain.plan.MealTemplate;
import com.fitcraft.domain.plan.MealTemplateItem;
import com.fitcraft.domain.plan.MealTemplateKind;
import com.fitcraft.domain.plan.MealTemplateRepository;
import com.fitcraft.domain.plan.MealTemplateVariant;
import com.fitcraft.domain.plan.PlanErrorCode;
import com.fitcraft.domain.plan.PlanSelection;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.fitcraft.domain.plan.WeekMenuPlanner;
import com.fitcraft.domain.shared.BusinessException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link WeekMenuQueryService} 一周餐单与备餐清单测试：重点验证批量取数与视图组装，缩放规则由领域测试覆盖.
 *
 * @author wbh.
 * @since 2026/12/16 23:42:10.
 */
@ExtendWith(MockitoExtension.class)
class WeekMenuQueryServiceTest {

  /** 身体档案用例. */
  @Mock private BodyProfileAppService bodyProfileAppService;

  /** 用户方案仓储. */
  @Mock private UserPlanRepository userPlanRepository;

  /** 餐单模板仓储. */
  @Mock private MealTemplateRepository mealTemplateRepository;

  /** 食材仓储. */
  @Mock private FoodRepository foodRepository;

  /** 饮食记录仓储. */
  @Mock private DietDayRepository dietDayRepository;

  /** 被测服务. */
  private WeekMenuQueryService service;

  /** 组装被测服务：真实餐单装配器与 MapStruct 生成的转换器. */
  @BeforeEach
  void setUp() {
    service =
        new WeekMenuQueryService(
            bodyProfileAppService,
            userPlanRepository,
            mealTemplateRepository,
            foodRepository,
            new WeekMenuPlanner(new DayTargetCalculator()),
            dietDayRepository,
            new PlanAssemblerImpl(),
            CLOCK);
    when(bodyProfileAppService.loadSnapshot(USER_ID)).thenReturn(PlanTestFixtures.linWan());
  }

  /** 一周餐单：周一到周日 7 天，每天固定四个餐次（模板没有的餐次为空），模板用到的食材只批量查询一次. */
  @Test
  void getWeekMenu_activePlan_returnsSevenDaysWithOneFoodQuery() {
    givenGentleCutWithTemplates();

    List<DayMenuVo> days = service.getWeekMenu(USER_ID);

    assertThat(days).extracting(DayMenuVo::dayOfWeek).containsExactly(DayOfWeek.values());
    assertThat(days.getFirst().targetKcal()).isEqualTo(1594);
    assertThat(days.getFirst().meals())
        .extracting(MealVo::slotLabel)
        .containsExactly("早餐", "午餐", "晚餐", "加餐");
    assertThat(days.getFirst().meals().get(2).items()).isEmpty();
    ArgumentCaptor<Collection<String>> codes = ArgumentCaptor.captor();
    verify(foodRepository).findByCodes(codes.capture());
    assertThat(codes.getValue())
        .containsExactlyInAnyOrder(
            "chicken_breast",
            "brown_rice",
            "greek_yogurt",
            "oats",
            "whey_protein",
            "blueberry",
            "mixed_nuts");
  }

  /** 备餐清单：按大类分组，蛋白质在前，带一周出现次数. */
  @Test
  void getPrepList_activePlan_groupsByCategory() {
    givenGentleCutWithTemplates();

    List<PrepGroupVo> groups = service.getPrepList(USER_ID);

    assertThat(groups)
        .extracting(PrepGroupVo::category)
        .containsExactly(FoodCategory.PROTEIN, FoodCategory.CARB);
    assertThat(groups.getFirst().items().getFirst().foodName()).isEqualTo("chicken_breast");
    assertThat(groups.getFirst().items().getFirst().times()).isEqualTo(7);
  }

  /** 用户本周调整过的日子换入周餐单，备餐清单按调整后的餐单汇总；只查本周（周一到周日）的饮食记录. */
  @Test
  void getPrepList_adjustedWednesday_aggregatesAdjustedMeals() {
    givenGentleCutWithTemplates();
    Food chicken = food("chicken_breast", FoodCategory.PROTEIN, 133);
    DietDay wednesday =
        DietDay.create(
            USER_ID,
            LocalDate.of(2026, 12, 16),
            List.of(new Meal(MealSlot.BREAKFAST, List.of(MealItem.of(chicken, 500)))));
    when(dietDayRepository.findByUserIdBetween(
            USER_ID, LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 20)))
        .thenReturn(List.of(wednesday));

    List<PrepGroupVo> groups = service.getPrepList(USER_ID);

    assertThat(groups.get(0).items().getFirst().times()).isEqualTo(7);
    assertThat(groups.get(1).items().getFirst().foodName()).isEqualTo("brown_rice");
    assertThat(groups.get(1).items().getFirst().times()).isEqualTo(6);
  }

  /** 没有执行中的方案时不生成餐单. */
  @Test
  void getWeekMenu_noPlan_throwsNoActivePlan() {
    when(userPlanRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getWeekMenu(USER_ID))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(PlanErrorCode.NO_ACTIVE_PLAN));
  }

  /** 用户执行温和减脂方案，每种模板都是“早餐鸡胸 + 午餐糙米”；模板很小，放大到上限后低于目标的 95%，装配时还会往加餐里加希腊酸奶、燕麦等（测试食材单份 100g）. */
  private void givenGentleCutWithTemplates() {
    UserPlan plan = UserPlan.start(USER_ID, PlanSelection.of(PlanTestFixtures.gentleCut()), TODAY);
    when(userPlanRepository.findByUserId(USER_ID)).thenReturn(Optional.of(plan));
    List<MealTemplateItem> items =
        List.of(
            new MealTemplateItem(MealSlot.BREAKFAST, "chicken_breast", 150),
            new MealTemplateItem(MealSlot.LUNCH, "brown_rice", 200));
    List<MealTemplate> templates =
        Arrays.stream(MealTemplateKind.values())
            .map(kind -> new MealTemplate(kind, MealTemplateVariant.STANDARD, items))
            .toList();
    when(mealTemplateRepository.findAll()).thenReturn(templates);
    when(foodRepository.findByCodes(anyCollection()))
        .thenReturn(
            List.of(
                food("chicken_breast", FoodCategory.PROTEIN, 133),
                food("brown_rice", FoodCategory.CARB, 116),
                food("greek_yogurt", FoodCategory.PROTEIN, 65),
                food("oats", FoodCategory.CARB, 377),
                food("whey_protein", FoodCategory.PROTEIN, 380),
                food("blueberry", FoodCategory.VEGGIE, 57),
                food("mixed_nuts", FoodCategory.FAT, 610)));
  }

  /**
   * 构造只关心热量与大类的食材.
   *
   * @param code 编码，同时作为名称.
   * @param category 大类.
   * @param kcalPer100g 每 100g 热量.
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
