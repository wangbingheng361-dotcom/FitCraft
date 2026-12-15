-- 轻塑 FitCraft 初始表结构
-- 约定：表名单数下划线；主键 BIGINT UNSIGNED 自增；created_at/updated_at 由数据库维护；不使用外键，关联完整性由应用保证。

CREATE TABLE user_account (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  open_id       VARCHAR(64)     NOT NULL COMMENT '微信小程序 openid',
  union_id      VARCHAR(64)     NULL COMMENT '微信开放平台 unionid，未绑定时为空',
  status        VARCHAR(16)     NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态：ACTIVE / DISABLED',
  last_login_at DATETIME(3)     NULL COMMENT '最近登录时间',
  created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_account_open_id (open_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户账号';

CREATE TABLE body_profile (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id          BIGINT UNSIGNED NOT NULL COMMENT '用户 id，一人一份档案',
  gender           VARCHAR(8)      NOT NULL COMMENT '生理性别：MALE / FEMALE',
  birth_year       SMALLINT        NOT NULL COMMENT '出生年份',
  height_cm        DECIMAL(4, 1)   NOT NULL COMMENT '身高 cm',
  weight_kg        DECIMAL(4, 1)   NOT NULL COMMENT '当前体重 kg',
  body_fat_pct     DECIMAL(3, 1)   NULL COMMENT '体脂率 %',
  waist_cm         DECIMAL(4, 1)   NULL COMMENT '腰围 cm',
  hip_cm           DECIMAL(4, 1)   NULL COMMENT '臀围 cm',
  start_weight_kg  DECIMAL(4, 1)   NOT NULL COMMENT '建档体重 kg，修改档案不覆盖',
  target_weight_kg DECIMAL(4, 1)   NOT NULL COMMENT '目标体重 kg',
  activity_level   VARCHAR(16)     NOT NULL COMMENT '活动水平：SEDENTARY / LIGHT / MODERATE / ACTIVE',
  injuries         VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '伤病部位，逗号分隔的枚举名，如 KNEE,LUMBAR',
  created_at       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_body_profile_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '身体档案';

CREATE TABLE food (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  code           VARCHAR(32)     NOT NULL COMMENT '食材编码，前端据此定位图片',
  name           VARCHAR(32)     NOT NULL COMMENT '食材名称',
  category       VARCHAR(16)     NOT NULL COMMENT '大类：CARB / PROTEIN / VEGGIE / FAT / DINING',
  swap_group     VARCHAR(24)     NOT NULL COMMENT '等值换菜分组',
  energy_kcal    INT             NOT NULL COMMENT '能量 kcal/100g',
  protein_g      DECIMAL(5, 1)   NOT NULL COMMENT '蛋白质 g/100g',
  carbs_g        DECIMAL(5, 1)   NOT NULL COMMENT '碳水化合物 g/100g',
  fat_g          DECIMAL(5, 1)   NOT NULL COMMENT '脂肪 g/100g',
  fiber_g        DECIMAL(5, 1)   NOT NULL COMMENT '膳食纤维 g/100g',
  sodium_mg      INT             NOT NULL COMMENT '钠 mg/100g',
  glycemic_index VARCHAR(8)      NOT NULL COMMENT '升糖指数等级：LOW / MID / HIGH',
  default_grams  INT             NOT NULL COMMENT '推荐单份克重 g',
  hand_portion   VARCHAR(16)     NOT NULL COMMENT '手掌法份量描述',
  tags           VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '展示标签，逗号分隔',
  warning        VARCHAR(24)     NULL COMMENT '放纵预警：ADDED_SUGAR / HIGH_FAT_SODIUM',
  sort_order     INT             NOT NULL DEFAULT 0 COMMENT '运营排序，越小越靠前',
  enabled        BOOLEAN         NOT NULL DEFAULT TRUE COMMENT '是否展示',
  created_at     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_food_code (code),
  KEY idx_food_enabled_sort (enabled, sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '食材库';
