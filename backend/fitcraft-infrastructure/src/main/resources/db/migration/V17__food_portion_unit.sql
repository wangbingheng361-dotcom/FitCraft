-- 份量单位：用户可以不称重，按“一拳米饭、两个苹果”记录，系统按每个单位约合的克重换算营养。
-- 份量描述（如 1拳、约1.5拳、半个）改由领域模型按实际克重生成，不再存固定文本；
-- hand_portion 暂时保留为可空列，让滚动发布期间仍在运行的旧版本能读写，下个版本删除。
--
-- 系统食材的单位沿用原来的手掌法与家常量词，每单位克重取推荐单份除以份数，保证推荐单份正好是整份或半份：
-- 如虾仁 12只 160g 记为每只 13.33g，水饺 14个 250g 记为每个 17.86g。白米饭与其它米饭统一按“拳”记（1拳约 150g）。
-- 橄榄油的推荐单份由 8g 改为 10g（1瓷勺）：原来低于单份克重下限 10g，从食材库添加时会被拒绝。

ALTER TABLE food
  ADD COLUMN portion_unit       VARCHAR(8)    NULL COMMENT '份量单位，如 拳、个、碗' AFTER default_grams,
  ADD COLUMN portion_unit_grams DECIMAL(6, 2) NULL COMMENT '每个份量单位约合的克重 g' AFTER portion_unit,
  MODIFY COLUMN hand_portion VARCHAR(16) NULL COMMENT '已废弃：份量描述改由 portion_unit 按克重生成，下个版本删除';

UPDATE food
SET default_grams = 10
WHERE owner_user_id IS NULL
  AND code = 'olive_oil';

UPDATE food
SET portion_unit       = CASE code
                      WHEN 'brown_rice' THEN '拳'
                      WHEN 'purple_potato' THEN '个'
                      WHEN 'oats' THEN '平勺'
                      WHEN 'whole_wheat_bread' THEN '片'
                      WHEN 'soba' THEN '小碗'
                      WHEN 'corn' THEN '根'
                      WHEN 'quinoa_rice' THEN '拳'
                      WHEN 'white_rice' THEN '拳'
                      WHEN 'bagel' THEN '个'
                      WHEN 'chicken_breast' THEN '掌心'
                      WHEN 'shrimp' THEN '只'
                      WHEN 'lean_beef' THEN '掌心'
                      WHEN 'salmon' THEN '掌心'
                      WHEN 'boiled_egg' THEN '个'
                      WHEN 'tofu' THEN '块'
                      WHEN 'greek_yogurt' THEN '小杯'
                      WHEN 'skim_milk' THEN '盒'
                      WHEN 'whey_protein' THEN '勺'
                      WHEN 'basa_fish' THEN '块'
                      WHEN 'broccoli' THEN '捧'
                      WHEN 'spinach' THEN '捧'
                      WHEN 'asparagus' THEN '把'
                      WHEN 'cherry_tomato' THEN '颗'
                      WHEN 'cucumber' THEN '根'
                      WHEN 'mushrooms' THEN '盘'
                      WHEN 'blueberry' THEN '小盒'
                      WHEN 'apple' THEN '个'
                      WHEN 'avocado' THEN '个'
                      WHEN 'mixed_nuts' THEN '小把'
                      WHEN 'olive_oil' THEN '瓷勺'
                      WHEN 'poke_bowl' THEN '碗'
                      WHEN 'malatang_clean' THEN '大碗'
                      WHEN 'black_coffee' THEN '中杯'
                      WHEN 'milk_tea' THEN '大杯'
                      WHEN 'fried_chicken' THEN '只'
                      WHEN 'multigrain_rice' THEN '拳'
                      WHEN 'sweet_potato' THEN '个'
                      WHEN 'yam' THEN '段'
                      WHEN 'taro' THEN '个'
                      WHEN 'boiled_potato' THEN '个'
                      WHEN 'pasta' THEN '小盘'
                      WHEN 'cooked_noodles' THEN '碗'
                      WHEN 'millet_porridge' THEN '碗'
                      WHEN 'rice_porridge' THEN '碗'
                      WHEN 'steamed_bun' THEN '个'
                      WHEN 'whole_wheat_bun' THEN '个'
                      WHEN 'soda_crackers' THEN '片'
                      WHEN 'tea_egg' THEN '个'
                      WHEN 'steamed_egg' THEN '碗'
                      WHEN 'fried_egg' THEN '个'
                      WHEN 'tomato_egg' THEN '盘'
                      WHEN 'whole_milk' THEN '盒'
                      WHEN 'soy_milk' THEN '杯'
                      WHEN 'plain_yogurt' THEN '杯'
                      WHEN 'sea_bass' THEN '条'
                      WHEN 'canned_tuna' THEN '罐'
                      WHEN 'chicken_sausage' THEN '根'
                      WHEN 'dried_tofu' THEN '块'
                      WHEN 'edamame' THEN '小碗'
                      WHEN 'braised_chicken_leg' THEN '个'
                      WHEN 'beef_steak' THEN '掌心'
                      WHEN 'pepper_pork' THEN '盘'
                      WHEN 'kung_pao_chicken' THEN '盘'
                      WHEN 'mapo_tofu' THEN '盘'
                      WHEN 'bok_choy' THEN '捧'
                      WHEN 'zucchini' THEN '盘'
                      WHEN 'bean_sprouts' THEN '盘'
                      WHEN 'black_fungus' THEN '小碟'
                      WHEN 'pumpkin' THEN '块'
                      WHEN 'tomato' THEN '个'
                      WHEN 'carrot' THEN '根'
                      WHEN 'banana' THEN '根'
                      WHEN 'orange' THEN '个'
                      WHEN 'kiwi' THEN '个'
                      WHEN 'strawberry' THEN '颗'
                      WHEN 'grapes' THEN '小串'
                      WHEN 'watermelon' THEN '大块'
                      WHEN 'peanuts' THEN '小把'
                      WHEN 'walnuts' THEN '个'
                      WHEN 'almonds' THEN '小把'
                      WHEN 'peanut_butter' THEN '汤匙'
                      WHEN 'hot_dry_noodles' THEN '碗'
                      WHEN 'pork_dumplings' THEN '个'
                      WHEN 'shaxian_chicken_rice' THEN '份'
                      WHEN 'huangmen_chicken_rice' THEN '份'
                      WHEN 'beef_noodle_soup' THEN '大碗'
                      WHEN 'wonton_soup' THEN '碗'
                      WHEN 'pork_bun' THEN '个'
                      WHEN 'veggie_bun' THEN '个'
                      WHEN 'jianbing' THEN '套'
                      WHEN 'century_egg_congee' THEN '碗'
                      WHEN 'shrimp_rice_roll' THEN '份'
                      WHEN 'tuna_onigiri' THEN '个'
                      WHEN 'salmon_sushi' THEN '贯'
                      WHEN 'chicken_salad' THEN '碗'
                      WHEN 'oolong_tea' THEN '瓶'
                      WHEN 'latte' THEN '中杯'
                      WHEN 'coconut_water' THEN '瓶'
                      WHEN 'orange_juice' THEN '杯'
                      WHEN 'zero_cola' THEN '罐'
                      WHEN 'youtiao' THEN '根'
                      WHEN 'braised_pork' THEN '块'
                      WHEN 'spicy_hot_pot' THEN '份'
                      WHEN 'lamb_skewers' THEN '串'
                      WHEN 'luosifen' THEN '碗'
                      WHEN 'chicken_burger' THEN '个'
                      WHEN 'french_fries' THEN '中份'
                      WHEN 'cream_cake' THEN '小块'
                      WHEN 'cola' THEN '罐'
  END,
    portion_unit_grams = CASE code
                            WHEN 'brown_rice' THEN 150
                            WHEN 'purple_potato' THEN 150
                            WHEN 'oats' THEN 11.25
                            WHEN 'whole_wheat_bread' THEN 35
                            WHEN 'soba' THEN 160
                            WHEN 'corn' THEN 150
                            WHEN 'quinoa_rice' THEN 140
                            WHEN 'white_rice' THEN 150
                            WHEN 'bagel' THEN 85
                            WHEN 'chicken_breast' THEN 150
                            WHEN 'shrimp' THEN 13.33
                            WHEN 'lean_beef' THEN 120
                            WHEN 'salmon' THEN 130
                            WHEN 'boiled_egg' THEN 50
                            WHEN 'tofu' THEN 80
                            WHEN 'greek_yogurt' THEN 150
                            WHEN 'skim_milk' THEN 250
                            WHEN 'whey_protein' THEN 30
                            WHEN 'basa_fish' THEN 150
                            WHEN 'broccoli' THEN 75
                            WHEN 'spinach' THEN 75
                            WHEN 'asparagus' THEN 150
                            WHEN 'cherry_tomato' THEN 15
                            WHEN 'cucumber' THEN 150
                            WHEN 'mushrooms' THEN 150
                            WHEN 'blueberry' THEN 80
                            WHEN 'apple' THEN 180
                            WHEN 'avocado' THEN 120
                            WHEN 'mixed_nuts' THEN 20
                            WHEN 'olive_oil' THEN 10
                            WHEN 'poke_bowl' THEN 380
                            WHEN 'malatang_clean' THEN 450
                            WHEN 'black_coffee' THEN 350
                            WHEN 'milk_tea' THEN 500
                            WHEN 'fried_chicken' THEN 180
                            WHEN 'multigrain_rice' THEN 150
                            WHEN 'sweet_potato' THEN 150
                            WHEN 'yam' THEN 150
                            WHEN 'taro' THEN 75
                            WHEN 'boiled_potato' THEN 150
                            WHEN 'pasta' THEN 150
                            WHEN 'cooked_noodles' THEN 200
                            WHEN 'millet_porridge' THEN 300
                            WHEN 'rice_porridge' THEN 300
                            WHEN 'steamed_bun' THEN 100
                            WHEN 'whole_wheat_bun' THEN 100
                            WHEN 'soda_crackers' THEN 6.25
                            WHEN 'tea_egg' THEN 50
                            WHEN 'steamed_egg' THEN 150
                            WHEN 'fried_egg' THEN 50
                            WHEN 'tomato_egg' THEN 400
                            WHEN 'whole_milk' THEN 250
                            WHEN 'soy_milk' THEN 300
                            WHEN 'plain_yogurt' THEN 200
                            WHEN 'sea_bass' THEN 300
                            WHEN 'canned_tuna' THEN 160
                            WHEN 'chicken_sausage' THEN 60
                            WHEN 'dried_tofu' THEN 40
                            WHEN 'edamame' THEN 100
                            WHEN 'braised_chicken_leg' THEN 120
                            WHEN 'beef_steak' THEN 150
                            WHEN 'pepper_pork' THEN 400
                            WHEN 'kung_pao_chicken' THEN 400
                            WHEN 'mapo_tofu' THEN 400
                            WHEN 'bok_choy' THEN 75
                            WHEN 'zucchini' THEN 150
                            WHEN 'bean_sprouts' THEN 150
                            WHEN 'black_fungus' THEN 100
                            WHEN 'pumpkin' THEN 100
                            WHEN 'tomato' THEN 200
                            WHEN 'carrot' THEN 100
                            WHEN 'banana' THEN 120
                            WHEN 'orange' THEN 200
                            WHEN 'kiwi' THEN 100
                            WHEN 'strawberry' THEN 15
                            WHEN 'grapes' THEN 120
                            WHEN 'watermelon' THEN 250
                            WHEN 'peanuts' THEN 20
                            WHEN 'walnuts' THEN 6
                            WHEN 'almonds' THEN 20
                            WHEN 'peanut_butter' THEN 15
                            WHEN 'hot_dry_noodles' THEN 250
                            WHEN 'pork_dumplings' THEN 17.86
                            WHEN 'shaxian_chicken_rice' THEN 450
                            WHEN 'huangmen_chicken_rice' THEN 500
                            WHEN 'beef_noodle_soup' THEN 550
                            WHEN 'wonton_soup' THEN 400
                            WHEN 'pork_bun' THEN 100
                            WHEN 'veggie_bun' THEN 100
                            WHEN 'jianbing' THEN 200
                            WHEN 'century_egg_congee' THEN 400
                            WHEN 'shrimp_rice_roll' THEN 250
                            WHEN 'tuna_onigiri' THEN 110
                            WHEN 'salmon_sushi' THEN 33.33
                            WHEN 'chicken_salad' THEN 350
                            WHEN 'oolong_tea' THEN 500
                            WHEN 'latte' THEN 350
                            WHEN 'coconut_water' THEN 330
                            WHEN 'orange_juice' THEN 300
                            WHEN 'zero_cola' THEN 330
                            WHEN 'youtiao' THEN 50
                            WHEN 'braised_pork' THEN 25
                            WHEN 'spicy_hot_pot' THEN 400
                            WHEN 'lamb_skewers' THEN 20
                            WHEN 'luosifen' THEN 500
                            WHEN 'chicken_burger' THEN 200
                            WHEN 'french_fries' THEN 110
                            WHEN 'cream_cake' THEN 80
                            WHEN 'cola' THEN 330
  END
WHERE owner_user_id IS NULL;

-- 自定义食材：原来填的是“1根”“1包”这类一个单位的描述时取出单位，1个单位即推荐单份；其余（含默认的“约 N g”）记为 1份。
UPDATE food
SET portion_unit       = CASE
                           WHEN hand_portion REGEXP '^1[^0-9.~约克gG]{1,4}$' THEN SUBSTRING(hand_portion, 2)
                           ELSE '份'
  END,
    portion_unit_grams = default_grams
WHERE owner_user_id IS NOT NULL;

-- 补齐后改为必填：如有系统食材漏配单位，这里会失败而不是带着空值上线。
ALTER TABLE food
  MODIFY COLUMN portion_unit       VARCHAR(8)    NOT NULL COMMENT '份量单位，如 拳、个、碗',
  MODIFY COLUMN portion_unit_grams DECIMAL(6, 2) NOT NULL COMMENT '每个份量单位约合的克重 g';
