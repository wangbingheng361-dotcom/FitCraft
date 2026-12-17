package com.fitcraft.application.plan;

import static com.fitcraft.application.plan.PlanTestFixtures.CLOCK;
import static com.fitcraft.application.plan.PlanTestFixtures.TODAY;
import static com.fitcraft.application.plan.PlanTestFixtures.USER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.plan.DailyCheckIn;
import com.fitcraft.domain.plan.DailyCheckInRepository;
import com.fitcraft.domain.plan.DayTargetCalculator;
import com.fitcraft.domain.plan.PlanSelection;
import com.fitcraft.domain.plan.Readiness;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.fitcraft.domain.training.WorkoutType;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link TodayAppService} 今日目标与状态打卡测试；数值与原型中林晚的结果一致.
 *
 * @author wbh.
 * @since 2026/12/16 23:38:30.
 */
@ExtendWith(MockitoExtension.class)
class TodayAppServiceTest {

  /** 身体档案用例. */
  @Mock private BodyProfileAppService bodyProfileAppService;

  /** 用户方案仓储. */
  @Mock private UserPlanRepository userPlanRepository;

  /** 每日打卡仓储. */
  @Mock private DailyCheckInRepository dailyCheckInRepository;

  /** 被测服务. */
  private TodayAppService service;

  /** 组装被测服务：真实目标计算器与 MapStruct 生成的转换器，时钟固定在周一，档案为林晚. */
  @BeforeEach
  void setUp() {
    service =
        new TodayAppService(
            bodyProfileAppService,
            userPlanRepository,
            dailyCheckInRepository,
            new DayTargetCalculator(),
            new PlanAssemblerImpl(),
            CLOCK);
    when(bodyProfileAppService.loadSnapshot(USER_ID)).thenReturn(PlanTestFixtures.linWan());
  }

  /** 尚未启用方案：按默认参数（每天休息、缺口 350）给出今日目标，方案摘要为空. */
  @Test
  void getToday_noPlan_usesDefaultSettings() {
    when(userPlanRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
    when(dailyCheckInRepository.findByUserIdAndDate(USER_ID, TODAY)).thenReturn(Optional.empty());

    TodayVo vo = service.getToday(USER_ID);

    assertThat(vo.plan()).isNull();
    assertThat(vo.readiness()).isEqualTo(Readiness.NORMAL);
    assertThat(vo.targets().targetKcal()).isEqualTo(1434);
    assertThat(vo.targets().dietTag()).isEqualTo("休息日 · 温和控卡");
  }

  /** 执行温和减脂方案的周一：上肢力量训练日，目标 1594 kcal，四餐预算合计等于目标. */
  @Test
  void getToday_gentleCutMonday_returnsTrainingDayTargets() {
    givenGentleCutStartedToday();
    when(dailyCheckInRepository.findByUserIdAndDate(USER_ID, TODAY)).thenReturn(Optional.empty());

    TodayVo vo = service.getToday(USER_ID);

    assertThat(vo.plan().currentWeek()).isEqualTo(1);
    assertThat(vo.targets().scheduledWorkout().type()).isEqualTo(WorkoutType.UPPER);
    assertThat(vo.targets().targetKcal()).isEqualTo(1594);
    assertThat(vo.targets().proteinG()).isEqualTo(101);
    assertThat(vo.targets().mealBudgets())
        .extracting(MealBudgetVo::energyKcal)
        .containsExactly(446, 590, 399, 159);
  }

  /** 生理期打卡：保存当天状态，缺口回调到 100 kcal，建议训练改为拉伸. */
  @Test
  void updateStatus_period_savesCheckInAndEasesTargets() {
    givenGentleCutStartedToday();
    when(dailyCheckInRepository.findByUserIdAndDate(USER_ID, TODAY)).thenReturn(Optional.empty());
    when(dailyCheckInRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    UpdateTodayStatusCmd cmd =
        UpdateTodayStatusCmd.builder().readiness(Readiness.PERIOD).workoutDone(false).build();

    TodayVo vo = service.updateStatus(USER_ID, cmd);

    ArgumentCaptor<DailyCheckIn> captor = ArgumentCaptor.forClass(DailyCheckIn.class);
    verify(dailyCheckInRepository).save(captor.capture());
    assertThat(captor.getValue().getDate()).isEqualTo(TODAY);
    assertThat(captor.getValue().getReadiness()).isEqualTo(Readiness.PERIOD);
    assertThat(vo.readinessLabel()).isEqualTo("生理期护养");
    assertThat(vo.targets().dayDeficitKcal()).isEqualTo(100);
    assertThat(vo.targets().targetKcal()).isEqualTo(1744);
    assertThat(vo.targets().recommendedWorkout().type()).isEqualTo(WorkoutType.STRETCH);
  }

  /** 饮水打卡：整体覆盖当天饮水量，并返回档案给出的饮水目标；身体状态保持不变. */
  @Test
  void recordWater_validAmount_savesAndReturnsTarget() {
    givenGentleCutStartedToday();
    when(dailyCheckInRepository.findByUserIdAndDate(USER_ID, TODAY)).thenReturn(Optional.empty());
    when(dailyCheckInRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    TodayVo vo = service.recordWater(USER_ID, UpdateWaterCmd.builder().waterMl(750).build());

    assertThat(vo.waterMl()).isEqualTo(750);
    assertThat(vo.waterTargetMl())
        .isEqualTo(PlanTestFixtures.linWan().metrics().targetWaterMl())
        .isPositive();
    assertThat(vo.readiness()).isEqualTo(Readiness.NORMAL);
  }

  /** 记录昨晚睡眠：记在今天的打卡上，按 0.1 小时取整后返回，已记录的饮水保持不变. */
  @Test
  void recordSleep_validHours_savesRoundedAndKeepsWater() {
    givenGentleCutStartedToday();
    DailyCheckIn checkIn = DailyCheckIn.defaultFor(USER_ID, TODAY);
    checkIn.recordWater(1000);
    when(dailyCheckInRepository.findByUserIdAndDate(USER_ID, TODAY))
        .thenReturn(Optional.of(checkIn));
    when(dailyCheckInRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    TodayVo vo =
        service.recordSleep(
            USER_ID, UpdateSleepCmd.builder().sleepHours(new BigDecimal("7.25")).build());

    assertThat(vo.sleepHours()).isEqualByComparingTo("7.3");
    assertThat(vo.waterMl()).isEqualTo(1000);
  }

  /** 用户今天启用了温和减脂方案. */
  private void givenGentleCutStartedToday() {
    UserPlan plan = UserPlan.start(USER_ID, PlanSelection.of(PlanTestFixtures.gentleCut()), TODAY);
    when(userPlanRepository.findByUserId(USER_ID)).thenReturn(Optional.of(plan));
  }
}
