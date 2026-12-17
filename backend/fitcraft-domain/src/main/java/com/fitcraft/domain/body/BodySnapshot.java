package com.fitcraft.domain.body;

import java.math.BigDecimal;
import java.util.Objects;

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
}
