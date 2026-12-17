package com.fitcraft.domain.training;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitcraft.domain.body.Injury;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@link WorkoutRoutine} 与 {@link Exercise} 测试，数据取自原型上肢力量课.
 *
 * @author wbh.
 * @since 2026/12/17 00:18:30.
 */
class WorkoutRoutineTest {

  /** 上肢力量课共 6 个动作、17 组. */
  @Test
  void totalSets_upperRoutine_sumsAllSets() {
    WorkoutRoutine routine = new WorkoutRoutine(WorkoutType.UPPER, upperExercises());

    assertThat(routine.exercises()).hasSize(6);
    assertThat(routine.totalSets()).isEqualTo(17);
  }

  /** 构造后修改入参列表不影响训练课. */
  @Test
  void constructor_mutableInput_copiesExercises() {
    List<Exercise> exercises = new ArrayList<>(upperExercises());
    WorkoutRoutine routine = new WorkoutRoutine(WorkoutType.UPPER, exercises);

    exercises.clear();

    assertThat(routine.exercises()).hasSize(6);
  }

  /** 腰椎敏感：卷腹换成前臂平板支撑，其余动作不变，组数按实际动作汇总，并附上安全提示. */
  @Test
  void adaptedFor_lumbar_replacesCrunchAndAddsNotice() {
    WorkoutRoutine core =
        new WorkoutRoutine(
            WorkoutType.CORE,
            List.of(
                new Exercise("死虫式核心稳定", 3, "12次", 35, "深层核心"),
                new Exercise(
                    "卷腹摸膝",
                    3,
                    "15次",
                    35,
                    "上腹",
                    Map.of(Injury.LUMBAR, new Exercise("前臂平板支撑", 2, "30秒", 35, "腹部")))));

    AdaptedRoutine adapted = core.adaptedFor(Set.of(Injury.LUMBAR));

    assertThat(adapted.steps())
        .extracting(step -> step.exercise().name())
        .containsExactly("死虫式核心稳定", "前臂平板支撑");
    assertThat(adapted.totalSets()).isEqualTo(5);
    assertThat(adapted.safetyNotice()).contains("腰椎敏感", "线下就医", "康复师");
  }

  /** 没有伤病时照原样执行，没有安全提示. */
  @Test
  void adaptedFor_noInjury_keepsRoutineWithoutNotice() {
    AdaptedRoutine adapted =
        new WorkoutRoutine(WorkoutType.UPPER, upperExercises()).adaptedFor(Set.of());

    assertThat(adapted.steps()).noneMatch(RoutineStep::isReplaced);
    assertThat(adapted.totalSets()).isEqualTo(17);
    assertThat(adapted.safetyNotice()).isNull();
  }

  /** 组数为 0 的动作属于脏数据，构造时拒绝. */
  @Test
  void exercise_zeroSets_throws() {
    assertThatThrownBy(() -> new Exercise("哑铃卧推", 0, "12次", 60, "胸部"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("哑铃卧推");
  }

  /**
   * 原型上肢力量课的动作.
   *
   * @return 动作列表.
   */
  private static List<Exercise> upperExercises() {
    return List.of(
        new Exercise("肩袖弹力带绕环热身", 2, "15次", 20, "热身"),
        new Exercise("哑铃卧推 / 跪姿俯卧撑", 4, "12次", 60, "胸部"),
        new Exercise("俯身哑铃划船", 4, "12次", 60, "背部"),
        new Exercise("坐姿哑铃推举", 3, "12次", 45, "肩部"),
        new Exercise("哑铃侧平举", 3, "15次", 40, "三角肌中束"),
        new Exercise("胸背静态拉伸", 1, "4分钟", 0, "放松"));
  }
}
