package com.fitcraft.application.body;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitcraft.domain.body.ActivityLevel;
import com.fitcraft.domain.body.BodyErrorCode;
import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.BodyProfileRepository;
import com.fitcraft.domain.body.Gender;
import com.fitcraft.domain.body.Injury;
import com.fitcraft.domain.body.MetabolismCalculator;
import com.fitcraft.domain.shared.BusinessException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link BodyProfileAppService} 建档与指标计算测试.
 *
 * @author wbh.
 * @since 2026/12/15 05:49:37.
 */
@ExtendWith(MockitoExtension.class)
class BodyProfileAppServiceTest {

  /** 当前用户 id. */
  private static final Long USER_ID = 7L;

  /** 身体档案仓储. */
  @Mock private BodyProfileRepository bodyProfileRepository;

  /** 体重记录用例. */
  @Mock private WeightRecordAppService weightRecordAppService;

  /** 被测服务. */
  private BodyProfileAppService service;

  /** 组装被测服务：真实计算器与 MapStruct 生成的转换器，时钟固定在 2026 年. */
  @BeforeEach
  void setUp() {
    Clock clock = Clock.fixed(Instant.parse("2026-12-05T01:00:00Z"), ZoneId.of("Asia/Shanghai"));
    service =
        new BodyProfileAppService(
            bodyProfileRepository,
            new MetabolismCalculator(),
            new BodyAssemblerImpl(),
            weightRecordAppService,
            clock);
  }

  /** 未建档时新建档案，建档体重取本次体重. */
  @Test
  void saveProfile_noProfile_createsWithStartWeight() {
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
    when(bodyProfileRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    BodyProfileVo vo = service.saveProfile(USER_ID, cmd("61.2"));

    assertThat(vo.startWeightKg()).isEqualByComparingTo("61.2");
    assertThat(vo.injuries()).containsExactly(Injury.KNEE);
  }

  /** 勾选膝盖不适后保存：返回系统的通用安全调整与就医建议. */
  @Test
  void saveProfile_withKnee_returnsInjuryNotice() {
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
    when(bodyProfileRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    BodyProfileVo vo = service.saveProfile(USER_ID, cmd("61.2"));

    assertThat(vo.injuryNotice()).contains("膝盖不适", "线下就医", "康复师");
  }

  /** 已建档时修改档案，建档体重不变. */
  @Test
  void saveProfile_existingProfile_updatesKeepingStartWeight() {
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
    when(bodyProfileRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    service.saveProfile(USER_ID, cmd("63.8"));
    BodyProfile created = captureLastSaved();
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.of(created));

    BodyProfileVo vo = service.saveProfile(USER_ID, cmd("61.2"));

    assertThat(vo.weightKg()).isEqualByComparingTo("61.2");
    assertThat(vo.startWeightKg()).isEqualByComparingTo("63.8");
  }

  /** 建档时把本次测量记为今天的第一条体重记录. */
  @Test
  void saveProfile_noProfile_recordsFirstWeight() {
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
    when(bodyProfileRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    service.saveProfile(USER_ID, cmd("61.2"));

    ArgumentCaptor<BodyMeasurement> captor = ArgumentCaptor.forClass(BodyMeasurement.class);
    verify(weightRecordAppService).recordFromProfile(eq(USER_ID), captor.capture());
    assertThat(captor.getValue().weightKg()).isEqualByComparingTo("61.2");
  }

  /** 只改了伤病、体重等测量没变时不新增体重记录，避免趋势里多出一个假数据点. */
  @Test
  void saveProfile_measurementUnchanged_recordsNothing() {
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
    when(bodyProfileRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    service.saveProfile(USER_ID, cmd("61.2"));
    BodyProfile created = captureLastSaved();
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.of(created));
    SaveBodyProfileCmd injuriesOnly = cmd("61.2");
    injuriesOnly.setInjuries(Set.of());

    service.saveProfile(USER_ID, injuriesOnly);

    verify(weightRecordAppService, times(1)).recordFromProfile(eq(USER_ID), any());
  }

  /**
   * 年龄不在适用范围时拒绝保存，不落库. @Test void saveProfile_tooYoung_throwsAndSavesNothing() { SaveBodyProfileCmd
   * cmd = cmd("61.2"); cmd.setBirthYear(2015);
   *
   * <p>assertThatThrownBy(() -> service.saveProfile(USER_ID, cmd))
   * .isInstanceOf(BusinessException.class) .extracting(e -> ((BusinessException) e).getErrorCode())
   * .isEqualTo(BodyErrorCode.AGE_OUT_OF_RANGE); verify(bodyProfileRepository, never()).save(any());
   * }
   *
   * <p>/** 未建档时查询指标返回 PROFILE_NOT_FOUND.
   */
  @Test
  void getMetrics_noProfile_throwsProfileNotFound() {
    when(bodyProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getMetrics(USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting(e -> ((BusinessException) e).getErrorCode())
        .isEqualTo(BodyErrorCode.PROFILE_NOT_FOUND);
  }

  /**
   * 取出最近一次保存的档案.
   *
   * @return 最近保存的档案.
   */
  private BodyProfile captureLastSaved() {
    ArgumentCaptor<BodyProfile> captor = ArgumentCaptor.forClass(BodyProfile.class);
    verify(bodyProfileRepository).save(captor.capture());
    return captor.getValue();
  }

  /**
   * 构造原型人物林晚的档案入参.
   *
   * @param weightKg 体重字面量，单位 kg.
   * @return 档案入参.
   */
  private static SaveBodyProfileCmd cmd(String weightKg) {
    return SaveBodyProfileCmd.builder()
        .gender(Gender.FEMALE)
        .birthYear(1999)
        .heightCm(new BigDecimal("164"))
        .weightKg(new BigDecimal(weightKg))
        .waistCm(new BigDecimal("74"))
        .hipCm(new BigDecimal("95"))
        .targetWeightKg(new BigDecimal("55"))
        .activityLevel(ActivityLevel.LIGHT)
        .injuries(Set.of(Injury.KNEE))
        .build();
  }
}
