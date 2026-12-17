package com.fitcraft.domain.training;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitcraft.domain.body.Injury;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@link Exercise} 伤病替代测试：动作数据取自原型动作库与 V8 迁移中的替代动作.
 *
 * @author wbh.
 * @since 2026/12/17 01:12:20.
 */
class ExerciseTest {

  /** 俯身划船的腰椎替代. */
  private static final Exercise CHEST_SUPPORTED_ROW = new Exercise("胸部支撑哑铃划船", 4, "12次", 60, "背部");

  /** 腰椎敏感时俯身哑铃划船换成胸部支撑划船，并记下原动作与原因. */
  @Test
  void stepFor_lumbar_replacesWithAlternative() {
    Exercise bentOverRow = bentOverRow();

    RoutineStep step = bentOverRow.stepFor(Set.of(Injury.LUMBAR));

    assertThat(step.isReplaced()).isTrue();
    assertThat(step.exercise()).isEqualTo(CHEST_SUPPORTED_ROW);
    assertThat(step.replaced()).isEqualTo(bentOverRow);
    assertThat(step.reason()).isEqualTo(Injury.LUMBAR);
  }

  /** 只有膝盖不适时，没有膝关节替代的俯身划船照原样执行. */
  @Test
  void stepFor_injuryWithoutAlternative_keepsExercise() {
    RoutineStep step = bentOverRow().stepFor(Set.of(Injury.KNEE));

    assertThat(step.isReplaced()).isFalse();
    assertThat(step.exercise().name()).isEqualTo("俯身哑铃划船");
  }

  /** 膝盖与腰椎都有替代时按伤病声明顺序取膝关节替代：平地快走对两者都安全. */
  @Test
  void stepFor_bothInjuriesWithAlternatives_prefersKnee() {
    Exercise flatWalk = new Exercise("平地快走 / 椭圆机", 1, "25分钟", 0, "有氧燃脂");
    Exercise inclineWalk = new Exercise("坡度快走 / 椭圆机", 1, "25分钟", 0, "有氧燃脂");
    Exercise jog =
        new Exercise(
            "坡度快走 / 椭圆机 / 慢跑",
            1,
            "25分钟",
            0,
            "有氧燃脂",
            Map.of(Injury.KNEE, flatWalk, Injury.LUMBAR, inclineWalk));

    RoutineStep step = jog.stepFor(Set.of(Injury.LUMBAR, Injury.KNEE));

    assertThat(step.exercise()).isEqualTo(flatWalk);
    assertThat(step.reason()).isEqualTo(Injury.KNEE);
  }

  /** 替代动作再带替代属于脏数据，构造时拒绝. */
  @Test
  void constructor_nestedAlternative_throws() {
    Map<Injury, Exercise> nested = Map.of(Injury.LUMBAR, bentOverRow());

    assertThatThrownBy(() -> new Exercise("划船", 4, "12次", 60, "背部", nested))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("划船");
  }

  /**
   * 原型上肢课的俯身哑铃划船，带腰椎替代.
   *
   * @return 动作.
   */
  private static Exercise bentOverRow() {
    return new Exercise("俯身哑铃划船", 4, "12次", 60, "背部", Map.of(Injury.LUMBAR, CHEST_SUPPORTED_ROW));
  }
}
