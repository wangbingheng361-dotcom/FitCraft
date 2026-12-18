-- 扩充系统食材库：在原型的 35 种之外新增 74 种（共 109 种），覆盖常见主食、家常菜、早餐、外卖套餐、水果、坚果、饮品与放纵食物。
-- 营养成分为每 100g 可食部：单一食材参考《中国食物成分表》与 USDA FoodData Central；家常菜与外卖套餐按常见做法估算，
-- 店家和做法不同差异较大，上线前请营养师复核。
-- 家常菜按主料归入现有换菜分组（如番茄炒蛋为蛋奶、宫保鸡丁为含脂蛋白）；整份的外卖、早餐为外食套餐；高油高钠、高糖的为放纵食物。
--
-- 排序改为按大类分段：主食 1000+、蛋白 2000+、蔬果 3000+、脂肪 4000+、外食套餐 5000+、饮品 6000+、放纵食物 7000+。
-- 原有食材保持原来的相对顺序，排在同类新食材之前；自定义食材的排序仍为 0，不受影响。

UPDATE food
SET sort_order = CASE code
                   WHEN 'brown_rice' THEN 1010
                   WHEN 'purple_potato' THEN 1020
                   WHEN 'oats' THEN 1030
                   WHEN 'whole_wheat_bread' THEN 1040
                   WHEN 'soba' THEN 1050
                   WHEN 'corn' THEN 1060
                   WHEN 'quinoa_rice' THEN 1070
                   WHEN 'white_rice' THEN 1080
                   WHEN 'bagel' THEN 1090
                   WHEN 'chicken_breast' THEN 2010
                   WHEN 'shrimp' THEN 2020
                   WHEN 'lean_beef' THEN 2030
                   WHEN 'salmon' THEN 2040
                   WHEN 'boiled_egg' THEN 2050
                   WHEN 'tofu' THEN 2060
                   WHEN 'greek_yogurt' THEN 2070
                   WHEN 'skim_milk' THEN 2080
                   WHEN 'whey_protein' THEN 2090
                   WHEN 'basa_fish' THEN 2100
                   WHEN 'broccoli' THEN 3010
                   WHEN 'spinach' THEN 3020
                   WHEN 'asparagus' THEN 3030
                   WHEN 'cherry_tomato' THEN 3040
                   WHEN 'cucumber' THEN 3050
                   WHEN 'mushrooms' THEN 3060
                   WHEN 'blueberry' THEN 3070
                   WHEN 'apple' THEN 3080
                   WHEN 'avocado' THEN 4010
                   WHEN 'mixed_nuts' THEN 4020
                   WHEN 'olive_oil' THEN 4030
                   WHEN 'poke_bowl' THEN 5010
                   WHEN 'malatang_clean' THEN 5020
                   WHEN 'black_coffee' THEN 6010
                   WHEN 'milk_tea' THEN 7010
                   WHEN 'fried_chicken' THEN 7020
  END
WHERE owner_user_id IS NULL
  AND code IN ('brown_rice', 'purple_potato', 'oats', 'whole_wheat_bread', 'soba', 'corn', 'quinoa_rice',
               'white_rice', 'bagel', 'chicken_breast', 'shrimp', 'lean_beef', 'salmon', 'boiled_egg', 'tofu',
               'greek_yogurt', 'skim_milk', 'whey_protein', 'basa_fish', 'broccoli', 'spinach', 'asparagus',
               'cherry_tomato', 'cucumber', 'mushrooms', 'blueberry', 'apple', 'avocado', 'mixed_nuts', 'olive_oil',
               'poke_bowl', 'malatang_clean', 'black_coffee', 'milk_tea', 'fried_chicken');

INSERT INTO food (code, name, category, swap_group, energy_kcal, protein_g, carbs_g, fat_g, fiber_g, sodium_mg,
                  glycemic_index, default_grams, hand_portion, tags, warning, sort_order)
VALUES
  -- 主食碳水
  ('multigrain_rice', '杂粮饭', 'CARB', 'STAPLE', 121, 3.0, 25.6, 0.7, 1.6, 3, 'MID', 150, '1拳', '粗细搭配,饱腹', NULL, 1100),
  ('sweet_potato', '蒸红薯', 'CARB', 'STAPLE', 99, 1.1, 24.7, 0.2, 1.6, 29, 'MID', 150, '1个中等', '粗粮,高纤', NULL, 1110),
  ('yam', '蒸山药', 'CARB', 'STAPLE', 57, 1.9, 12.4, 0.2, 0.8, 19, 'LOW', 150, '1段', '低脂,养胃', NULL, 1120),
  ('taro', '蒸芋头', 'CARB', 'STAPLE', 81, 2.2, 18.1, 0.2, 1.0, 33, 'MID', 150, '2个小芋头', '软糯,饱腹', NULL, 1130),
  ('boiled_potato', '水煮土豆', 'CARB', 'STAPLE', 77, 2.0, 17.2, 0.2, 0.7, 3, 'HIGH', 150, '1个中等', '饱腹,低脂', NULL, 1140),
  ('pasta', '意大利面(熟)', 'CARB', 'STAPLE', 158, 5.8, 30.9, 0.9, 1.8, 1, 'LOW', 150, '1小盘', '低GI,西餐', NULL, 1150),
  ('cooked_noodles', '煮面条', 'CARB', 'STAPLE', 110, 3.6, 23.0, 0.5, 0.8, 60, 'MID', 200, '1碗', '面食,家常', NULL, 1160),
  ('millet_porridge', '小米粥', 'CARB', 'STAPLE', 46, 1.4, 8.4, 0.7, 0.3, 4, 'MID', 300, '1碗', '养胃,早餐', NULL, 1170),
  ('rice_porridge', '白米粥', 'CARB', 'STAPLE', 46, 1.1, 9.9, 0.3, 0.1, 3, 'HIGH', 300, '1碗', '易消化,高GI', NULL, 1180),
  ('steamed_bun', '白馒头', 'CARB', 'STAPLE_DRY', 223, 7.0, 47.0, 1.1, 1.3, 165, 'HIGH', 100, '1个', '面食,早餐', NULL, 1190),
  ('whole_wheat_bun', '全麦馒头', 'CARB', 'STAPLE_DRY', 221, 8.5, 44.0, 1.5, 4.5, 150, 'MID', 100, '1个', '高纤,面食', NULL, 1200),
  ('soda_crackers', '苏打饼干', 'CARB', 'STAPLE_DRY', 408, 8.4, 76.2, 7.7, 2.0, 312, 'HIGH', 25, '4片', '便携,加餐', NULL, 1210),

  -- 优质蛋白（含按主料归类的家常菜）
  ('tea_egg', '茶叶蛋', 'PROTEIN', 'EGG_DAIRY', 146, 12.8, 1.9, 9.7, 0.0, 350, 'LOW', 50, '1个', '便利店,快手', NULL, 2110),
  ('steamed_egg', '鸡蛋羹', 'PROTEIN', 'EGG_DAIRY', 60, 5.0, 0.8, 4.0, 0.0, 150, 'LOW', 150, '1碗', '嫩滑,易消化', NULL, 2120),
  ('fried_egg', '煎荷包蛋', 'PROTEIN', 'EGG_DAIRY', 191, 13.6, 0.8, 14.8, 0.0, 207, 'LOW', 50, '1个', '家常,含油', NULL, 2130),
  ('tomato_egg', '番茄炒蛋', 'PROTEIN', 'EGG_DAIRY', 97, 4.8, 4.6, 6.5, 0.6, 280, 'LOW', 200, '半盘', '家常菜,下饭', NULL, 2140),
  ('whole_milk', '全脂纯牛奶', 'PROTEIN', 'EGG_DAIRY', 65, 3.3, 5.0, 3.6, 0.0, 43, 'LOW', 250, '1盒', '补钙,早餐', NULL, 2150),
  ('soy_milk', '无糖豆浆', 'PROTEIN', 'EGG_DAIRY', 31, 3.0, 1.2, 1.6, 0.4, 3, 'LOW', 300, '1杯', '植物蛋白,早餐', NULL, 2160),
  ('plain_yogurt', '原味酸奶(含糖)', 'PROTEIN', 'EGG_DAIRY', 72, 2.5, 9.3, 2.7, 0.0, 40, 'LOW', 200, '1杯', '含糖,益生菌', NULL, 2170),
  ('sea_bass', '清蒸鲈鱼', 'PROTEIN', 'LEAN_PROTEIN', 105, 18.6, 0.0, 3.4, 0.0, 250, 'LOW', 150, '半条', '低脂,优质蛋白', NULL, 2180),
  ('canned_tuna', '水浸金枪鱼罐头', 'PROTEIN', 'LEAN_PROTEIN', 116, 25.5, 0.0, 0.8, 0.0, 340, 'LOW', 80, '半罐', '便携,高蛋白', NULL, 2190),
  ('chicken_sausage', '即食鸡胸肉肠', 'PROTEIN', 'LEAN_PROTEIN', 120, 18.0, 6.0, 2.5, 0.0, 750, 'LOW', 60, '1根', '便利店,偏咸', NULL, 2200),
  ('dried_tofu', '卤豆干', 'PROTEIN', 'LEAN_PROTEIN', 143, 16.2, 11.5, 3.6, 0.8, 600, 'LOW', 80, '2块', '植物蛋白,便携', NULL, 2210),
  ('edamame', '盐水毛豆', 'PROTEIN', 'LEAN_PROTEIN', 131, 13.1, 10.5, 5.0, 4.0, 120, 'LOW', 100, '1小碗', '植物蛋白,高纤', NULL, 2220),
  ('braised_chicken_leg', '卤鸡腿(去皮)', 'PROTEIN', 'FATTY_PROTEIN', 170, 23.5, 1.5, 7.8, 0.0, 450, 'LOW', 120, '1个鸡腿', '高蛋白,外卖常见', NULL, 2230),
  ('beef_steak', '煎牛排', 'PROTEIN', 'FATTY_PROTEIN', 199, 26.0, 0.0, 10.5, 0.0, 60, 'LOW', 150, '1掌心', '高蛋白,补铁', NULL, 2240),
  ('pepper_pork', '青椒肉丝', 'PROTEIN', 'FATTY_PROTEIN', 139, 9.5, 4.5, 9.0, 1.0, 380, 'LOW', 200, '半盘', '家常菜,下饭', NULL, 2250),
  ('kung_pao_chicken', '宫保鸡丁', 'PROTEIN', 'FATTY_PROTEIN', 178, 12.5, 8.0, 10.5, 1.0, 520, 'LOW', 200, '半盘', '家常菜,偏咸', NULL, 2260),
  ('mapo_tofu', '麻婆豆腐', 'PROTEIN', 'FATTY_PROTEIN', 125, 7.5, 4.5, 8.5, 0.5, 450, 'LOW', 200, '半盘', '家常菜,偏辣', NULL, 2270),

  -- 蔬果纤维
  ('bok_choy', '清炒小白菜', 'VEGGIE', 'GREEN_VEG', 45, 1.5, 3.2, 3.0, 1.1, 190, 'LOW', 150, '2捧', '家常,高纤', NULL, 3090),
  ('zucchini', '清炒西葫芦', 'VEGGIE', 'GREEN_VEG', 42, 0.8, 3.8, 2.6, 0.6, 170, 'LOW', 150, '1盘', '家常,低卡', NULL, 3100),
  ('bean_sprouts', '清炒豆芽', 'VEGGIE', 'GREEN_VEG', 44, 2.1, 2.9, 2.8, 0.8, 160, 'LOW', 150, '1盘', '脆爽,低卡', NULL, 3110),
  ('black_fungus', '凉拌木耳', 'VEGGIE', 'GREEN_VEG', 46, 1.5, 6.0, 1.8, 2.6, 260, 'LOW', 100, '1小碟', '高纤,凉菜', NULL, 3120),
  ('pumpkin', '蒸南瓜', 'VEGGIE', 'FRUIT_VEG', 23, 0.7, 5.3, 0.1, 0.8, 1, 'HIGH', 200, '2块', '低卡,饱腹', NULL, 3130),
  ('tomato', '西红柿', 'VEGGIE', 'FRUIT_VEG', 19, 0.9, 4.0, 0.2, 0.5, 5, 'LOW', 200, '1个大的', '即食,低卡', NULL, 3140),
  ('carrot', '胡萝卜', 'VEGGIE', 'FRUIT_VEG', 39, 1.0, 8.8, 0.2, 1.1, 71, 'LOW', 100, '1根', '护眼,即食', NULL, 3150),
  ('banana', '香蕉', 'VEGGIE', 'FRUIT_VEG', 93, 1.4, 22.0, 0.2, 1.2, 1, 'LOW', 120, '1根', '练前补能,便利店', NULL, 3160),
  ('orange', '橙子', 'VEGGIE', 'FRUIT_VEG', 48, 0.8, 11.1, 0.2, 0.6, 1, 'LOW', 200, '1个', '维C,饱腹', NULL, 3170),
  ('kiwi', '猕猴桃', 'VEGGIE', 'FRUIT_VEG', 61, 0.8, 14.5, 0.6, 2.6, 10, 'LOW', 100, '1个', '维C,高纤', NULL, 3180),
  ('strawberry', '草莓', 'VEGGIE', 'FRUIT_VEG', 32, 1.0, 7.1, 0.2, 1.1, 4, 'LOW', 150, '约10颗', '低卡,维C', NULL, 3190),
  ('grapes', '葡萄', 'VEGGIE', 'FRUIT_VEG', 44, 0.5, 10.3, 0.2, 0.4, 1, 'MID', 120, '1小串', '加餐,便携', NULL, 3200),
  ('watermelon', '西瓜', 'VEGGIE', 'FRUIT_VEG', 26, 0.6, 5.8, 0.1, 0.3, 3, 'HIGH', 250, '1大块', '解渴,高GI', NULL, 3210),

  -- 优质脂肪
  ('peanuts', '原味烤花生', 'FAT', 'HEALTHY_FAT', 595, 24.5, 21.0, 46.0, 6.3, 6, 'LOW', 20, '1小把', '优质脂,便携', NULL, 4040),
  ('walnuts', '核桃', 'FAT', 'HEALTHY_FAT', 646, 14.9, 19.1, 58.8, 9.5, 6, 'LOW', 15, '2~3个', 'Omega-3,坚果', NULL, 4050),
  ('almonds', '原味巴旦木', 'FAT', 'HEALTHY_FAT', 579, 21.2, 21.6, 49.9, 12.5, 1, 'LOW', 20, '1小把', '维E,高纤', NULL, 4060),
  ('peanut_butter', '无糖花生酱', 'FAT', 'HEALTHY_FAT', 588, 25.1, 19.6, 50.4, 6.0, 17, 'LOW', 15, '1汤匙', '涂抹,优质脂', NULL, 4070),

  -- 外食套餐（外卖、早餐与便利店）
  ('hot_dry_noodles', '热干面', 'DINING', 'MEAL_BOX', 211, 6.0, 30.0, 7.5, 1.5, 520, 'MID', 250, '1碗', '武汉早餐,芝麻酱', NULL, 5030),
  ('pork_dumplings', '猪肉水饺', 'DINING', 'MEAL_BOX', 228, 8.5, 27.0, 9.5, 1.2, 480, 'MID', 250, '约14个', '家常,速冻常备', NULL, 5040),
  ('shaxian_chicken_rice', '沙县鸡腿饭', 'DINING', 'MEAL_BOX', 172, 8.0, 22.0, 5.8, 0.6, 380, 'HIGH', 450, '1份', '外卖,米饭套餐', NULL, 5050),
  ('huangmen_chicken_rice', '黄焖鸡米饭', 'DINING', 'MEAL_BOX', 162, 8.5, 18.5, 6.0, 0.5, 420, 'HIGH', 500, '1份', '外卖,偏咸', NULL, 5060),
  ('beef_noodle_soup', '兰州牛肉面', 'DINING', 'MEAL_BOX', 90, 4.0, 14.0, 2.0, 0.5, 380, 'MID', 550, '1大碗', '汤面,偏咸', NULL, 5070),
  ('wonton_soup', '鲜肉小馄饨', 'DINING', 'MEAL_BOX', 91, 4.5, 11.5, 3.0, 0.3, 350, 'MID', 400, '1碗', '早餐,汤品', NULL, 5080),
  ('pork_bun', '猪肉包子', 'DINING', 'MEAL_BOX', 230, 8.5, 31.0, 8.0, 1.0, 380, 'MID', 100, '1个大包', '早餐,面食', NULL, 5090),
  ('veggie_bun', '素菜包子', 'DINING', 'MEAL_BOX', 181, 5.5, 32.0, 3.5, 1.8, 300, 'MID', 100, '1个大包', '早餐,素馅', NULL, 5100),
  ('jianbing', '煎饼果子', 'DINING', 'MEAL_BOX', 229, 7.5, 29.5, 9.0, 1.0, 380, 'MID', 200, '1套', '早餐,街边', NULL, 5110),
  ('century_egg_congee', '皮蛋瘦肉粥', 'DINING', 'MEAL_BOX', 60, 3.0, 9.0, 1.3, 0.1, 250, 'HIGH', 400, '1碗', '早餐,易消化', NULL, 5120),
  ('shrimp_rice_roll', '鲜虾肠粉', 'DINING', 'MEAL_BOX', 120, 4.5, 20.0, 2.5, 0.3, 300, 'HIGH', 250, '1份', '广式早茶,清淡', NULL, 5130),
  ('tuna_onigiri', '金枪鱼饭团', 'DINING', 'MEAL_BOX', 188, 5.0, 33.0, 4.0, 0.5, 380, 'HIGH', 110, '1个', '便利店,快手', NULL, 5140),
  ('salmon_sushi', '三文鱼寿司', 'DINING', 'MEAL_BOX', 149, 6.0, 25.0, 2.8, 0.3, 380, 'HIGH', 200, '约6贯', '日料,外食', NULL, 5150),
  ('chicken_salad', '鸡胸肉沙拉', 'DINING', 'MEAL_BOX', 85, 9.0, 5.5, 3.0, 1.8, 200, 'LOW', 350, '1碗', '轻食,外食优选', NULL, 5160),

  -- 饮品
  ('oolong_tea', '无糖乌龙茶', 'DINING', 'DRINK', 0, 0.0, 0.0, 0.0, 0.0, 10, 'LOW', 500, '1瓶', '0卡,解腻', NULL, 6020),
  ('latte', '无糖拿铁', 'DINING', 'DRINK', 48, 2.6, 3.8, 2.5, 0.0, 40, 'LOW', 350, '1中杯', '提神,含奶', NULL, 6030),
  ('coconut_water', '椰子水', 'DINING', 'DRINK', 19, 0.7, 3.7, 0.2, 1.1, 105, 'LOW', 330, '1瓶', '补电解质,练后', NULL, 6040),
  ('orange_juice', '鲜榨橙汁', 'DINING', 'DRINK', 45, 0.7, 10.4, 0.2, 0.2, 1, 'MID', 300, '1杯', '维C,糖分偏高', NULL, 6050),
  ('zero_cola', '零度可乐', 'DINING', 'DRINK', 0, 0.0, 0.0, 0.0, 0.0, 10, 'LOW', 330, '1罐', '0卡,代糖', NULL, 6060),

  -- 放纵食物
  ('youtiao', '油条', 'DINING', 'INDULGE', 386, 6.9, 51.0, 17.6, 0.9, 585, 'HIGH', 50, '1根', '油炸,早餐', 'HIGH_FAT_SODIUM', 7030),
  ('braised_pork', '红烧肉', 'DINING', 'INDULGE', 358, 11.0, 6.5, 32.0, 0.0, 520, 'LOW', 150, '5~6块', '高脂,高钠', 'HIGH_FAT_SODIUM', 7040),
  ('spicy_hot_pot', '麻辣香锅', 'DINING', 'INDULGE', 164, 7.0, 7.0, 12.0, 1.5, 700, 'MID', 400, '1份', '重油,高钠', 'HIGH_FAT_SODIUM', 7050),
  ('lamb_skewers', '烤羊肉串', 'DINING', 'INDULGE', 231, 20.0, 3.0, 15.5, 0.0, 650, 'LOW', 100, '约5串', '夜宵,高盐', 'HIGH_FAT_SODIUM', 7060),
  ('luosifen', '螺蛳粉', 'DINING', 'INDULGE', 110, 3.0, 14.5, 4.5, 0.8, 650, 'MID', 500, '1碗', '重口,高钠', 'HIGH_FAT_SODIUM', 7070),
  ('chicken_burger', '香辣鸡腿堡', 'DINING', 'INDULGE', 250, 11.5, 24.0, 12.0, 1.0, 520, 'MID', 200, '1个', '快餐,高油', 'HIGH_FAT_SODIUM', 7080),
  ('french_fries', '炸薯条', 'DINING', 'INDULGE', 312, 3.4, 41.4, 14.7, 3.8, 210, 'HIGH', 110, '1中份', '油炸,快餐', 'HIGH_FAT_SODIUM', 7090),
  ('cream_cake', '奶油蛋糕', 'DINING', 'INDULGE', 378, 7.2, 56.5, 13.9, 0.6, 80, 'HIGH', 80, '1小块', '高糖,甜点', 'ADDED_SUGAR', 7100),
  ('cola', '含糖可乐', 'DINING', 'INDULGE', 43, 0.0, 10.6, 0.0, 0.0, 4, 'HIGH', 330, '1罐', '含糖饮料', 'ADDED_SUGAR', 7110);
