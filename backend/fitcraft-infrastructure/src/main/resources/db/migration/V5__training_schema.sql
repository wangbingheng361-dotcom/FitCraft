-- 训练上下文：动作库（每种训练类型的动作明细）
-- 训练类型本身（名称、时长、消耗、是否高冲击）是领域枚举 WorkoutType，参与方案规则判断，不入库。

CREATE TABLE workout_exercise (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  workout_type VARCHAR(16)     NOT NULL COMMENT '训练类型：UPPER / LOWER / CORE / CARDIO / LOW_CARDIO / HIIT / STRETCH / REST',
  sort_order   INT             NOT NULL COMMENT '课内执行顺序，越小越靠前',
  name         VARCHAR(32)     NOT NULL COMMENT '动作名称',
  sets         INT             NOT NULL COMMENT '组数',
  reps         VARCHAR(16)     NOT NULL COMMENT '每组次数或时长（展示文本），如 12次、30秒/侧、5分钟',
  rest_seconds INT             NOT NULL DEFAULT 0 COMMENT '组间休息 秒，0 表示不休息',
  muscle       VARCHAR(16)     NOT NULL COMMENT '目标肌群或用途，如 胸部、热身',
  created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_workout_exercise_type_order (workout_type, sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '训练动作库';
