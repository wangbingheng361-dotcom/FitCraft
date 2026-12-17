-- 饮食营养上下文：用户调整过的每日餐单，以及餐食灵感、外食指南两类参考数据。
-- 没有 diet_day 记录的日子沿用方案推荐餐单；有记录但没有食材表示用户清空了当天的餐单。

CREATE TABLE diet_day (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id    BIGINT UNSIGNED NOT NULL COMMENT '用户 id',
  diet_date  DATE            NOT NULL COMMENT '日期（业务时区 Asia/Shanghai）',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_diet_day_user_date (user_id, diet_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户调整过的每日餐单';

CREATE TABLE diet_day_item (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  diet_day_id BIGINT UNSIGNED NOT NULL COMMENT '所属每日餐单，对应 diet_day.id',
  meal_slot   VARCHAR(16)     NOT NULL COMMENT '餐次：BREAKFAST / LUNCH / DINNER / SNACK',
  food_code   VARCHAR(32)     NOT NULL COMMENT '食材编码，对应 food.code',
  grams       INT             NOT NULL COMMENT '克重 g，10~1000',
  sort_order  INT             NOT NULL COMMENT '餐内顺序，从 0 开始',
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_diet_day_item_day (diet_day_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '每日餐单的食材';

CREATE TABLE meal_inspiration (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  code       VARCHAR(32)     NOT NULL COMMENT '灵感编码',
  meal_slot  VARCHAR(16)     NOT NULL COMMENT '适用餐次：BREAKFAST / LUNCH / DINNER / SNACK',
  scene      VARCHAR(32)     NOT NULL COMMENT '场景，如“便利店通勤”',
  title      VARCHAR(64)     NOT NULL COMMENT '名称',
  sort_order INT             NOT NULL DEFAULT 0 COMMENT '展示排序',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_meal_inspiration_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '场景餐食灵感';

CREATE TABLE meal_inspiration_item (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  inspiration_code VARCHAR(32)     NOT NULL COMMENT '所属灵感，对应 meal_inspiration.code',
  food_code        VARCHAR(32)     NOT NULL COMMENT '食材编码，对应 food.code',
  grams            INT             NOT NULL COMMENT '克重 g',
  sort_order       INT             NOT NULL COMMENT '灵感内顺序',
  created_at       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_meal_inspiration_item (inspiration_code, sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '餐食灵感的食材';

CREATE TABLE eating_out_guide (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  scene       VARCHAR(32)     NOT NULL COMMENT '外食场景，如“火锅聚餐”',
  recommended VARCHAR(255)    NOT NULL COMMENT '优选（绿灯）',
  moderate    VARCHAR(255)    NOT NULL COMMENT '控量（黄灯）',
  avoid       VARCHAR(255)    NOT NULL COMMENT '避坑（红灯）',
  sort_order  INT             NOT NULL DEFAULT 0 COMMENT '展示排序',
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_eating_out_guide_scene (scene)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '外食点单红绿灯指南';
