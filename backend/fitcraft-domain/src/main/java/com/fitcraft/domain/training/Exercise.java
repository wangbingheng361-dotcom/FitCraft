package com.fitcraft.domain.training;

import com.fitcraft.domain.body.Injury;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 训练课里的一个动作，以及各伤病下按通用健身安全做法使用的替代动作.
 *
 * <p>同一动作对多种伤病都有替代时，按 {@link Injury} 的声明顺序取第一个，所以替代动作要同时对其它伤病安全.
 *
 * @param name 动作名称.
 * @param sets 组数，至少 1 组.
 * @param reps 每组的次数或时长，展示文本，如“12次”“30秒/侧”“5分钟”.
 * @param restSeconds 组间休息，单位秒，0 表示不休息.
 * @param muscle 目标肌群或用途，如“胸部”“热身”.
 * @param alternatives 伤病 → 替代动作，替代动作本身不再有替代.
 * @author wbh.
 * @since 2026/12/17 00:12:40.
 */
public record Exercise(
    String name,
    int sets,
    String reps,
    int restSeconds,
    String muscle,
    Map<Injury, Exercise> alternatives) {

  /**
   * 校验动作参考数据完整，替代动作做不可变拷贝.
   *
   * @throws IllegalArgumentException 组数小于 1、休息时长为负，或替代动作还带有替代时.
   */
  public Exercise {
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(reps, "reps");
    Objects.requireNonNull(muscle, "muscle");
    if (sets < 1 || restSeconds < 0) {
      throw new IllegalArgumentException(
          "动作参数不合法：" + name + "，组数 " + sets + "，休息 " + restSeconds + " 秒");
    }
    alternatives = alternatives == null ? Map.of() : Map.copyOf(alternatives);
    if (alternatives.values().stream()
        .anyMatch(alternative -> !alternative.alternatives.isEmpty())) {
      throw new IllegalArgumentException("替代动作不能再带替代：" + name);
    }
  }

  /**
   * 创建没有替代动作的动作.
   *
   * @param name 动作名称.
   * @param sets 组数.
   * @param reps 每组的次数或时长.
   * @param restSeconds 组间休息，单位秒.
   * @param muscle 目标肌群或用途.
   */
  public Exercise(String name, int sets, String reps, int restSeconds, String muscle) {
    this(name, sets, reps, restSeconds, muscle, Map.of());
  }

  /**
   * 按用户的伤病决定实际执行的动作：有对应替代时换成替代动作，否则照原样执行.
   *
   * @param injuries 用户勾选的伤病.
   * @return 执行步骤.
   */
  public RoutineStep stepFor(Set<Injury> injuries) {
    for (Injury injury : Injury.values()) {
      Exercise alternative = alternatives.get(injury);
      if (alternative != null && injuries.contains(injury)) {
        return new RoutineStep(alternative, this, injury);
      }
    }
    return RoutineStep.asPlanned(this);
  }
}
