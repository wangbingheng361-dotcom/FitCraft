package com.fitcraft.infrastructure.persistence.training;

import static com.fitcraft.infrastructure.persistence.training.table.WorkoutExerciseAlternativeRowTableDef.WORKOUT_EXERCISE_ALTERNATIVE_ROW;
import static com.fitcraft.infrastructure.persistence.training.table.WorkoutExerciseRowTableDef.WORKOUT_EXERCISE_ROW;

import com.fitcraft.domain.training.Exercise;
import com.fitcraft.domain.training.WorkoutRoutine;
import com.fitcraft.domain.training.WorkoutRoutineRepository;
import com.fitcraft.domain.training.WorkoutType;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 训练课仓储的 MyBatis-Flex 实现：动作与替代动作各查一次，在内存里按训练类型和课内顺序组装.
 *
 * @author wbh.
 * @since 2026/12/17 00:24:10.
 */
@Repository
@RequiredArgsConstructor
public class WorkoutRoutineRepositoryImpl implements WorkoutRoutineRepository {

  /** workout_exercise Mapper. */
  private final WorkoutExerciseMapper exerciseMapper;

  /** workout_exercise_alternative Mapper. */
  private final WorkoutExerciseAlternativeMapper alternativeMapper;

  /** Row 与领域模型的转换. */
  private final TrainingRowConverter converter;

  /**
   * 一次查出全部动作与替代动作，按训练类型分组.
   *
   * @return 训练课，按枚举声明顺序排列.
   */
  @Override
  public List<WorkoutRoutine> findAll() {
    List<WorkoutExerciseRow> rows =
        exerciseMapper.selectListByQuery(
            QueryWrapper.create().orderBy(WORKOUT_EXERCISE_ROW.SORT_ORDER.asc()));
    Map<String, List<WorkoutExerciseAlternativeRow>> alternatives =
        groupAlternatives(alternativeMapper.selectAll());
    Map<WorkoutType, List<Exercise>> byType =
        rows.stream()
            .collect(
                Collectors.groupingBy(
                    WorkoutExerciseRow::getWorkoutType,
                    () -> new EnumMap<>(WorkoutType.class),
                    Collectors.mapping(row -> toExercise(row, alternatives), Collectors.toList())));
    return byType.entrySet().stream()
        .map(entry -> new WorkoutRoutine(entry.getKey(), entry.getValue()))
        .toList();
  }

  /**
   * 查询某一训练类型的动作与替代动作.
   *
   * @param type 训练类型.
   * @return 训练课；没有动作时为空.
   */
  @Override
  public Optional<WorkoutRoutine> findByType(WorkoutType type) {
    List<WorkoutExerciseRow> rows =
        exerciseMapper.selectListByQuery(
            QueryWrapper.create()
                .where(WORKOUT_EXERCISE_ROW.WORKOUT_TYPE.eq(type))
                .orderBy(WORKOUT_EXERCISE_ROW.SORT_ORDER.asc()));
    if (rows.isEmpty()) {
      return Optional.empty();
    }
    Map<String, List<WorkoutExerciseAlternativeRow>> alternatives =
        groupAlternatives(
            alternativeMapper.selectListByQuery(
                QueryWrapper.create()
                    .where(WORKOUT_EXERCISE_ALTERNATIVE_ROW.WORKOUT_TYPE.eq(type))));
    return Optional.of(
        new WorkoutRoutine(type, rows.stream().map(row -> toExercise(row, alternatives)).toList()));
  }

  /**
   * 替代动作按原动作分组.
   *
   * @param rows 替代动作 Row.
   * @return 原动作键 → 替代动作 Row.
   */
  private static Map<String, List<WorkoutExerciseAlternativeRow>> groupAlternatives(
      List<WorkoutExerciseAlternativeRow> rows) {
    return rows.stream()
        .collect(
            Collectors.groupingBy(row -> exerciseKey(row.getWorkoutType(), row.getSortOrder())));
  }

  /**
   * 组装一个动作及其替代动作.
   *
   * @param row 动作 Row.
   * @param alternatives 原动作键 → 替代动作 Row.
   * @return 动作.
   */
  private Exercise toExercise(
      WorkoutExerciseRow row, Map<String, List<WorkoutExerciseAlternativeRow>> alternatives) {
    return converter.toExercise(
        row,
        alternatives.getOrDefault(
            exerciseKey(row.getWorkoutType(), row.getSortOrder()), List.of()));
  }

  /**
   * 原动作的定位键：训练类型 + 课内顺序.
   *
   * @param type 训练类型.
   * @param sortOrder 课内顺序.
   * @return 定位键.
   */
  private static String exerciseKey(WorkoutType type, Integer sortOrder) {
    return type.name() + "#" + sortOrder;
  }
}
