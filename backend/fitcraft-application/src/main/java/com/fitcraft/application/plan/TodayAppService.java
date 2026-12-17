package com.fitcraft.application.plan;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.plan.DailyCheckIn;
import com.fitcraft.domain.plan.DailyCheckInRepository;
import com.fitcraft.domain.plan.DayTargetCalculator;
import com.fitcraft.domain.plan.DayTargets;
import com.fitcraft.domain.plan.PlanSettings;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.fitcraft.domain.shared.BusinessException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 今日用例：查看当日练与吃目标，更新当日身体状态与训练打卡.
 *
 * <p>尚未启用方案时按默认参数计算目标，今日页仍可展示热量预算.
 *
 * @author wbh.
 * @since 2026/12/16 23:22:50.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TodayAppService {

  /** 身体档案用例，提供身体状况. */
  private final BodyProfileAppService bodyProfileAppService;

  /** 用户方案仓储. */
  private final UserPlanRepository userPlanRepository;

  /** 每日打卡仓储. */
  private final DailyCheckInRepository dailyCheckInRepository;

  /** 每日目标计算领域服务. */
  private final DayTargetCalculator dayTargetCalculator;

  /** 方案对象转换. */
  private final PlanAssembler planAssembler;

  /** 系统时钟，用于取得今天的日期. */
  private final Clock clock;

  /**
   * 查看今日目标与状态.
   *
   * @param userId 当前用户 id.
   * @return 今日视图.
   * @throws BusinessException 用户尚未建档时，错误码为 PROFILE_NOT_FOUND.
   */
  public TodayVo getToday(Long userId) {
    BodySnapshot body = bodyProfileAppService.loadSnapshot(userId);
    return toTodayVo(body, loadCheckIn(userId, LocalDate.now(clock)));
  }

  /**
   * 更新今日身体状态与训练打卡，并返回重新计算的今日目标.
   *
   * @param userId 当前用户 id.
   * @param cmd 今日状态入参.
   * @return 今日视图.
   * @throws BusinessException 用户尚未建档时，错误码为 PROFILE_NOT_FOUND.
   */
  @Transactional(rollbackFor = Exception.class)
  public TodayVo updateStatus(Long userId, UpdateTodayStatusCmd cmd) {
    BodySnapshot body = bodyProfileAppService.loadSnapshot(userId);
    DailyCheckIn checkIn = loadCheckIn(userId, LocalDate.now(clock));
    checkIn.update(cmd.getReadiness(), cmd.getWorkoutDone());
    DailyCheckIn saved = dailyCheckInRepository.save(checkIn);
    log.info(
        "更新今日状态, userId={}, readiness={}, workoutDone={}",
        userId,
        saved.getReadiness(),
        saved.isWorkoutDone());
    return toTodayVo(body, saved);
  }

  /**
   * 记录今日饮水量（整体覆盖），返回刷新后的今日视图.
   *
   * @param userId 当前用户 id.
   * @param cmd 当日饮水量.
   * @return 今日视图.
   */
  @Transactional(rollbackFor = Exception.class)
  public TodayVo recordWater(Long userId, UpdateWaterCmd cmd) {
    BodySnapshot body = bodyProfileAppService.loadSnapshot(userId);
    DailyCheckIn checkIn = loadCheckIn(userId, LocalDate.now(clock));
    checkIn.recordWater(cmd.getWaterMl());
    DailyCheckIn saved = dailyCheckInRepository.save(checkIn);
    log.info("记录今日饮水, userId={}, waterMl={}", userId, saved.getWaterMl());
    return toTodayVo(body, saved);
  }

  /**
   * 记录昨晚睡眠时长（整体覆盖），记在今天的打卡上.
   *
   * @param userId 当前用户 id.
   * @param cmd 睡眠时长.
   * @return 刷新后的今日视图.
   * @throws BusinessException 未建档（3001）或睡眠不在 0~16 小时之间（6005）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public TodayVo recordSleep(Long userId, UpdateSleepCmd cmd) {
    BodySnapshot body = bodyProfileAppService.loadSnapshot(userId);
    DailyCheckIn checkIn = loadCheckIn(userId, LocalDate.now(clock));
    checkIn.recordSleep(cmd.getSleepHours());
    DailyCheckIn saved = dailyCheckInRepository.save(checkIn);
    log.info("记录昨晚睡眠, userId={}, sleepHours={}", userId, saved.getSleepHours());
    return toTodayVo(body, saved);
  }

  /**
   * 读取当天的打卡，尚未打卡时取默认状态.
   *
   * @param userId 用户 id.
   * @param today 今天的日期.
   * @return 当天打卡.
   */
  private DailyCheckIn loadCheckIn(Long userId, LocalDate today) {
    return dailyCheckInRepository
        .findByUserIdAndDate(userId, today)
        .orElseGet(() -> DailyCheckIn.defaultFor(userId, today));
  }

  /**
   * 按执行中的方案（没有时用默认参数）计算当日目标并组装视图.
   *
   * @param body 身体状况.
   * @param checkIn 当天打卡.
   * @return 今日视图.
   */
  private TodayVo toTodayVo(BodySnapshot body, DailyCheckIn checkIn) {
    Optional<UserPlan> plan =
        userPlanRepository.findByUserId(checkIn.getUserId()).filter(UserPlan::isActive);
    PlanSettings settings = plan.map(UserPlan::getSettings).orElseGet(PlanSettings::withoutPlan);
    DayTargets targets = dayTargetCalculator.calculate(body, settings, checkIn.toCondition());
    TodayPlanVo planVo =
        plan.map(found -> planAssembler.toTodayPlanVo(found, found.weekOn(checkIn.getDate())))
            .orElse(null);
    return planAssembler.toTodayVo(checkIn, planVo, targets, body.metrics().targetWaterMl());
  }
}
