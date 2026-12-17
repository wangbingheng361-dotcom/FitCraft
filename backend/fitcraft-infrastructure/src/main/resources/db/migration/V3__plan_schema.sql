-- 减脂方案上下文：内置方案、分周阶段、一日餐单模板、用户方案与每日打卡
-- 约定同 V1：表名单数下划线；主键 BIGINT UNSIGNED 自增；created_at/updated_at 由数据库维护；不使用外键。

CREATE TABLE plan_template (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  code            VARCHAR(32)     NOT NULL COMMENT '方案编码，如 plan_gentle_cut',
  name            VARCHAR(32)     NOT NULL COMMENT '方案名称',
  tag             VARCHAR(16)     NOT NULL COMMENT '卡片角标',
  suitable_for    VARCHAR(64)     NOT NULL COMMENT '适合人群',
  summary         VARCHAR(255)    NOT NULL COMMENT '方案简介',
  intensity       VARCHAR(8)      NOT NULL COMMENT '训练强度：LOW / MEDIUM / HIGH',
  duration_weeks  INT             NOT NULL COMMENT '周期周数',
  goal            VARCHAR(16)     NOT NULL COMMENT '目标：FAT_LOSS / RECOMP / MUSCLE_GAIN',
  diet_strategy   VARCHAR(16)     NOT NULL COMMENT '饮食策略：BALANCED / CARB_CYCLE / FASTING_16_8 / LEAN_SURPLUS',
  deficit_kcal    INT             NOT NULL COMMENT '基础热量缺口 kcal，负数为盈余',
  weekly_rate_kg  DECIMAL(3, 2)   NOT NULL COMMENT '期望每周减重 kg，负数为增重',
  session_minutes INT             NOT NULL COMMENT '单次训练时长 分钟',
  schedule        VARCHAR(96)     NOT NULL COMMENT '周一到周日的训练类型，逗号分隔的 WorkoutType 枚举名',
  sort_order      INT             NOT NULL DEFAULT 0 COMMENT '运营排序，越小越靠前',
  enabled         BOOLEAN         NOT NULL DEFAULT TRUE COMMENT '是否上架',
  created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_plan_template_code (code),
  KEY idx_plan_template_enabled_sort (enabled, sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '内置方案';

CREATE TABLE plan_template_phase (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  template_code VARCHAR(32)     NOT NULL COMMENT '所属内置方案编码，对应 plan_template.code',
  week_no       INT             NOT NULL COMMENT '第几周，从 1 开始',
  title         VARCHAR(16)     NOT NULL COMMENT '阶段主题',
  description   VARCHAR(128)    NOT NULL COMMENT '本周重点说明',
  created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_plan_template_phase_week (template_code, week_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '内置方案分周阶段';

CREATE TABLE meal_template_item (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  template   VARCHAR(16)     NOT NULL COMMENT '模板：TRAIN_A / TRAIN_B / TRAIN_C / REST_A / REST_B / FASTING_DAY / BULK_DAY',
  meal_slot  VARCHAR(16)     NOT NULL COMMENT '餐次：BREAKFAST / LUNCH / DINNER / SNACK',
  food_code  VARCHAR(32)     NOT NULL COMMENT '食材编码，对应 food.code',
  grams      INT             NOT NULL COMMENT '模板克重 g，装配时按用户目标热量缩放',
  sort_order INT             NOT NULL DEFAULT 0 COMMENT '模板内排序',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_meal_template_item_template (template, sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '一日餐单模板食材';

CREATE TABLE user_plan (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 id，一人一份，切换方案时覆盖',
  template_code   VARCHAR(32)     NULL COMMENT '来源内置方案编码，自定义方案为空',
  name            VARCHAR(32)     NOT NULL COMMENT '方案名称',
  duration_weeks  INT             NOT NULL COMMENT '周期周数',
  goal            VARCHAR(16)     NOT NULL COMMENT '目标：FAT_LOSS / RECOMP / MUSCLE_GAIN',
  diet_strategy   VARCHAR(16)     NOT NULL COMMENT '饮食策略：BALANCED / CARB_CYCLE / FASTING_16_8 / LEAN_SURPLUS',
  deficit_kcal    INT             NOT NULL COMMENT '基础热量缺口 kcal，负数为盈余',
  weekly_rate_kg  DECIMAL(3, 2)   NOT NULL COMMENT '期望每周减重 kg，负数为增重',
  session_minutes INT             NOT NULL COMMENT '单次训练时长 分钟',
  schedule        VARCHAR(96)     NOT NULL COMMENT '周一到周日的训练类型，逗号分隔的 WorkoutType 枚举名',
  start_date      DATE            NOT NULL COMMENT '开始执行日期',
  status          VARCHAR(8)      NOT NULL COMMENT '状态：ACTIVE / ENDED',
  end_date        DATE            NULL COMMENT '结束日期，执行中为空',
  created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_plan_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户方案（参数快照）';

CREATE TABLE daily_check_in (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id      BIGINT UNSIGNED NOT NULL COMMENT '用户 id',
  check_date   DATE            NOT NULL COMMENT '打卡日期（业务时区 Asia/Shanghai）',
  readiness    VARCHAR(16)     NOT NULL COMMENT '身体状态：NORMAL / ENERGETIC / TIRED / PERIOD',
  workout_done BOOLEAN         NOT NULL DEFAULT FALSE COMMENT '当日训练是否完成',
  created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_daily_check_in_user_date (user_id, check_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '每日打卡';
