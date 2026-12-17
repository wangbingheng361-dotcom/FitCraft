package com.fitcraft.application.training;

import com.fitcraft.domain.training.AdaptedRoutine;
import com.fitcraft.domain.training.RoutineStep;
import com.fitcraft.domain.training.WorkoutType;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 训练上下文的对象转换：领域模型 → Vo.
 *
 * @author wbh.
 * @since 2026/12/17 00:30:20.
 */
@Mapper
public interface TrainingAssembler {

  /**
   * 调整后的训练课转视图.
   *
   * @param routine 按用户伤病调整后的训练课.
   * @return 训练课视图.
   */
  @Mapping(target = "workout", source = "type")
  @Mapping(target = "totalSets", expression = "java(routine.totalSets())")
  @Mapping(target = "exercises", source = "steps")
  @Mapping(target = "safetyNotice", expression = "java(routine.safetyNotice())")
  WorkoutRoutineVo toVo(AdaptedRoutine routine);

  /**
   * 批量转换训练课.
   *
   * @param routines 调整后的训练课.
   * @return 训练课视图列表.
   */
  List<WorkoutRoutineVo> toVos(List<AdaptedRoutine> routines);

  /**
   * 执行步骤转动作视图.
   *
   * @param step 执行步骤.
   * @return 动作视图.
   */
  @Mapping(target = "name", source = "exercise.name")
  @Mapping(target = "sets", source = "exercise.sets")
  @Mapping(target = "reps", source = "exercise.reps")
  @Mapping(target = "restSeconds", source = "exercise.restSeconds")
  @Mapping(target = "muscle", source = "exercise.muscle")
  @Mapping(target = "replacedName", source = "replaced.name")
  @Mapping(target = "replacedForLabel", source = "reason.label")
  ExerciseVo toVo(RoutineStep step);

  /**
   * 训练类型转视图.
   *
   * @param type 训练类型.
   * @return 训练类型视图.
   */
  default WorkoutVo toVo(WorkoutType type) {
    return WorkoutVo.of(type);
  }
}
