package com.fitcraft.application.training;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.body.Injury;
import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.training.Exercise;
import com.fitcraft.domain.training.TrainingErrorCode;
import com.fitcraft.domain.training.WorkoutRoutine;
import com.fitcraft.domain.training.WorkoutRoutineRepository;
import com.fitcraft.domain.training.WorkoutType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link WorkoutRoutineQueryService} 训练课查询测试.
 *
 * @author wbh.
 * @since 2026/12/17 00:30:20.
 */
@ExtendWith(MockitoExtension.class)
class WorkoutRoutineQueryServiceTest {

  /** 当前用户 id. */
  private static final Long USER_ID = 7L;

  /** 训练课仓储. */
  @Mock private WorkoutRoutineRepository workoutRoutineRepository;

  /** 身体档案用例. */
  @Mock private BodyProfileAppService bodyProfileAppService;

  /** 被测服务. */
  private WorkoutRoutineQueryService service;

  /** 组装被测服务：MapStruct 生成的转换器. */
  @BeforeEach
  void setUp() {
    service =
        new WorkoutRoutineQueryService(
            workoutRoutineRepository, new TrainingAssemblerImpl(), bodyProfileAppService);
  }

  /** 没有伤病的护膝有氧课：带类型的时长与消耗、动作明细和总组数，没有安全提示. */
  @Test
  void getRoutine_noInjury_returnsTypeAndExercises() {
    when(bodyProfileAppService.findInjuries(USER_ID)).thenReturn(Set.of());
    when(workoutRoutineRepository.findByType(WorkoutType.LOW_CARDIO))
        .thenReturn(Optional.of(lowCardio()));

    WorkoutRoutineVo vo = service.getRoutine(USER_ID, WorkoutType.LOW_CARDIO);

    assertThat(vo.workout().label()).isEqualTo("护膝有氧");
    assertThat(vo.workout().energyKcal()).isEqualTo(235);
    assertThat(vo.totalSets()).isEqualTo(4);
    assertThat(vo.exercises()).extracting(ExerciseVo::restSeconds).containsExactly(20, 45);
    assertThat(vo.exercises()).extracting(ExerciseVo::replacedName).containsOnlyNulls();
    assertThat(vo.safetyNotice()).isNull();
  }

  /** 腰椎敏感用户的下肢课：硬拉换成单腿臀桥，标出原动作和原因，并附上就医建议. */
  @Test
  void getRoutine_lumbar_replacesDeadliftWithNotice() {
    when(bodyProfileAppService.findInjuries(USER_ID)).thenReturn(Set.of(Injury.LUMBAR));
    Exercise deadlift =
        new Exercise(
            "哑铃罗马尼亚硬拉",
            4,
            "12次",
            75,
            "臀部/腘绳肌",
            Map.of(Injury.LUMBAR, new Exercise("单腿臀桥", 4, "10次/侧", 60, "臀部/腘绳肌")));
    when(workoutRoutineRepository.findByType(WorkoutType.LOWER))
        .thenReturn(Optional.of(new WorkoutRoutine(WorkoutType.LOWER, List.of(deadlift))));

    WorkoutRoutineVo vo = service.getRoutine(USER_ID, WorkoutType.LOWER);

    ExerciseVo exercise = vo.exercises().getFirst();
    assertThat(exercise.name()).isEqualTo("单腿臀桥");
    assertThat(exercise.restSeconds()).isEqualTo(60);
    assertThat(exercise.replacedName()).isEqualTo("哑铃罗马尼亚硬拉");
    assertThat(exercise.replacedForLabel()).isEqualTo("腰椎敏感");
    assertThat(vo.safetyNotice()).contains("腰椎敏感", "线下就医");
  }

  /** 动作库里没有该类型时返回训练课程不存在. */
  @Test
  void getRoutine_missingType_throwsRoutineNotFound() {
    when(bodyProfileAppService.findInjuries(USER_ID)).thenReturn(Set.of());
    when(workoutRoutineRepository.findByType(WorkoutType.HIIT)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getRoutine(USER_ID, WorkoutType.HIIT))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(TrainingErrorCode.ROUTINE_NOT_FOUND));
  }

  /**
   * 护膝有氧课的前两个动作.
   *
   * @return 训练课.
   */
  private static WorkoutRoutine lowCardio() {
    return new WorkoutRoutine(
        WorkoutType.LOW_CARDIO,
        List.of(
            new Exercise("站姿摆臂踏步热身", 1, "4分钟", 20, "热身"),
            new Exercise("靠墙小角度静蹲", 3, "35秒", 45, "护膝强化")));
  }
}
