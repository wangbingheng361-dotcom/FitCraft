package com.fitcraft.application.report;

import com.fitcraft.application.nutrition.DietDayAppService;
import com.fitcraft.application.nutrition.DietDayState;
import com.fitcraft.application.plan.PlannedWeek;
import com.fitcraft.application.plan.WeekMenuQueryService;
import com.fitcraft.domain.body.BodyMetrics;
import com.fitcraft.domain.body.WeightRecord;
import com.fitcraft.domain.body.WeightRecordRepository;
import com.fitcraft.domain.nutrition.DietWeek;
import com.fitcraft.domain.plan.DailyCheckIn;
import com.fitcraft.domain.plan.DailyCheckInRepository;
import com.fitcraft.domain.plan.PlanErrorCode;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.fitcraft.domain.report.BodyReport;
import com.fitcraft.domain.report.BodyReportCalculator;
import com.fitcraft.domain.report.BodyReportInput;
import com.fitcraft.domain.report.CheckInStreak;
import com.fitcraft.domain.report.DayProgress;
import com.fitcraft.domain.shared.BusinessException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 阶段身体报告查询：汇总本周的饮食评估、训练与睡眠饮水打卡，以及本周期的体重记录，交给领域层评分.
 *
 * <p>统计区间是本周一到今天，方案晚于周一开始时从方案开始日算起；体重变化从方案开始前最后一次记录（没有则为开始后第一次）算到最新一次.
 *
 * @author wbh.
 * @since 2026/12/17 17:45:05.
 */
@Service
@RequiredArgsConstructor
public class BodyReportQueryService {

  /** 推荐餐单与方案设置. */
  private final WeekMenuQueryService weekMenuQueryService;

  /** 本周每天的饮食评估. */
  private final DietDayAppService dietDayAppService;

  /** 用户方案仓储，取方案名称与开始日期. */
  private final UserPlanRepository userPlanRepository;

  /** 每日打卡仓储. */
  private final DailyCheckInRepository dailyCheckInRepository;

  /** 体重记录仓储. */
  private final WeightRecordRepository weightRecordRepository;

  /** 身体报告领域服务. */
  private final BodyReportCalculator bodyReportCalculator;

  /** 身体报告对象转换. */
  private final BodyReportAssembler bodyReportAssembler;

  /** 业务时钟，用于确定“今天”与“本周”. */
  private final Clock clock;

  /**
   * 生成当前用户的阶段身体报告.
   *
   * @param userId 当前用户 id.
   * @return 身体报告.
   * @throws BusinessException 未建档（3001）或没有执行中的方案（6003）时.
   */
  public BodyReportVo getReport(Long userId) {
    LocalDate today = LocalDate.now(clock);
    PlannedWeek planned = weekMenuQueryService.loadPlannedWeek(userId);
    UserPlan plan =
        userPlanRepository
            .findByUserId(userId)
            .filter(UserPlan::isActive)
            .orElseThrow(() -> new BusinessException(PlanErrorCode.NO_ACTIVE_PLAN));
    ReportPeriod period = periodOf(plan, today);
    LocalDate lookback = today.minusDays(CheckInStreak.MAX_DAYS);
    Map<LocalDate, DailyCheckIn> checkIns =
        dailyCheckInRepository.findByUserIdBetween(userId, lookback, today).stream()
            .collect(Collectors.toMap(DailyCheckIn::getDate, Function.identity()));
    List<DayProgress> days =
        dietDayAppService.weekStates(userId, planned, checkIns, today).stream()
            .filter(state -> period.contains(state.date()))
            .map(state -> progressOf(state, Optional.ofNullable(checkIns.get(state.date()))))
            .toList();
    BodyMetrics metrics = planned.body().metrics();
    BodyReport report =
        bodyReportCalculator.generate(
            new BodyReportInput(
                planned.settings().goal(),
                metrics.bmiLevel(),
                metrics.targetWaterMl(),
                today,
                days,
                periodWeights(userId, plan.getStartDate(), today)));
    List<LocalDate> recorded =
        Stream.concat(
                checkIns.keySet().stream(),
                weightRecordRepository.findByUserIdBetween(userId, lookback, today).stream()
                    .map(WeightRecord::getDate))
            .toList();
    return bodyReportAssembler.toVo(
        report, planned.body(), plan, period, CheckInStreak.count(recorded, today));
  }

  /**
   * 统计区间：本周一到今天，方案晚于周一开始时从方案开始日算起.
   *
   * @param plan 当前方案.
   * @param today 今天.
   * @return 统计区间.
   */
  private static ReportPeriod periodOf(UserPlan plan, LocalDate today) {
    LocalDate monday = DietWeek.containing(today).monday();
    LocalDate start = plan.getStartDate();
    LocalDate from = start.isAfter(monday) && !start.isAfter(today) ? start : monday;
    return new ReportPeriod(from, today);
  }

  /**
   * 本周期的体重记录：方案开始当天及之前的最后一条，加上之后到今天的记录.
   *
   * @param userId 用户 id.
   * @param planStart 方案开始日期.
   * @param today 今天.
   * @return 按日期升序的记录.
   */
  private List<WeightRecord> periodWeights(Long userId, LocalDate planStart, LocalDate today) {
    List<WeightRecord> weights = new ArrayList<>();
    weightRecordRepository.findLatestOnOrBefore(userId, planStart).ifPresent(weights::add);
    if (planStart.isBefore(today)) {
      weights.addAll(
          weightRecordRepository.findByUserIdBetween(userId, planStart.plusDays(1), today));
    }
    return weights;
  }

  /**
   * 汇总单日执行情况.
   *
   * @param state 当天的目标、餐单与饮食评估.
   * @param checkIn 当天的打卡；没有打卡时训练未完成、未记录饮水与睡眠.
   * @return 单日执行情况.
   */
  private static DayProgress progressOf(DietDayState state, Optional<DailyCheckIn> checkIn) {
    return new DayProgress(
        state.date(),
        state.evaluation().score(),
        state.evaluation().totals().macros().proteinG(),
        state.targets().proteinG(),
        state.targets().trainingDay(),
        checkIn.map(DailyCheckIn::isWorkoutDone).orElse(false),
        checkIn.map(DailyCheckIn::getWaterMl).orElse(0),
        checkIn.map(DailyCheckIn::getSleepHours).orElse(null));
  }
}
