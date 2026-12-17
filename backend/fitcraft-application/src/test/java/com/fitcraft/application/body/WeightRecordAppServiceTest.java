package com.fitcraft.application.body;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitcraft.domain.body.ActivityLevel;
import com.fitcraft.domain.body.BodyErrorCode;
import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.BodyProfileRepository;
import com.fitcraft.domain.body.FitnessCondition;
import com.fitcraft.domain.body.Gender;
import com.fitcraft.domain.body.PersonalInfo;
import com.fitcraft.domain.body.WeightRecord;
import com.fitcraft.domain.body.WeightRecordRepository;
import com.fitcraft.domain.shared.BusinessException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 体重记录用例测试：时钟固定在 2026-12-17，档案为林晚（建档 63.8kg、体脂 29.1%、目标 55kg）.
 *
 * @author wbh.
 * @since 2026/12/17 17:47:22.
 */
@ExtendWith(MockitoExtension.class)
class WeightRecordAppServiceTest {

  /** 当前用户 id. */
  private static final Long USER_ID = 7L;

  /** 今天. */
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);

  /** 业务时钟. */
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-17T01:00:00Z"), ZoneId.of("Asia/Shanghai"));

  /** 身体档案仓储. */
  @Mock private BodyProfileRepository bodyProfileRepository;

  /** 体重记录仓储. */
  @Mock private WeightRecordRepository weightRecordRepository;

  /** 被测服务. */
  private WeightRecordAppService service;

  /** 林晚的档案. */
  private BodyProfile profile;

  /** 组装被测服务与档案. */
  @BeforeEach
  void setUp() {
    service =
        new WeightRecordAppService(
            bodyProfileRepository, weightRecordRepository, new BodyAssemblerImpl(), CLOCK);
    profile =
        BodyProfile.create(
            USER_ID,
            new PersonalInfo(Gender.FEMALE, 1999, new BigDecimal("164")),
            new BodyMeasurement(
                new BigDecimal("63.8"), new BigDecimal("29.1"), new BigDecimal("76"), null),
            new BigDecimal("55"),
            new FitnessCondition(ActivityLevel.LIGHT, Set.of()));
  }

  /** 今天第一次记录：新增记录并同步到档案，没填的体脂率沿用档案原值，返回刷新后的趋势. */
  @Test
  void recordWeight_today_savesAndSyncsProfile() {
    givenProfile();
    when(weightRecordRepository.findByUserIdAndDate(USER_ID, TODAY)).thenReturn(Optional.empty());
    when(weightRecordRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(weightRecordRepository.findLatestOnOrBefore(USER_ID, TODAY))
        .thenReturn(Optional.of(record(TODAY, "61.2")));
    when(weightRecordRepository.findByUserIdBetween(USER_ID, TODAY.minusDays(89), TODAY))
        .thenReturn(List.of(record(LocalDate.of(2026, 11, 22), "63.8"), record(TODAY, "61.2")));

    WeightTrendVo trend = service.recordWeight(USER_ID, cmd(null, "61.2"));

    verify(bodyProfileRepository).save(profile);
    assertThat(profile.getMeasurement().bodyFatPct()).isEqualByComparingTo("29.1");
    assertThat(trend.currentWeightKg()).isEqualByComparingTo("61.2");
    assertThat(trend.changeKg()).isEqualByComparingTo("-2.6");
    assertThat(trend.remainingKg()).isEqualByComparingTo("6.2");
    assertThat(trend.earliestRecordDate()).isEqualTo(LocalDate.of(2026, 10, 18));
    assertThat(trend.records()).extracting(WeightRecordVo::weightKg).hasSize(2);
  }

  /** 同一天再次记录：覆盖原记录（保留主键），这次没填的体脂率不再保留. */
  @Test
  void recordWeight_sameDay_overwritesExisting() {
    givenProfile();
    WeightRecord existing =
        WeightRecord.builder()
            .id(3L)
            .userId(USER_ID)
            .date(TODAY)
            .measurement(
                new BodyMeasurement(new BigDecimal("61.5"), new BigDecimal("27.6"), null, null))
            .build();
    when(weightRecordRepository.findByUserIdAndDate(USER_ID, TODAY))
        .thenReturn(Optional.of(existing));
    when(weightRecordRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(weightRecordRepository.findLatestOnOrBefore(USER_ID, TODAY))
        .thenReturn(Optional.of(existing));

    service.recordWeight(USER_ID, cmd(TODAY, "61.2"));

    ArgumentCaptor<WeightRecord> captor = ArgumentCaptor.forClass(WeightRecord.class);
    verify(weightRecordRepository).save(captor.capture());
    assertThat(captor.getValue().getId()).isEqualTo(3L);
    assertThat(captor.getValue().getMeasurement().weightKg()).isEqualByComparingTo("61.2");
    assertThat(captor.getValue().getMeasurement().bodyFatPct()).isNull();
  }

  /** 补记比最新记录更早的日子：只保存记录，不改档案的当前体重. */
  @Test
  void recordWeight_backfillBeforeLatest_keepsProfile() {
    givenProfile();
    LocalDate earlier = LocalDate.of(2026, 12, 10);
    when(weightRecordRepository.findByUserIdAndDate(USER_ID, earlier)).thenReturn(Optional.empty());
    when(weightRecordRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(weightRecordRepository.findLatestOnOrBefore(USER_ID, TODAY))
        .thenReturn(Optional.of(record(LocalDate.of(2026, 12, 15), "62.0")));

    service.recordWeight(USER_ID, cmd(earlier, "62.5"));

    verify(bodyProfileRepository, never()).save(any());
    assertThat(profile.getMeasurement().weightKg()).isEqualByComparingTo("63.8");
  }

  /** 不能记录明天：返回 3004，不保存. */
  @Test
  void recordWeight_futureDate_throwsAndSavesNothing() {
    givenProfile();
    LocalDate tomorrow = TODAY.plusDays(1);
    when(weightRecordRepository.findByUserIdAndDate(USER_ID, tomorrow))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.recordWeight(USER_ID, cmd(tomorrow, "61.2")))
        .isInstanceOf(BusinessException.class)
        .extracting(e -> ((BusinessException) e).getErrorCode())
        .isEqualTo(BodyErrorCode.RECORD_DATE_OUT_OF_RANGE);
    verify(weightRecordRepository, never()).save(any());
  }

  /** 未建档时记录体重返回 3001. */
  @Test
  void recordWeight_noProfile_throwsProfileNotFound() {
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.recordWeight(USER_ID, cmd(null, "61.2")))
        .isInstanceOf(BusinessException.class)
        .extracting(e -> ((BusinessException) e).getErrorCode())
        .isEqualTo(BodyErrorCode.PROFILE_NOT_FOUND);
  }

  /** 已建档. */
  private void givenProfile() {
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.of(profile));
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

  /**
   * 构造只填体重的记录入参.
   *
   * @param date 日期，null 表示今天.
   * @param weightKg 体重.
   * @return 入参.
   */
  private static RecordWeightCmd cmd(LocalDate date, String weightKg) {
    return RecordWeightCmd.builder().date(date).weightKg(new BigDecimal(weightKg)).build();
  }
}
