package com.fitcraft.domain.training;

import com.fitcraft.domain.body.Injury;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 一种训练类型对应的训练课：按顺序执行的动作列表，来自原型 {@code data.js#WORKOUT_LIBRARY}.
 *
 * @param type 训练类型；时长、消耗、是否高冲击由类型给出.
 * @param exercises 动作，按执行顺序排列.
 * @author wbh.
 * @since 2026/12/17 00:12:40.
 */
public record WorkoutRoutine(WorkoutType type, List<Exercise> exercises) {

  /** 校验类型必填，并做不可变拷贝. */
  public WorkoutRoutine {
    Objects.requireNonNull(type, "type");
    exercises = List.copyOf(exercises);
  }

  /**
   * 汇总全部动作的组数.
   *
   * @return 总组数.
   */
  public int totalSets() {
    return exercises.stream().mapToInt(Exercise::sets).sum();
  }

  /**
   * 按用户的伤病调整训练课：有替代的动作换成通用安全的替代动作.
   *
   * @param injuries 用户勾选的伤病.
   * @return 调整后的训练课.
   */
  public AdaptedRoutine adaptedFor(Set<Injury> injuries) {
    return new AdaptedRoutine(
        type, exercises.stream().map(exercise -> exercise.stepFor(injuries)).toList(), injuries);
  }
}
