package com.fitcraft.domain.training;

import com.fitcraft.domain.body.Injury;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 按用户伤病调整后的训练课：逐个动作给出实际执行的动作，并附上伤病安全提示.
 *
 * @param type 训练类型.
 * @param steps 执行步骤，按执行顺序排列.
 * @param injuries 用户勾选的伤病.
 * @author wbh.
 * @since 2026/12/17 01:08:40.
 */
public record AdaptedRoutine(WorkoutType type, List<RoutineStep> steps, Set<Injury> injuries) {

  /** 校验类型必填，并做不可变拷贝. */
  public AdaptedRoutine {
    Objects.requireNonNull(type, "type");
    steps = List.copyOf(steps);
    injuries = Set.copyOf(injuries);
  }

  /**
   * 汇总实际执行动作的组数.
   *
   * @return 总组数.
   */
  public int totalSets() {
    return steps.stream().mapToInt(step -> step.exercise().sets()).sum();
  }

  /**
   * 伤病安全提示：说明系统按通用做法做了哪些调整、系统的局限，并建议线下就医或寻求专业指导.
   *
   * @return 安全提示；没有伤病时为 null.
   */
  public String safetyNotice() {
    return Injury.trainingNotice(injuries);
  }
}
