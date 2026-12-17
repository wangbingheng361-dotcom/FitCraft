package com.fitcraft.domain.training;

import com.fitcraft.domain.body.Injury;
import java.util.Objects;

/**
 * 训练课落到某位用户身上的一步：实际执行的动作，以及因伤病被替换掉的原动作.
 *
 * @param exercise 实际执行的动作.
 * @param replaced 被替换的原动作；未替换时为 null.
 * @param reason 替换原因；未替换时为 null.
 * @author wbh.
 * @since 2026/12/17 01:08:40.
 */
public record RoutineStep(Exercise exercise, Exercise replaced, Injury reason) {

  /**
   * 校验执行动作必填，原动作与替换原因同时给出或同时为空.
   *
   * @throws IllegalArgumentException 原动作与替换原因只给出其一时.
   */
  public RoutineStep {
    Objects.requireNonNull(exercise, "exercise");
    if ((replaced == null) != (reason == null)) {
      throw new IllegalArgumentException("被替换的原动作与替换原因须同时给出：" + exercise.name());
    }
  }

  /**
   * 按原计划执行的步骤.
   *
   * @param exercise 动作.
   * @return 未替换的执行步骤.
   */
  public static RoutineStep asPlanned(Exercise exercise) {
    return new RoutineStep(exercise, null, null);
  }

  /**
   * 判断是否因伤病替换了动作.
   *
   * @return 替换过时返回 true.
   */
  public boolean isReplaced() {
    return replaced != null;
  }
}
