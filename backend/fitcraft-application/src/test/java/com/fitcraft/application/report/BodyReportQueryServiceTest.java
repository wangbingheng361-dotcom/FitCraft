package com.fitcraft.application.report;

import static com.fitcraft.application.plan.PlanTestFixtures.USER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fitcraft.application.body.BodyAssemblerImpl;
import com.fitcraft.application.nutrition.DietAssemblerImpl;
import com.fitcraft.application.nutrition.DietDayAppService;
import com.fitcraft.application.nutrition.DietTestFixtures;
import com.fitcraft.application.plan.PlanAssemblerImpl;
import com.fitcraft.application.plan.PlanTestFixtures;
import com.fitcraft.application.plan.WeekMenuQueryService;
import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.WeightRecord;
import com.fitcraft.domain.body.WeightRecordRepository;
import com.fitcraft.domain.nutrition.DietDayRepository;
import com.fitcraft.domain.nutrition.DietEvaluator;
import com.fitcraft.domain.nutrition.DietFixCalculator;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.MealInspirationRepository;
import com.fitcraft.domain.plan.DailyCheckIn;
import com.fitcraft.domain.plan.DailyCheckInRepository;
import com.fitcraft.domain.plan.DayTargetCalculator;
import com.fitcraft.domain.plan.PlanErrorCode;
import com.fitcraft.domain.plan.PlanSelection;
import com.fitcraft.domain.plan.Readiness;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.fitcraft.domain.report.BodyReportCalculator;
import com.fitcraft.domain.report.ReportDimension;
import com.fitcraft.domain.shared.BusinessException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 身体报告查询测试：时钟固定在周三 2026-12-16，林晚执行温和减脂方案（周一上肢、周二有氧、周三休息）.
 *
 * @author wbh.
 * @since 2026/12/17 17:47:22.
 */
@ExtendWith(MockitoExtension.class)
class BodyReportQueryServiceTest {

  /** 本周一. */
  private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

  /** 今天：本周三. */
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

  /** 业务时钟. */
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-16T01:00:00Z"), ZoneId.of("Asia/Shanghai"));

  /** 周餐单用例. */
  @Mock private WeekMenuQueryService weekMenuQueryService;

  /** 用户方案仓储. */
  @Mock private UserPlanRepository userPlanRepository;

  /** 每日打卡仓储. */
  @Mock private DailyCheckInRepository dailyCheckInRepository;

  /** 饮食记录仓储. */
  @Mock private DietDayRepository dietDayRepository;

  /** 体重记录仓储. */
  @Mock private WeightRecordRepository weightRecordRepository;

  /** 被测服务. */
  private BodyReportQueryService service;

  /** 组装被测服务：真实的饮食评估、报告计算与 MapStruct 生成的转换器. */
  @BeforeEach
  void setUp() {
    DietDayAppService dietDayAppService =
        new DietDayAppService(
            weekMenuQueryService,
            dailyCheckInRepository,
            dietDayRepository,
            mock(FoodRepository.class),
            mock(MealInspirationRepository.class),
            new DayTargetCalculator(),
            new DietEvaluator(),
            new DietFixCalculator(),
            new DietAssemblerImpl(new PlanAssemblerImpl()),
            CLOCK);
    service =
        new BodyReportQueryService(
            weekMenuQueryService,
            dietDayAppService,
            userPlanRepository,
            dailyCheckInRepository,
            weightRecordRepository,
            new BodyReportCalculator(),
            new BodyReportAssemblerImpl(new BodyAssemblerImpl()),
            CLOCK);
  }

  /** 周三查看：统计周一到今天，周一练完、周二漏练、周三休息，体重从方案开始前最后一次记录算起. */
  @Test
  void getReport_midWeek_countsMondayToToday() {
    givenPlanStartedOn(LocalDate.of(2026, 11, 30));
    DailyCheckIn monday = DailyCheckIn.defaultFor(USER_ID, MONDAY);
    monday.update(Readiness.NORMAL, true);
    monday.recordWater(1500);
    monday.recordSleep(new BigDecimal("7.5"));
    when(dailyCheckInRepository.findByUserIdBetween(USER_ID, TODAY.minusDays(90), TODAY))
        .thenReturn(List.of(monday));
    when(weightRecordRepository.findLatestOnOrBefore(USER_ID, LocalDate.of(2026, 11, 30)))
        .thenReturn(Optional.of(record(LocalDate.of(2026, 11, 28), "63.8")));
    when(weightRecordRepository.findByUserIdBetween(USER_ID, LocalDate.of(2026, 12, 1), TODAY))
        .thenReturn(List.of(record(LocalDate.of(2026, 12, 15), "61.2")));
    when(weightRecordRepository.findByUserIdBetween(USER_ID, TODAY.minusDays(90), TODAY))
        .thenReturn(List.of(record(LocalDate.of(2026, 12, 15), "61.2")));

    BodyReportVo report = service.getReport(USER_ID);

    assertThat(report.statsFrom()).isEqualTo(MONDAY);
    assertThat(report.statsTo()).isEqualTo(TODAY);
    assertThat(report.workoutDone()).isEqualTo(1);
    assertThat(report.workoutDue()).isEqualTo(2);
    assertThat(score(report, ReportDimension.WORKOUT)).isEqualTo(55);
    assertThat(report.weightChangeKg()).isEqualByComparingTo("-2.6");
    assertThat(report.avgSleepHours()).isEqualByComparingTo("7.5");
    assertThat(report.avgWaterMl()).isEqualTo(1500);
    assertThat(report.streakDays()).isEqualTo(2);
    assertThat(report.planName()).isEqualTo(PlanTestFixtures.gentleCut().getName());
    assertThat(report.metrics().targetWaterMl()).isPositive();
    assertThat(report.prescriptions()).hasSize(3);
  }

  /** 方案周二才开始：周一不计入统计，周二漏练计入应练. */
  @Test
  void getReport_planStartedTuesday_statsFromPlanStart() {
    LocalDate tuesday = MONDAY.plusDays(1);
    givenPlanStartedOn(tuesday);
    when(dailyCheckInRepository.findByUserIdBetween(USER_ID, TODAY.minusDays(90), TODAY))
        .thenReturn(List.of());
    when(weightRecordRepository.findLatestOnOrBefore(USER_ID, tuesday))
        .thenReturn(Optional.empty());
    when(weightRecordRepository.findByUserIdBetween(any(), any(), any())).thenReturn(List.of());

    BodyReportVo report = service.getReport(USER_ID);

    assertThat(report.statsFrom()).isEqualTo(tuesday);
    assertThat(report.workoutDue()).isEqualTo(1);
    assertThat(report.weightChangeKg()).isNull();
    assertThat(report.streakDays()).isZero();
  }

  /** 没有执行中的方案时返回 6003. */
  @Test
  void getReport_noActivePlan_throwsNoActivePlan() {
    when(weekMenuQueryService.loadPlannedWeek(USER_ID))
        .thenThrow(new BusinessException(PlanErrorCode.NO_ACTIVE_PLAN));

    assertThatThrownBy(() -> service.getReport(USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting(e -> ((BusinessException) e).getErrorCode())
        .isEqualTo(PlanErrorCode.NO_ACTIVE_PLAN);
  }

  /**
   * 林晚在某天开始执行温和减脂方案，本周都没有调整过餐单.
   *
   * @param startDate 方案开始日期.
   */
  private void givenPlanStartedOn(LocalDate startDate) {
    when(weekMenuQueryService.loadPlannedWeek(USER_ID))
        .thenReturn(DietTestFixtures.linWanPlannedWeek());
    UserPlan plan =
        UserPlan.start(USER_ID, PlanSelection.of(PlanTestFixtures.gentleCut()), startDate);
    when(userPlanRepository.findByUserId(USER_ID)).thenReturn(Optional.of(plan));
    when(dietDayRepository.findByUserIdBetween(USER_ID, MONDAY, MONDAY.plusDays(6)))
        .thenReturn(List.of());
  }

  /**
   * 取某个维度的得分.
   *
   * @param report 报告.
   * @param dimension 维度.
   * @return 得分.
   */
  private static int score(BodyReportVo report, ReportDimension dimension) {
    return report.scores().stream()
        .filter(score -> score.dimension() == dimension)
        .findFirst()
        .orElseThrow()
        .score();
  }

  /**
   * 构造只有体重的记录.
   *
   * @param date 日期.
   * @param weightKg 体重.
   * @return 记录.
   */
  private static WeightRecord record(LocalDate date, String weightKg) {
    return WeightRecord.builder()
        .userId(USER_ID)
        .date(date)
        .measurement(new BodyMeasurement(new BigDecimal(weightKg), null, null, null))
        .build();
  }
}
