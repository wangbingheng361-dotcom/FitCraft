package com.fitcraft.application.nutrition;

import static com.fitcraft.application.nutrition.DietTestFixtures.FOODS_BY_CODE;
import static com.fitcraft.application.nutrition.DietTestFixtures.OTHER_USER_ID;
import static com.fitcraft.application.nutrition.DietTestFixtures.customMeatballs;
import static com.fitcraft.application.nutrition.DietTestFixtures.foods;
import static com.fitcraft.application.plan.PlanTestFixtures.CLOCK;
import static com.fitcraft.application.plan.PlanTestFixtures.TODAY;
import static com.fitcraft.application.plan.PlanTestFixtures.USER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fitcraft.application.plan.PlanAssemblerImpl;
import com.fitcraft.application.plan.PlannedWeek;
import com.fitcraft.application.plan.WeekMenuQueryService;
import com.fitcraft.domain.nutrition.DietAlertCode;
import com.fitcraft.domain.nutrition.DietAlertLevel;
import com.fitcraft.domain.nutrition.DietDay;
import com.fitcraft.domain.nutrition.DietDayRepository;
import com.fitcraft.domain.nutrition.DietEvaluator;
import com.fitcraft.domain.nutrition.DietFixCalculator;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.nutrition.MealInspirationRepository;
import com.fitcraft.domain.nutrition.MealItem;
import com.fitcraft.domain.nutrition.MealSlot;
import com.fitcraft.domain.nutrition.NutritionErrorCode;
import com.fitcraft.domain.plan.DailyCheckIn;
import com.fitcraft.domain.plan.DailyCheckInRepository;
import com.fitcraft.domain.plan.DayTargetCalculator;
import com.fitcraft.domain.plan.Readiness;
import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.training.WorkoutType;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 饮食记录用例测试：时钟固定在周一 2026-12-14，本周为 12-14 ~ 12-20，档案为林晚，执行温和减脂方案.
 *
 * @author wbh.
 * @since 2026/12/17 04:08:00.
 */
@ExtendWith(MockitoExtension.class)
class DietDayAppServiceTest {

  /** 本周三. */
  private static final LocalDate WEDNESDAY = LocalDate.of(2026, 12, 16);

  /** 周餐单用例. */
  @Mock private WeekMenuQueryService weekMenuQueryService;

  /** 每日打卡仓储. */
  @Mock private DailyCheckInRepository dailyCheckInRepository;

  /** 饮食记录仓储. */
  @Mock private DietDayRepository dietDayRepository;

  /** 食材仓储. */
  @Mock private FoodRepository foodRepository;

  /** 餐食灵感仓储. */
  @Mock private MealInspirationRepository mealInspirationRepository;

  /** 被测服务. */
  private DietDayAppService service;

  /** 林晚的一周推荐餐单. */
  private PlannedWeek planned;

  /** 组装被测服务：真实的目标计算、饮食评分与 MapStruct 生成的转换器. */
  @BeforeEach
  void setUp() {
    service =
        new DietDayAppService(
            weekMenuQueryService,
            dailyCheckInRepository,
            dietDayRepository,
            foodRepository,
            mealInspirationRepository,
            new DayTargetCalculator(),
            new DietEvaluator(),
            new DietFixCalculator(),
            new DietAssemblerImpl(new PlanAssemblerImpl()),
            CLOCK);
    planned = DietTestFixtures.linWanPlannedWeek();
  }

  /** 本周都没有调整过：7 天都按方案推荐餐单评分，打卡与饮食记录各只查一次本周范围. */
  @Test
  void getWeek_noRecords_scoresPlanDefaultsForSevenDays() {
    givenPlannedWeek();

    DietWeekVo week = service.getWeek(USER_ID);

    assertThat(week.today()).isEqualTo(TODAY);
    assertThat(week.days())
        .extracting(DietDaySummaryVo::dayOfWeek)
        .containsExactly(DayOfWeek.values());
    assertThat(week.days()).extracting(DietDaySummaryVo::customized).containsOnly(false);
    assertThat(week.days())
        .extracting(DietDaySummaryVo::today)
        .containsExactly(true, false, false, false, false, false, false);
    assertThat(week.days().getFirst().targetKcal()).isEqualTo(1594);
    assertThat(week.days()).allSatisfy(day -> assertThat(day.score()).isPositive());
    verify(dietDayRepository).findByUserIdBetween(USER_ID, TODAY, LocalDate.of(2026, 12, 20));
    verify(dailyCheckInRepository).findByUserIdBetween(USER_ID, TODAY, LocalDate.of(2026, 12, 20));
  }

  /** 只能查看本周：下周一被拒绝，且不会去装配餐单. */
  @Test
  void getDay_nextWeek_throwsDateOutOfWeek() {
    assertThatThrownBy(() -> service.getDay(USER_ID, LocalDate.of(2026, 12, 21)))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.DATE_OUT_OF_WEEK));
    verifyNoInteractions(weekMenuQueryService);
  }

  /** 今天打卡疲惫：按调整后的目标评分，建议训练改为拉伸恢复. */
  @Test
  void getDay_todayTired_usesCheckInCondition() {
    givenPlannedWeek();
    DailyCheckIn checkIn = DailyCheckIn.defaultFor(USER_ID, TODAY);
    checkIn.update(Readiness.TIRED, false);
    when(dailyCheckInRepository.findByUserIdAndDate(USER_ID, TODAY))
        .thenReturn(Optional.of(checkIn));

    DietDayVo day = service.getDay(USER_ID, TODAY);

    assertThat(day.today()).isTrue();
    assertThat(day.customized()).isFalse();
    assertThat(day.targets().recommendedWorkout().type()).isEqualTo(WorkoutType.STRETCH);
    assertThat(day.targets().adjustmentNote()).isNotBlank();
    assertThat(day.meals())
        .extracting(DietMealVo::slotLabel)
        .containsExactly("早餐", "午餐", "晚餐", "加餐");
  }

  /** 第一次整体保存：按入参落库（缺少的餐次为空），返回调整后的评分. */
  @Test
  void saveDay_firstEdit_savesCommandMeals() {
    givenPlannedWeek();
    givenSavedAsIs();
    when(foodRepository.findByCodes(anyCollection()))
        .thenReturn(foods("brown_rice", "chicken_breast"));
    SaveDietDayCmd cmd =
        SaveDietDayCmd.builder()
            .meals(
                List.of(
                    DietMealCmd.builder()
                        .slot(MealSlot.LUNCH)
                        .items(
                            List.of(
                                new DietItemCmd("brown_rice", 200),
                                new DietItemCmd("chicken_breast", 150)))
                        .build()))
            .build();

    DietDayVo day = service.saveDay(USER_ID, WEDNESDAY, cmd);

    DietDay saved = capturedSave();
    assertThat(saved.getDate()).isEqualTo(WEDNESDAY);
    assertThat(saved.getMeals().get(1).items())
        .extracting(item -> item.food().getCode(), MealItem::grams)
        .containsExactly(tuple("brown_rice", 200), tuple("chicken_breast", 150));
    assertThat(saved.getMeals().get(0).items()).isEmpty();
    assertThat(day.customized()).isTrue();
    assertThat(day.evaluation().totals().energyKcal()).isEqualTo(432);
    assertThat(day.evaluation().alerts())
        .extracting(DietAlertVo::code)
        .startsWith(DietAlertCode.BELOW_BMR);
  }

  /** 入参里有不存在的食材：提示刷新，不保存. */
  @Test
  void saveDay_unknownFood_throwsFoodNotFound() {
    when(foodRepository.findByCodes(anyCollection())).thenReturn(List.of());
    SaveDietDayCmd cmd =
        SaveDietDayCmd.builder()
            .meals(
                List.of(
                    DietMealCmd.builder()
                        .slot(MealSlot.LUNCH)
                        .items(List.of(new DietItemCmd("unicorn_meat", 100)))
                        .build()))
            .build();

    assertThatThrownBy(() -> service.saveDay(USER_ID, WEDNESDAY, cmd))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.FOOD_NOT_FOUND));
    verify(dietDayRepository, never()).save(any());
  }

  /** 入参里有别人的自定义食材：按不存在处理，不保存. */
  @Test
  void saveDay_otherUsersCustomFood_throwsFoodNotFound() {
    when(foodRepository.findByCodes(anyCollection()))
        .thenReturn(List.of(customMeatballs(OTHER_USER_ID)));
    SaveDietDayCmd cmd =
        SaveDietDayCmd.builder()
            .meals(
                List.of(
                    DietMealCmd.builder()
                        .slot(MealSlot.LUNCH)
                        .items(List.of(new DietItemCmd("c_meatballs", 120)))
                        .build()))
            .build();

    assertThatThrownBy(() -> service.saveDay(USER_ID, WEDNESDAY, cmd))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.FOOD_NOT_FOUND));
    verify(dietDayRepository, never()).save(any());
  }

  /** 低于代谢底线的一键补足：只有一个鸡蛋，缺口超过整份，在加餐末尾追加整份全麦吐司、希腊酸奶和坚果. */
  @Test
  void applyFix_belowBmr_appendsSnackBundle() {
    givenPlannedWeek();
    givenSavedAsIs();
    DietDay existing =
        DietDay.create(
            USER_ID,
            WEDNESDAY,
            List.of(
                new Meal(
                    MealSlot.SNACK, List.of(MealItem.of(FOODS_BY_CODE.get("boiled_egg"), 50)))));
    when(dietDayRepository.findByUserIdAndDate(USER_ID, WEDNESDAY))
        .thenReturn(Optional.of(existing));
    when(foodRepository.findByCodes(anyCollection()))
        .thenReturn(foods("whole_wheat_bread", "greek_yogurt", "mixed_nuts"));

    service.applyFix(USER_ID, WEDNESDAY, DietAlertCode.BELOW_BMR);

    assertThat(capturedSave().getMeals().get(3).items())
        .extracting(item -> item.food().getCode(), MealItem::grams)
        .containsExactly(
            tuple("boiled_egg", 50),
            tuple("whole_wheat_bread", 70),
            tuple("greek_yogurt", 150),
            tuple("mixed_nuts", 15));
  }

  /**
   * 只差一点时按缺口补：周三目标 1364、安全下限 1341，推荐餐单（1375 kcal）删掉加餐后为 1245 kcal，差 96 kcal，只补全麦吐司 40g（98 kcal），补足后
   * 1343 kcal，不会冲过预算.
   */
  @Test
  void applyFix_belowBmrSmallGap_addsOnlyWhatCoversGap() {
    givenPlannedWeek();
    givenSavedAsIs();
    List<Meal> withoutSnack =
        planned.menu().day(DayOfWeek.WEDNESDAY).meals().stream()
            .map(meal -> meal.slot() == MealSlot.SNACK ? new Meal(MealSlot.SNACK, List.of()) : meal)
            .toList();
    when(dietDayRepository.findByUserIdAndDate(USER_ID, WEDNESDAY))
        .thenReturn(Optional.of(DietDay.create(USER_ID, WEDNESDAY, withoutSnack)));
    when(foodRepository.findByCodes(anyCollection()))
        .thenReturn(foods("whole_wheat_bread", "greek_yogurt", "mixed_nuts"));

    DietDayVo day = service.applyFix(USER_ID, WEDNESDAY, DietAlertCode.BELOW_BMR);

    assertThat(capturedSave().getMeals().get(3).items())
        .extracting(item -> item.food().getCode(), MealItem::grams)
        .containsExactly(tuple("whole_wheat_bread", 40));
    assertThat(day.evaluation().totals().energyKcal()).isEqualTo(1343);
  }

  /** 高 GI 提醒没有可一键追加的食材，拒绝. */
  @Test
  void applyFix_highGi_throwsNotApplicable() {
    assertThatThrownBy(() -> service.applyFix(USER_ID, WEDNESDAY, DietAlertCode.HIGH_GI))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.FIX_NOT_APPLICABLE));
  }

  /** 没有调整过的周一复制到周三：周三保存为周一的推荐餐单. */
  @Test
  void copyDay_plannedSource_copiesToTarget() {
    givenPlannedWeek();
    givenSavedAsIs();
    CopyDietDayCmd cmd = CopyDietDayCmd.builder().targetDate(WEDNESDAY).build();

    DietDayVo day = service.copyDay(USER_ID, TODAY, cmd);

    assertThat(capturedSave().getMeals()).isEqualTo(planned.menu().day(DayOfWeek.MONDAY).meals());
    assertThat(day.date()).isEqualTo(WEDNESDAY);
    assertThat(day.customized()).isTrue();
  }

  /** 恢复方案推荐：删除当天记录，返回推荐餐单. */
  @Test
  void resetDay_customizedDay_deletesAndReturnsPlanDefault() {
    givenPlannedWeek();

    DietDayVo day = service.resetDay(USER_ID, WEDNESDAY);

    verify(dietDayRepository).deleteByUserIdAndDate(USER_ID, WEDNESDAY);
    assertThat(day.customized()).isFalse();
    assertThat(day.meals().get(1).items())
        .extracting(DietItemVo::foodCode)
        .containsExactly("brown_rice", "chicken_breast", "broccoli");
    assertThat(day.evaluation().status()).isNotEqualTo(DietAlertLevel.INFO);
  }

  /** 用户执行温和减脂方案. */
  private void givenPlannedWeek() {
    when(weekMenuQueryService.loadPlannedWeek(USER_ID)).thenReturn(planned);
  }

  /** 仓储按原样返回保存的记录. */
  private void givenSavedAsIs() {
    when(dietDayRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
  }

  /**
   * 取出保存的饮食记录.
   *
   * @return 保存的饮食记录.
   */
  private DietDay capturedSave() {
    ArgumentCaptor<DietDay> captor = ArgumentCaptor.forClass(DietDay.class);
    verify(dietDayRepository).save(captor.capture());
    return captor.getValue();
  }
}
