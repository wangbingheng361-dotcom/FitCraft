-- 饮水打卡：每日打卡增加当日饮水量。饮水目标由身体档案的代谢指标给出（targetWaterMl），不落库。

ALTER TABLE daily_check_in
  ADD COLUMN water_ml INT NOT NULL DEFAULT 0 COMMENT '当日饮水量 ml，每杯 250ml 由前端累加，0~5000' AFTER workout_done;
