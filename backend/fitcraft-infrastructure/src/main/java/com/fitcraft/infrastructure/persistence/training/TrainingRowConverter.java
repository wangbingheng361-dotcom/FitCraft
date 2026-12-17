package com.fitcraft.infrastructure.persistence.training;

import com.fitcraft.domain.body.Injury;
import com.fitcraft.domain.training.Exercise;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.mapstruct.Mapper;

/**
 * 训练上下文 Row → 领域模型转换.
 *
 * <p>动作带替代动作的 Map，属于“由多行组装一个值对象”，用手写的 default 方法构造.
 *
 * @author wbh.
 * @since 2026/12/17 00:24:10.
 */
@Mapper
public interface TrainingRowConverter {

  /**
   * 动作 Row 与它的替代动作 Row 组装成动作.
   *
   * @param row 动作 Row.
   * @param alternatives 该动作的替代动作 Row，可以为空.
   * @return 动作.
   */
  default Exercise toExercise(
      WorkoutExerciseRow row, List<WorkoutExerciseAlternativeRow> alternatives) {
    Map<Injury, Exercise> byInjury =
        alternatives.stream()
            .collect(
                Collectors.toMap(WorkoutExerciseAlternativeRow::getInjury, this::toAlternative));
    return new Exercise(
        row.getName(),
        row.getSets(),
        row.getReps(),
        row.getRestSeconds(),
        row.getMuscle(),
        byInjury);
  }

  /**
   * 替代动作 Row 转动作.
   *
   * @param row 替代动作 Row.
   * @return 不带替代的动作.
   */
  default Exercise toAlternative(WorkoutExerciseAlternativeRow row) {
    return new Exercise(
        row.getName(), row.getSets(), row.getReps(), row.getRestSeconds(), row.getMuscle());
  }
}
