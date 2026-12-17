package com.fitcraft.application.body;

import com.fitcraft.domain.body.BodyErrorCode;
import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.BodyProfileRepository;
import com.fitcraft.domain.body.WeightRecord;
import com.fitcraft.domain.body.WeightRecordRepository;
import com.fitcraft.domain.shared.BusinessException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 体重记录用例：按日期记录体重并与身体档案的当前测量保持一致，以及查看体重趋势.
 *
 * @author wbh.
 * @since 2026/12/17 17:44:16.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WeightRecordAppService {

  /** 趋势图展示最近多少天的记录. */
  static final int TREND_DAYS = 90;

  /** 身体档案仓储. */
  private final BodyProfileRepository bodyProfileRepository;

  /** 体重记录仓储. */
  private final WeightRecordRepository weightRecordRepository;

  /** 身体档案对象转换. */
  private final BodyAssembler bodyAssembler;

  /** 业务时钟，用于确定“今天”. */
  private final Clock clock;

  /**
   * 查看体重趋势.
   *
   * @param userId 当前用户 id.
   * @return 体重趋势.
   * @throws BusinessException 未建档时，错误码为 PROFILE_NOT_FOUND.
   */
  public WeightTrendVo getTrend(Long userId) {
    return toTrendVo(loadProfile(userId), LocalDate.now(clock));
  }

  /**
   * 记录某一天的体重：同一天整体覆盖；这一天是最新的记录时同步到身体档案.
   *
   * @param userId 当前用户 id.
   * @param cmd 记录日期与测量值.
   * @return 刷新后的体重趋势.
   * @throws BusinessException 未建档（3001）、测量值超出范围（3002）或日期不在今天及之前 60 天内（3004）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public WeightTrendVo recordWeight(Long userId, RecordWeightCmd cmd) {
    LocalDate today = LocalDate.now(clock);
    LocalDate date = cmd.getDate() == null ? today : cmd.getDate();
    BodyProfile profile = loadProfile(userId);
    WeightRecord saved = upsert(userId, date, today, bodyAssembler.toMeasurement(cmd));
    boolean latest =
        weightRecordRepository
            .findLatestOnOrBefore(userId, today)
            .map(found -> !saved.getDate().isBefore(found.getDate()))
            .orElse(true);
    if (latest) {
      profile.recordMeasurement(saved.getMeasurement());
      bodyProfileRepository.save(profile);
    }
    log.info("记录体重, userId={}, date={}, syncedProfile={}", userId, date, latest);
    return toTrendVo(profile, today);
  }

  /**
   * 建档或在档案里改了体重、体脂率、腰围时，把档案的测量记为今天的体重记录.
   *
   * @param userId 当前用户 id.
   * @param measurement 档案保存后的测量值.
   */
  @Transactional(rollbackFor = Exception.class)
  public void recordFromProfile(Long userId, BodyMeasurement measurement) {
    LocalDate today = LocalDate.now(clock);
    upsert(userId, today, today, measurement);
  }

  /**
   * 新建或覆盖某一天的记录并保存.
   *
   * @param userId 用户 id.
   * @param date 记录日期.
   * @param today 今天.
   * @param measurement 测量值.
   * @return 保存后的记录.
   */
  private WeightRecord upsert(
      Long userId, LocalDate date, LocalDate today, BodyMeasurement measurement) {
    WeightRecord record =
        weightRecordRepository
            .findByUserIdAndDate(userId, date)
            .map(found -> {
              found.overwrite(measurement, today);
              return found;
            })
            .orElseGet(() -> WeightRecord.record(userId, date, today, measurement));
    return weightRecordRepository.save(record);
  }

  /**
   * 组装体重趋势视图.
   *
   * @param profile 身体档案.
   * @param today 今天.
   * @return 体重趋势.
   */
  private WeightTrendVo toTrendVo(BodyProfile profile, LocalDate today) {
    List<WeightRecord> records =
        weightRecordRepository.findByUserIdBetween(
            profile.getUserId(), today.minusDays(TREND_DAYS - 1L), today);
    return new WeightTrendVo(
        today,
        today.minusDays(WeightRecord.BACKFILL_DAYS),
        profile.getStartWeightKg(),
        profile.getMeasurement().weightKg(),
        profile.getTargetWeightKg(),
        profile.weightChangeKg(),
        profile.remainingToTargetKg(),
        bodyAssembler.toRecordVos(records));
  }

  /**
   * 读取身体档案.
   *
   * @param userId 用户 id.
   * @return 档案.
   * @throws BusinessException 未建档时，错误码为 PROFILE_NOT_FOUND.
   */
  private BodyProfile loadProfile(Long userId) {
    return bodyProfileRepository
        .findByUserId(userId)
        .orElseThrow(() -> new BusinessException(BodyErrorCode.PROFILE_NOT_FOUND));
  }
}
