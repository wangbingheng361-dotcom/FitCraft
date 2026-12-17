package com.fitcraft.domain.body;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;

/**
 * 某一时刻的身体状况：档案与由它推算的代谢指标，供方案、饮食等下游上下文一次取用.
 *
 * @param profile 身体档案.
 * @param metrics 按当前年份推算的代谢指标.
 * @author wbh.
 * @since 2026/12/16 21:52:10.
 */
public record BodySnapshot(BodyProfile profile, BodyMetrics metrics) {

  /** 校验档案与指标必填. */
  public BodySnapshot {
    Objects.requireNonNull(profile, "profile");
    Objects.requireNonNull(metrics, "metrics");
  }

  /**
   * 返回当前体重.
   *
   * @return 体重，单位 kg.
   */
  public BigDecimal weightKg() {
    return profile.getMeasurement().weightKg();
  }

  /**
   * 返回生理性别.
   *
   * @return 性别.
   */
  public Gender gender() {
    return profile.getPersonalInfo().gender();
  }

  /**
   * 判断是否存在指定伤病.
   *
   * @param injury 伤病部位.
   * @return 存在时返回 true.
   */
  public boolean has(Injury injury) {
    return profile.getCondition().has(injury);
  }

  /**
   * 判断膝关节是否需要保护：膝盖不适或大基数（BMI ≥ 28）时不宜做跳跃类高冲击训练.
   *
   * @return 需要保护时返回 true.
   */
  public boolean hasKneeRisk() {
    return has(Injury.KNEE) || metrics.bmiLevel() == BmiLevel.OBESE;
  }

  /**
   * 判断是否应避开跳跃类高冲击训练：膝关节需要保护，或腰椎敏感（跳跃落地会冲击腰椎）.
   *
   * @return 应避开时返回 true.
   */
  public boolean avoidsHighImpact() {
    return hasKneeRisk() || has(Injury.LUMBAR);
  }

  /**
   * 返回用户勾选的伤病.
   *
   * @return 伤病集合，无伤病时为空.
   */
  public Set<Injury> injuries() {
    return profile.getCondition().injuries();
  }
}
