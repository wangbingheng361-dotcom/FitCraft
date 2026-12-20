-- 成人四周方案。旧模板只下架，user_plan 快照和按来源编码读取的旧阶段均保留。
-- 训练日与休息日的实际预算由 DayTargetCalculator 计算，周降字段是计划参数，不做效果承诺。
ALTER TABLE plan_template
  ADD COLUMN equipment VARCHAR(96) NULL COMMENT '器材与场地准备，旧版可空' AFTER summary,
  ADD COLUMN nutrition_tip VARCHAR(255) NULL COMMENT '结合场景的饮食建议，旧版可空' AFTER equipment;

-- 课时包含热身和放松。组间休息可按体感延长，伤病调整不等同于康复处方。
INSERT INTO workout_exercise (workout_type, sort_order, name, sets, reps, rest_seconds, muscle)
VALUES
  ('FULL_BODY', 10, '原地慢走与肩部绕环', 1, '5分钟', 0, '热身'),
  ('FULL_BODY', 20, '稳固椅坐站（可扶椅）', 2, '8次', 60, '臀腿'),
  ('FULL_BODY', 30, '靠墙俯卧撑', 2, '8次', 60, '胸肩与手臂'),
  ('FULL_BODY', 40, '坐姿弹力带划船（固定带端）', 2, '10次', 60, '背部与手臂'),
  ('FULL_BODY', 50, '扶椅站姿髋后伸', 2, '8次/侧', 45, '臀部'),
  ('FULL_BODY', 60, '靠墙前臂支撑', 2, '20秒', 45, '躯干稳定'),
  ('FULL_BODY', 70, '慢走放松与自然呼吸', 1, '3分钟', 0, '放松'),
  ('WALK', 10, '平地慢走热身', 1, '5分钟', 0, '热身'),
  ('WALK', 20, '稍快走，保持能说完整句子', 1, '10分钟', 0, '心肺耐力'),
  ('WALK', 30, '逐渐放慢步速', 1, '5分钟', 0, '放松');

INSERT INTO workout_exercise_alternative (workout_type, sort_order, injury, name, sets, reps, rest_seconds, muscle)
VALUES
  ('FULL_BODY', 20, 'KNEE', '靠背坐姿伸膝（舒适范围）', 2, '8次/侧', 60, '大腿前侧'),
  ('FULL_BODY', 40, 'LUMBAR', '靠背坐姿弹力带水平拉开', 2, '10次', 60, '肩背'),
  ('FULL_BODY', 50, 'LUMBAR', '扶椅站姿髋外展（保持躯干直立）', 2, '8次/侧', 45, '臀部'),
  ('WALK', 20, 'KNEE', '平地小步慢走，按需休息', 1, '10分钟', 0, '心肺耐力');

INSERT INTO plan_template
  (code, name, tag, suitable_for, summary, equipment, nutrition_tip, intensity, duration_weeks,
   goal, diet_strategy, deficit_kcal, weekly_rate_kg, session_minutes, schedule, sort_order)
VALUES
  ('plan_foundation', '低冲击起步', '每周两练', '平时久坐，或停练后想慢慢找回节奏',
   '周一和周四练全身，两次之间留足恢复时间。先练稳坐站、推和拉，暂不增加负重。',
   '稳固靠背椅、墙面、轻阻力弹力带和固定点',
   '先按维持体重安排三餐。早餐试试燕麦、牛奶和鸡蛋，午晚餐各搭配主食、蔬菜和鱼肉或豆制品。',
   'LOW', 4, 'MAINTAIN', 'STEADY', 0, 0.00, 25,
   'FULL_BODY,REST,REST,FULL_BODY,REST,REST,REST', 10),
  ('plan_short_cut', '短时减脂', '25 分钟内', '工作日时间紧，能留出三个短时段',
   '两次全身力量之间穿插一次平地步行。力量课可在家完成，步行课可以安排在午休。',
   '稳固靠背椅、墙面、弹力带和固定点，另需平坦步道',
   '保留早餐。外卖选一份米饭、鱼肉或豆腐和一份蔬菜，酱汁另放。加班时提前备好酸奶或水果。',
   'LOW', 4, 'FAT_LOSS', 'BALANCED', 200, 0.20, 25,
   'FULL_BODY,REST,WALK,REST,FULL_BODY,REST,REST', 20),
  ('plan_balanced_cut', '稳步减脂', '力量＋有氧', '已有规律运动习惯，每周能安排四次训练',
   '两次全身抗阻、两次中等强度有氧。快走时以能交谈为宜，日常通勤步行也可计入活动量。',
   '靠背椅、墙面、弹力带和固定点，另需步道或椭圆机',
   '每餐安排蛋白质食物和蔬菜，主食可轮换米饭、薯类与杂粮。训练前后留一部分主食，避免饿着训练。',
   'MEDIUM', 4, 'FAT_LOSS', 'BALANCED', 300, 0.30, 35,
   'FULL_BODY,CARDIO,REST,FULL_BODY,REST,CARDIO,REST', 30),
  ('plan_home_strength', '居家力量塑形', '弹力带＋垫上', '想在家练力量和躯干控制，能做垫上动作',
   '每周两次全身力量、一次核心训练。用动作稳定性和同样阻力下的完成感受衡量进步。',
   '稳固靠背椅、墙面、弹力带和固定点、瑜伽垫',
   '这套方案有小幅热量缺口。把蛋、奶、豆、鱼肉分到三餐，训练后正常吃饭。持续饥饿或乏力时先复核摄入。',
   'MEDIUM', 4, 'RECOMP', 'BALANCED', 200, 0.25, 30,
   'FULL_BODY,REST,CORE,REST,FULL_BODY,REST,REST', 40),
  ('plan_split_gain', '上下肢增肌', '分化训练', '有抗阻经验，能安排四次力量训练和规律进餐',
   '上肢、下肢各练两次。记录主要动作的重量与用力感，动作质量稳定、恢复充分后再尝试小幅加重。',
   '哑铃、弹力带、训练凳、瑜伽垫和泡沫轴',
   '训练日与休息日都有热量盈余。三餐搭配主食和蛋白质食物，胃口小时把部分食物分到加餐。',
   'HIGH', 4, 'MUSCLE_GAIN', 'LEAN_SURPLUS', -200, -0.20, 42,
   'UPPER,LOWER,REST,UPPER,LOWER,STRETCH,REST', 50);

-- 课表循环四周。阶段给出手动练习重点和复盘条件，不暗示系统自动调整组数或营养预算。
INSERT INTO plan_template_phase (template_code, week_no, title, description)
VALUES
  ('plan_foundation', 1, '找到舒适幅度', '椅子靠墙放稳，确认弹力带固定牢靠。先试轻阻力，动作疼痛就停下。'),
  ('plan_foundation', 2, '看次日感受', '两次训练都记录当晚和次日的感受。若关节不适持续，暂停训练并就医。'),
  ('plan_foundation', 3, '稳定再加量', '能轻松完成且次日状态稳定，可在休息日加一小段散步。疲劳时保持原量。'),
  ('plan_foundation', 4, '复盘两次训练', '回看出勤和恢复。若仍常感疲劳，先检查睡眠和三餐，暂缓升级。'),
  ('plan_short_cut', 1, '锁定空档', '选两个能在家训练的时段，把一次步行留给午休。准备一份忙时也能吃的早餐。'),
  ('plan_short_cut', 2, '把午餐配齐', '连续记录几次外卖，查看是否常缺蔬菜或蛋白质，下一单只调整一项。'),
  ('plan_short_cut', 3, '练得从容', '步行时能完整说话就保持当前速度。赶不上课就休息，隔天不用补两堂。'),
  ('plan_short_cut', 4, '复盘忙碌日', '看哪一餐最容易漏、哪次课最难排。先调整时间，再决定是否增加训练频率。'),
  ('plan_balanced_cut', 1, '建立基线', '在相近条件下记录体重、腰围和训练感受。第一周先找合适的阻力和步速。'),
  ('plan_balanced_cut', 2, '稳定供能', '对比力量日和有氧日的饥饿感。下午容易饿，可把当天加餐留到训练前。'),
  ('plan_balanced_cut', 3, '只改一项', '动作稳定且恢复良好时，略增弹力带阻力或延长日常步行，选一项即可。'),
  ('plan_balanced_cut', 4, '看趋势和表现', '对比数周体重、腰围与力量表现。若力量下降且疲劳持续，先复核进食和恢复。'),
  ('plan_home_strength', 1, '先练控制', '用轻阻力熟悉推拉，保持自然呼吸。核心动作一旦无法控制就停下休息。'),
  ('plan_home_strength', 2, '重复好动作', '用同一条弹力带，观察最后几次动作能否保持稳定。记录三餐中的蛋白质来源。'),
  ('plan_home_strength', 3, '尝试小幅进阶', '若各组都能稳定完成，可试稍强的弹力带。需要借力时换回原阻力。'),
  ('plan_home_strength', 4, '对比动作质量', '用第一周的阻力再练一次，比较稳定性、呼吸和用力感，结合围度变化复盘。'),
  ('plan_split_gain', 1, '记录起始重量', '卧推和深蹲都从可控重量起步，每组结束时感觉还能做两三次。记录重量。'),
  ('plan_split_gain', 2, '复核恢复', '比较两次同部位训练的表现。若第二次明显吃力，先保持重量并检查进食与睡眠。'),
  ('plan_split_gain', 3, '逐项加重', '若动作稳定且还有余力，只给一个主动作小幅加重。动作变形就退回上次重量。'),
  ('plan_split_gain', 4, '决定下轮负荷', '比较起始重量、腰围和疲劳感。疲劳累积时先降低重量，恢复后再进阶。');

UPDATE plan_template
SET enabled = FALSE
WHERE code IN ('plan_gentle_cut', 'plan_knee_safe', 'plan_office_30', 'plan_home_tone', 'plan_lean_bulk');
