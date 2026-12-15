package com.fitcraft.domain.body;

import java.util.Objects;
import java.util.Set;

/**
 * 影响训练与热量的身体条件：日常活动水平与伤病部位.
 *
 * @param activityLevel 日常活动水平.
 * @param injuries 伤病与敏感部位，无伤病时为空集合.
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
public record FitnessCondition(ActivityLevel activityLevel, Set<Injury> injuries) {

  /** 校验活动水平必填，伤病集合做不可变拷贝（null 视为无伤病）. */
  public FitnessCondition {
    Objects.requireNonNull(activityLevel, "activityLevel");
    injuries = injuries == null ? Set.of() : Set.copyOf(injuries);
  }

  /**
   * 判断是否存在指定伤病.
   *
   * @param injury 伤病部位.
   * @return 存在时返回 true.
   */
  public boolean has(Injury injury) {
    return injuries.contains(injury);
  }
}
