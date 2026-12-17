-- 饮食参考数据：来自原型 data.js 的 MEAL_INSPIRATIONS（8 个场景餐食灵感）与 EATING_OUT_GUIDE（4 个外食场景）。
-- 灵感里的食材克重是原型给出的固定搭配，填入某一餐后用户可再调整。

INSERT INTO meal_inspiration (code, meal_slot, scene, title, sort_order)
VALUES
  ('quick_b', 'BREAKFAST', '居家5分钟', '燕麦酸奶蓝莓碗', 10),
  ('cvs_b', 'BREAKFAST', '便利店通勤', '全麦吐司蛋奶组合', 20),
  ('beef_l', 'LUNCH', '告别鸡胸肉', '卤牛腱紫薯杂菌盘', 30),
  ('salmon_l', 'LUNCH', '抗炎优质脂', '三文鱼糙米牛油果碗', 40),
  ('takeout_l', 'LUNCH', '外卖友好', '清汤自选麻辣烫控卡搭', 50),
  ('shrimp_d', 'DINNER', '高饱腹低脂', '白灼鲜虾荞麦面', 60),
  ('fish_d', 'DINNER', '清淡排水肿', '巴沙鱼北豆腐芦笋盘', 70),
  ('snack_a', 'SNACK', '下午防馋', '酸奶坚果脆苹果', 80);

INSERT INTO meal_inspiration_item (inspiration_code, food_code, grams, sort_order)
VALUES
  ('quick_b', 'oats', 40, 0),
  ('quick_b', 'greek_yogurt', 150, 1),
  ('quick_b', 'blueberry', 70, 2),
  ('quick_b', 'boiled_egg', 50, 3),
  ('cvs_b', 'whole_wheat_bread', 70, 0),
  ('cvs_b', 'boiled_egg', 100, 1),
  ('cvs_b', 'skim_milk', 250, 2),
  ('cvs_b', 'cherry_tomato', 100, 3),
  ('beef_l', 'purple_potato', 150, 0),
  ('beef_l', 'lean_beef', 130, 1),
  ('beef_l', 'mushrooms', 160, 2),
  ('beef_l', 'spinach', 120, 3),
  ('salmon_l', 'brown_rice', 140, 0),
  ('salmon_l', 'salmon', 130, 1),
  ('salmon_l', 'broccoli', 150, 2),
  ('salmon_l', 'avocado', 50, 3),
  ('takeout_l', 'malatang_clean', 420, 0),
  ('takeout_l', 'boiled_egg', 50, 1),
  ('shrimp_d', 'soba', 130, 0),
  ('shrimp_d', 'shrimp', 160, 1),
  ('shrimp_d', 'broccoli', 160, 2),
  ('shrimp_d', 'cucumber', 120, 3),
  ('fish_d', 'corn', 120, 0),
  ('fish_d', 'basa_fish', 150, 1),
  ('fish_d', 'tofu', 120, 2),
  ('fish_d', 'asparagus', 160, 3),
  ('snack_a', 'greek_yogurt', 120, 0),
  ('snack_a', 'mixed_nuts', 15, 1),
  ('snack_a', 'apple', 120, 2);

INSERT INTO eating_out_guide (scene, recommended, moderate, avoid, sort_order)
VALUES
  ('麻辣烫 / 冒菜', '番茄或菌汤底、瘦牛肉、虾滑、豆腐、魔芋丝、大量绿叶菜与菌菇', '玉米、土豆片、粉丝（三选一）', '油面筋、炸腐竹、厚麻酱、喝红油汤', 10),
  ('便利店', '即食鸡胸/卤牛肉、茶叶蛋、甜玉米、无糖酸奶、关东煮萝卜海带、冰美式', '金枪鱼三明治、全麦饭团', '肉松小贝、厚沙拉酱吐司、烤肠、含糖奶茶', 20),
  ('火锅聚餐', '清汤/番茄锅、吊龙、鲜虾、鱼片、毛肚、冬瓜生菜；醋+蒜泥+小米辣蘸料', '冻豆腐、山药、宽粉（先肉菜后主食）', '高脂肥牛卷、午餐肉、大半碗香油、炸酥肉', 30),
  ('轻食 / 快餐', '油醋汁分装蘸取；快餐选去皮鸡鸭腿饭（少饭）+青菜+蒸蛋', '凯撒酱/千岛酱减半', '全淋沙拉酱、炸鸡排拌面、重油盖浇饭', 40);
