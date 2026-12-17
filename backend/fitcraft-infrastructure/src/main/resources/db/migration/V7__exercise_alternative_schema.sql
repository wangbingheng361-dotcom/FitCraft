-- 训练上下文：伤病替代动作（用户勾选膝盖不适、腰椎敏感等伤病时，按通用健身安全做法替换的动作）
-- 原动作用 (workout_type, sort_order) 定位到 workout_exercise 的一行；高冲击训练整课改为护膝有氧由领域枚举 WorkoutType 处理，不在此表。

CREATE TABLE workout_exercise_alternative (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  workout_type VARCHAR(16)     NOT NULL COMMENT '原动作所属训练类型，与 workout_exercise.workout_type 对应',
  sort_order   INT             NOT NULL COMMENT '原动作的课内顺序，与 workout_exercise.sort_order 对应',
  injury       VARCHAR(16)     NOT NULL COMMENT '适用的伤病：KNEE 膝盖不适 / LUMBAR 腰椎敏感',
  name         VARCHAR(32)     NOT NULL COMMENT '替代动作名称',
  sets         INT             NOT NULL COMMENT '组数',
  reps         VARCHAR(16)     NOT NULL COMMENT '每组次数或时长（展示文本）',
  rest_seconds INT             NOT NULL DEFAULT 0 COMMENT '组间休息 秒，0 表示不休息',
  muscle       VARCHAR(16)     NOT NULL COMMENT '目标肌群或用途',
  created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_workout_exercise_alternative (workout_type, sort_order, injury)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '伤病替代动作';
