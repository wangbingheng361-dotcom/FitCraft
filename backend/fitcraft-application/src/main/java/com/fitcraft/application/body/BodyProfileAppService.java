package com.fitcraft.application.body;

import com.fitcraft.domain.body.BodyErrorCode;
import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.BodyProfileRepository;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.body.FitnessCondition;
import com.fitcraft.domain.body.Injury;
import com.fitcraft.domain.body.MetabolismCalculator;
import com.fitcraft.domain.body.PersonalInfo;
import com.fitcraft.domain.shared.BusinessException;
import java.time.Clock;
import java.time.Year;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 身体档案用例：查看、建档/修改档案，计算基础代谢指标，并向方案等下游用例提供身体状况.
 *
 * @author wbh.
 * @since 2026/12/15 05:38:52.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BodyProfileAppService {

  /** 身体档案仓储. */
  private final BodyProfileRepository bodyProfileRepository;

  /** 基础代谢计算领域服务. */
  private final MetabolismCalculator metabolismCalculator;

  /** 档案对象转换. */
  private final BodyAssembler bodyAssembler;

  /** 体重记录用例，档案的测量变化时同步今天的记录. */
  private final WeightRecordAppService weightRecordAppService;

  /** 系统时钟，用于推算年龄. */
  private final Clock clock;

  /**
   * 查看当前用户的身体档案.
   *
   * @param userId 当前用户 id.
   * @return 档案视图.
   * @throws BusinessException 用户尚未建档时，错误码为 PROFILE_NOT_FOUND.
   */
  public BodyProfileVo getProfile(Long userId) {
    return bodyAssembler.toVo(loadProfile(userId));
  }

  /**
   * 保存身体档案：未建档时新建，已建档时修改（建档体重保持不变）；建档或改了体重、体脂率、腰围时同步记为今天的体重记录.
   *
   * @param userId 当前用户 id.
   * @param cmd 档案入参.
   * @return 保存后的档案视图.
   * @throws BusinessException 年龄或身体数据超出合理范围时.
   */
  @Transactional(rollbackFor = Exception.class)
  public BodyProfileVo saveProfile(Long userId, SaveBodyProfileCmd cmd) {
    PersonalInfo info =
        PersonalInfo.of(cmd.getGender(), cmd.getBirthYear(), cmd.getHeightCm(), Year.now(clock));
    BodyMeasurement measurement = bodyAssembler.toMeasurement(cmd);
    FitnessCondition condition = bodyAssembler.toCondition(cmd);
    Optional<BodyProfile> existing = bodyProfileRepository.findByUserId(userId);
    boolean measurementChanged =
        existing.map(found -> !found.getMeasurement().sameTrackedValues(measurement)).orElse(true);
    BodyProfile profile =
        existing.orElseGet(() ->
            BodyProfile.create(userId, info, measurement, cmd.getTargetWeightKg(), condition));
    existing.ifPresent(
        found -> found.update(info, measurement, cmd.getTargetWeightKg(), condition));
    BodyProfile saved = bodyProfileRepository.save(profile);
    if (measurementChanged) {
      weightRecordAppService.recordFromProfile(userId, saved.getMeasurement());
    }
    log.info(
        "保存身体档案, userId={}, created={}, measurementChanged={}",
        userId,
        existing.isEmpty(),
        measurementChanged);
    return bodyAssembler.toVo(saved);
  }

  /**
   * 计算当前用户的基础代谢指标.
   *
   * @param userId 当前用户 id.
   * @return 指标视图.
   * @throws BusinessException 用户尚未建档时，错误码为 PROFILE_NOT_FOUND.
   */
  public BodyMetricsVo getMetrics(Long userId) {
    return bodyAssembler.toVo(loadSnapshot(userId).metrics());
  }

  /**
   * 加载当前用户的身体状况（档案与按当前年份推算的代谢指标），供方案等下游用例计算目标.
   *
   * @param userId 当前用户 id.
   * @return 身体状况.
   * @throws BusinessException 用户尚未建档时，错误码为 PROFILE_NOT_FOUND.
   */
  public BodySnapshot loadSnapshot(Long userId) {
    return findSnapshot(userId)
        .orElseThrow(() -> new BusinessException(BodyErrorCode.PROFILE_NOT_FOUND));
  }

  /**
   * 按需取得身体状况，尚未建档时仍可浏览通用方案.
   *
   * @param userId 当前用户 id.
   * @return 当前档案和代谢指标，未建档时为空.
   */
  public Optional<BodySnapshot> findSnapshot(Long userId) {
    return bodyProfileRepository
        .findByUserId(userId)
        .map(profile ->
            new BodySnapshot(profile, metabolismCalculator.calculate(profile, Year.now(clock))));
  }

  /**
   * 查询当前用户勾选的伤病，供训练课按通用安全做法替换动作；尚未建档时视为没有伤病.
   *
   * @param userId 当前用户 id.
   * @return 伤病集合.
   */
  public Set<Injury> findInjuries(Long userId) {
    return bodyProfileRepository
        .findByUserId(userId)
        .map(profile -> profile.getCondition().injuries())
        .orElse(Set.of());
  }

  /**
   * 加载用户档案，不存在时抛出业务异常.
   *
   * @param userId 用户 id.
   * @return 身体档案.
   */
  private BodyProfile loadProfile(Long userId) {
    return bodyProfileRepository
        .findByUserId(userId)
        .orElseThrow(() -> new BusinessException(BodyErrorCode.PROFILE_NOT_FOUND));
  }
}
