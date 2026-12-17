package com.fitcraft.infrastructure.persistence.training;

import com.fitcraft.domain.body.Injury;
import com.fitcraft.domain.training.WorkoutType;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * workout_exercise_alternative 表映射；created_at/updated_at 由数据库默认值维护，不在此映射.
 *
 * @author wbh.
 * @since 2026/12/17 01:20:10.
 */
@Getter
@Setter
@Table("workout_exercise_alternative")
public class WorkoutExerciseAlternativeRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 原动作所属训练类型. */
  private WorkoutType workoutType;

  /** 原动作的课内顺序. */
  private Integer sortOrder;

  /** 适用的伤病. */
  private Injury injury;

  /** 替代动作名称. */
  private String name;

  /** 组数. */
  private Integer sets;

  /** 每组次数或时长（展示文本）. */
  private String reps;

  /** 组间休息，单位秒. */
  private Integer restSeconds;

  /** 目标肌群或用途. */
  private String muscle;
}
