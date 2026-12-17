-- 体重记录：按日期记录体重，可附带体脂率与腰围，每人每天一条；最新一条与身体档案的当前测量保持一致。
-- 每日打卡增加昨晚睡眠时长，供身体报告统计睡眠饮水。

CREATE TABLE weight_record (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id      BIGINT UNSIGNED NOT NULL COMMENT '用户 id',
  record_date  DATE            NOT NULL COMMENT '记录日期（业务时区 Asia/Shanghai），可补记今天及之前 60 天',
  weight_kg    DECIMAL(4, 1)   NOT NULL COMMENT '体重 kg，30~250',
  body_fat_pct DECIMAL(3, 1)   NULL COMMENT '体脂率 %，3~70，未测为空',
  waist_cm     DECIMAL(4, 1)   NULL COMMENT '腰围 cm，40~200，未测为空',
  created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_weight_record_user_date (user_id, record_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '体重记录';

-- 已有档案补两条记录：建档当天的建档体重（与最后修改不在同一天时），以及最后修改当天的当前测量。
INSERT INTO weight_record (user_id, record_date, weight_kg)
SELECT user_id, DATE(created_at), start_weight_kg
FROM body_profile
WHERE DATE(created_at) < DATE(updated_at);

INSERT INTO weight_record (user_id, record_date, weight_kg, body_fat_pct, waist_cm)
SELECT user_id, DATE(updated_at), weight_kg, body_fat_pct, waist_cm
FROM body_profile;

ALTER TABLE daily_check_in
  ADD COLUMN sleep_hours DECIMAL(3, 1) NULL COMMENT '昨晚睡眠时长（小时），0~16，未记录为空' AFTER water_ml;
