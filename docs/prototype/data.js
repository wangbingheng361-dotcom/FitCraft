/**
 * 轻塑 FitCraft — 领域数据层 (v2.0 练吃一体化 + 7日周计划)
 * 零 emoji、精简文案、真实营养与可执行训练课表库
 */

const FOOD_DB = [
  // 主食碳水
  { id: 'brown_rice', name: '糙米饭', category: 'carb', swapGroup: 'staple', kcal: 116, protein: 2.6, carbs: 24.5, fat: 0.9, fiber: 1.8, sodium: 4, gi: 'low', defaultGrams: 150, handDesc: '1拳', tags: ['低GI', '慢碳'] },
  { id: 'purple_potato', name: '蒸紫薯', category: 'carb', swapGroup: 'staple', kcal: 106, protein: 1.8, carbs: 24.0, fat: 0.2, fiber: 3.2, sodium: 18, gi: 'low', defaultGrams: 150, handDesc: '1个中等', tags: ['低GI', '高纤'] },
  { id: 'oats', name: '纯燕麦片', category: 'carb', swapGroup: 'staple_dry', kcal: 377, protein: 13.5, carbs: 67.0, fat: 6.7, fiber: 10.1, sodium: 6, gi: 'low', defaultGrams: 45, handDesc: '4平勺', tags: ['快手', '高纤'] },
  { id: 'whole_wheat_bread', name: '全麦吐司', category: 'carb', swapGroup: 'staple_dry', kcal: 246, protein: 9.2, carbs: 43.0, fat: 3.5, fiber: 6.0, sodium: 380, gi: 'low', defaultGrams: 70, handDesc: '2片', tags: ['快手', '便利店'] },
  { id: 'soba', name: '荞麦面(熟)', category: 'carb', swapGroup: 'staple', kcal: 112, protein: 5.1, carbs: 21.8, fat: 0.6, fiber: 2.4, sodium: 60, gi: 'low', defaultGrams: 160, handDesc: '1小碗', tags: ['低GI', '耐饿'] },
  { id: 'corn', name: '甜玉米', category: 'carb', swapGroup: 'staple', kcal: 106, protein: 3.8, carbs: 21.2, fat: 1.2, fiber: 2.9, sodium: 15, gi: 'low', defaultGrams: 150, handDesc: '1根', tags: ['便利店', '高纤'] },
  { id: 'quinoa_rice', name: '三色藜麦饭', category: 'carb', swapGroup: 'staple', kcal: 124, protein: 4.4, carbs: 21.3, fat: 1.9, fiber: 2.8, sodium: 7, gi: 'low', defaultGrams: 140, handDesc: '1拳', tags: ['低GI', '高蛋白'] },
  { id: 'white_rice', name: '白米饭', category: 'carb', swapGroup: 'staple', kcal: 116, protein: 2.6, carbs: 25.9, fat: 0.3, fiber: 0.3, sodium: 2, gi: 'high', defaultGrams: 150, handDesc: '1小碗', tags: ['高GI', '外食'] },
  { id: 'bagel', name: '全麦贝果', category: 'carb', swapGroup: 'staple_dry', kcal: 258, protein: 9.8, carbs: 49.0, fat: 1.8, fiber: 4.5, sodium: 360, gi: 'mid', defaultGrams: 85, handDesc: '1个', tags: ['低脂', '耐嚼'] },

  // 优质蛋白
  { id: 'chicken_breast', name: '香煎鸡胸肉', category: 'protein', swapGroup: 'lean_protein', kcal: 133, protein: 24.6, carbs: 1.2, fat: 3.1, fiber: 0, sodium: 180, gi: 'low', defaultGrams: 150, handDesc: '1掌心', tags: ['高蛋白', '低脂'] },
  { id: 'shrimp', name: '白灼基围虾仁', category: 'protein', swapGroup: 'lean_protein', kcal: 93, protein: 18.6, carbs: 0.8, fat: 1.4, fiber: 0, sodium: 210, gi: 'low', defaultGrams: 160, handDesc: '约12只', tags: ['高蛋白', '极低脂'] },
  { id: 'lean_beef', name: '卤牛腱肉', category: 'protein', swapGroup: 'lean_protein', kcal: 152, protein: 26.8, carbs: 1.5, fat: 4.2, fiber: 0, sodium: 420, gi: 'low', defaultGrams: 120, handDesc: '1掌心', tags: ['高蛋白', '补铁'] },
  { id: 'salmon', name: '香煎三文鱼', category: 'protein', swapGroup: 'fatty_protein', kcal: 184, protein: 20.4, carbs: 0, fat: 11.2, fiber: 0, sodium: 75, gi: 'low', defaultGrams: 130, handDesc: '1掌心', tags: ['Omega-3', '优质脂'] },
  { id: 'boiled_egg', name: '水煮鸡蛋', category: 'protein', swapGroup: 'egg_dairy', kcal: 144, protein: 12.6, carbs: 1.1, fat: 9.6, fiber: 0, sodium: 131, gi: 'low', defaultGrams: 100, handDesc: '2个', tags: ['快手', '全营养'] },
  { id: 'tofu', name: '香煎北豆腐', category: 'protein', swapGroup: 'lean_protein', kcal: 118, protein: 12.2, carbs: 2.8, fat: 6.4, fiber: 0.8, sodium: 15, gi: 'low', defaultGrams: 160, handDesc: '2厚块', tags: ['植物蛋白', '高钙'] },
  { id: 'greek_yogurt', name: '无糖希腊酸奶', category: 'protein', swapGroup: 'egg_dairy', kcal: 65, protein: 9.5, carbs: 4.0, fat: 1.0, fiber: 0, sodium: 42, gi: 'low', defaultGrams: 150, handDesc: '1小杯', tags: ['快手', '加餐'] },
  { id: 'skim_milk', name: '低脂纯牛奶', category: 'protein', swapGroup: 'egg_dairy', kcal: 46, protein: 3.4, carbs: 4.8, fat: 1.4, fiber: 0, sodium: 45, gi: 'low', defaultGrams: 250, handDesc: '1盒', tags: ['快手', '补钙'] },
  { id: 'whey_protein', name: '乳清蛋白粉', category: 'protein', swapGroup: 'lean_protein', kcal: 380, protein: 78.0, carbs: 8.0, fat: 4.5, fiber: 0, sodium: 190, gi: 'low', defaultGrams: 30, handDesc: '1勺', tags: ['练后速补'] },
  { id: 'basa_fish', name: '清蒸巴沙鱼柳', category: 'protein', swapGroup: 'lean_protein', kcal: 96, protein: 16.5, carbs: 0.5, fat: 2.8, fiber: 0, sodium: 160, gi: 'low', defaultGrams: 150, handDesc: '1块', tags: ['低脂', '无刺'] },

  // 蔬果纤维
  { id: 'broccoli', name: '白灼西兰花', category: 'veggie', swapGroup: 'green_veg', kcal: 34, protein: 2.8, carbs: 6.6, fat: 0.4, fiber: 2.6, sodium: 33, gi: 'low', defaultGrams: 150, handDesc: '2捧', tags: ['高纤', '低卡'] },
  { id: 'spinach', name: '清炒菠菜', category: 'veggie', swapGroup: 'green_veg', kcal: 38, protein: 2.9, carbs: 4.2, fat: 1.2, fiber: 2.4, sodium: 140, gi: 'low', defaultGrams: 150, handDesc: '2捧', tags: ['补铁', '高纤'] },
  { id: 'asparagus', name: '蒜蓉芦笋', category: 'veggie', swapGroup: 'green_veg', kcal: 28, protein: 2.4, carbs: 4.1, fat: 0.5, fiber: 2.1, sodium: 90, gi: 'low', defaultGrams: 150, handDesc: '1把', tags: ['排水肿', '低卡'] },
  { id: 'cherry_tomato', name: '圣女果', category: 'veggie', swapGroup: 'fruit_veg', kcal: 25, protein: 0.9, carbs: 5.5, fat: 0.2, fiber: 1.8, sodium: 8, gi: 'low', defaultGrams: 150, handDesc: '约10颗', tags: ['免洗', '低卡'] },
  { id: 'cucumber', name: '凉拌黄瓜', category: 'veggie', swapGroup: 'green_veg', kcal: 22, protein: 0.8, carbs: 3.8, fat: 0.4, fiber: 1.1, sodium: 110, gi: 'low', defaultGrams: 150, handDesc: '1根', tags: ['排水肿'] },
  { id: 'mushrooms', name: '干煸杂菌', category: 'veggie', swapGroup: 'green_veg', kcal: 42, protein: 3.1, carbs: 6.0, fat: 0.8, fiber: 3.4, sodium: 120, gi: 'low', defaultGrams: 150, handDesc: '1盘', tags: ['高纤', '饱腹'] },
  { id: 'blueberry', name: '蓝莓', category: 'veggie', swapGroup: 'fruit_veg', kcal: 57, protein: 0.7, carbs: 14.5, fat: 0.3, fiber: 2.4, sodium: 1, gi: 'low', defaultGrams: 80, handDesc: '1小盒', tags: ['低GI水果'] },
  { id: 'apple', name: '苹果', category: 'veggie', swapGroup: 'fruit_veg', kcal: 53, protein: 0.3, carbs: 13.7, fat: 0.2, fiber: 2.4, sodium: 2, gi: 'low', defaultGrams: 180, handDesc: '1个', tags: ['饱腹', '便利店'] },

  // 优质脂肪
  { id: 'avocado', name: '牛油果', category: 'fat', swapGroup: 'healthy_fat', kcal: 160, protein: 2.0, carbs: 8.5, fat: 14.7, fiber: 6.7, sodium: 7, gi: 'low', defaultGrams: 60, handDesc: '半个', tags: ['优质脂', '高纤'] },
  { id: 'mixed_nuts', name: '原味坚果', category: 'fat', swapGroup: 'healthy_fat', kcal: 610, protein: 17.0, carbs: 18.0, fat: 52.0, fiber: 8.0, sodium: 12, gi: 'low', defaultGrams: 20, handDesc: '1小把', tags: ['优质脂', '补镁'] },
  { id: 'olive_oil', name: '橄榄油', category: 'fat', swapGroup: 'healthy_fat', kcal: 884, protein: 0, carbs: 0, fat: 100.0, fiber: 0, sodium: 0, gi: 'low', defaultGrams: 8, handDesc: '1瓷勺', tags: ['烹饪油'] },

  // 外食与放纵预警
  { id: 'poke_bowl', name: '鸡肉荞麦波奇碗', category: 'dining', swapGroup: 'meal_box', kcal: 118, protein: 9.8, carbs: 13.2, fat: 2.9, fiber: 2.2, sodium: 220, gi: 'low', defaultGrams: 380, handDesc: '1碗', tags: ['外食优选'] },
  { id: 'malatang_clean', name: '清汤自选麻辣烫', category: 'dining', swapGroup: 'meal_box', kcal: 88, protein: 6.5, carbs: 9.0, fat: 2.8, fiber: 2.1, sodium: 420, gi: 'mid', defaultGrams: 450, handDesc: '1大碗', tags: ['外食友好'] },
  { id: 'black_coffee', name: '无糖冰美式', category: 'dining', swapGroup: 'drink', kcal: 3, protein: 0.2, carbs: 0.5, fat: 0, fiber: 0, sodium: 5, gi: 'low', defaultGrams: 350, handDesc: '1中杯', tags: ['0负担'] },
  { id: 'milk_tea', name: '全糖珍珠奶茶', category: 'dining', swapGroup: 'indulge', kcal: 108, protein: 1.5, carbs: 19.5, fat: 2.8, fiber: 0, sodium: 65, gi: 'high', defaultGrams: 500, handDesc: '1大杯', tags: ['高糖'], warningTag: 'added_sugar' },
  { id: 'fried_chicken', name: '香辣炸鸡腿', category: 'dining', swapGroup: 'indulge', kcal: 278, protein: 16.5, carbs: 12.8, fat: 18.2, fiber: 0.3, sodium: 680, gi: 'mid', defaultGrams: 180, handDesc: '1大只', tags: ['高油', '高钠'], warningTag: 'high_fat_sodium' }
];

const FOOD_MAP = Object.fromEntries(FOOD_DB.map(f => [f.id, f]));

const MEAL_SLOTS = [
  { id: 'breakfast', name: '早餐', budgetRatio: 0.28 },
  { id: 'lunch', name: '午餐', budgetRatio: 0.37 },
  { id: 'dinner', name: '晚餐', budgetRatio: 0.25 },
  { id: 'snack', name: '加餐', budgetRatio: 0.10 }
];

// 真实可执行训练课表库（按训练类型映射到具体动作/组次/间歇）
const WORKOUT_LIBRARY = {
  upper: {
    id: 'upper',
    label: '上肢力量',
    short: '上肢',
    color: '#3B82F6',
    durationMin: 38,
    kcal: 245,
    isHighImpact: false,
    focus: '胸背肩臂塑形 · 提升静态代谢',
    exercises: [
      { name: '肩袖弹力带绕环热身', sets: 2, reps: '15次', rest: 20, muscle: '热身' },
      { name: '哑铃卧推 / 跪姿俯卧撑', sets: 4, reps: '12次', rest: 60, muscle: '胸部' },
      { name: '俯身哑铃划船', sets: 4, reps: '12次', rest: 60, muscle: '背部' },
      { name: '坐姿哑铃推举', sets: 3, reps: '12次', rest: 45, muscle: '肩部' },
      { name: '哑铃侧平举', sets: 3, reps: '15次', rest: 40, muscle: '三角肌中束' },
      { name: '胸背静态拉伸', sets: 1, reps: '4分钟', rest: 0, muscle: '放松' }
    ]
  },
  lower: {
    id: 'lower',
    label: '下肢臀腿',
    short: '下肢',
    color: '#6366F1',
    durationMin: 42,
    kcal: 290,
    isHighImpact: false,
    focus: '大肌群燃脂 · 紧致臀腿线条',
    exercises: [
      { name: '髋关节动态激活', sets: 2, reps: '12次', rest: 20, muscle: '热身' },
      { name: '高脚杯深蹲', sets: 4, reps: '12次', rest: 75, muscle: '臀腿综合' },
      { name: '哑铃罗马尼亚硬拉', sets: 4, reps: '12次', rest: 75, muscle: '臀部/腘绳肌' },
      { name: '保加利亚分腿蹲', sets: 3, reps: '10次/侧', rest: 60, muscle: '臀腿单侧' },
      { name: '垫上负重臀桥', sets: 3, reps: '15次', rest: 45, muscle: '臀大肌' },
      { name: '臀腿深度拉伸', sets: 1, reps: '5分钟', rest: 0, muscle: '放松' }
    ]
  },
  core: {
    id: 'core',
    label: '核心紧致',
    short: '核心',
    color: '#0EA5E9',
    durationMin: 30,
    kcal: 195,
    isHighImpact: false,
    focus: '深层腹横肌激活 · 收紧腰围',
    exercises: [
      { name: '猫牛式脊柱灵活', sets: 2, reps: '10次', rest: 15, muscle: '热身' },
      { name: '死虫式核心稳定', sets: 3, reps: '12次', rest: 35, muscle: '深层核心' },
      { name: '卷腹摸膝', sets: 3, reps: '15次', rest: 35, muscle: '上腹' },
      { name: '侧平板支撑', sets: 3, reps: '30秒/侧', rest: 30, muscle: '腹斜肌' },
      { name: '鸟狗式背部稳定', sets: 3, reps: '12次', rest: 30, muscle: '核心/下背' },
      { name: '眼镜蛇式腹部拉伸', sets: 1, reps: '3分钟', rest: 0, muscle: '放松' }
    ]
  },
  cardio: {
    id: 'cardio',
    label: '中速有氧',
    short: '有氧',
    color: '#10B981',
    durationMin: 35,
    kcal: 270,
    isHighImpact: false,
    focus: 'Zone 2 黄金燃脂心率 (125~145 bpm)',
    exercises: [
      { name: '慢走提速热身', sets: 1, reps: '5分钟', rest: 0, muscle: '热身' },
      { name: '坡度快走 / 椭圆机 / 慢跑', sets: 1, reps: '25分钟', rest: 0, muscle: '有氧燃脂' },
      { name: '减速冷身 + 小腿拉伸', sets: 1, reps: '5分钟', rest: 0, muscle: '恢复' }
    ]
  },
  low_cardio: {
    id: 'low_cardio',
    label: '护膝有氧',
    short: '护膝',
    color: '#14B8A6',
    durationMin: 35,
    kcal: 235,
    isHighImpact: false,
    focus: '全程零跳跃 · 关节友好燃脂',
    exercises: [
      { name: '站姿摆臂踏步热身', sets: 1, reps: '4分钟', rest: 20, muscle: '热身' },
      { name: '靠墙小角度静蹲', sets: 3, reps: '35秒', rest: 45, muscle: '护膝强化' },
      { name: '无跳跃侧步出拳循环', sets: 4, reps: '45秒', rest: 30, muscle: '心肺燃脂' },
      { name: '垫上臀桥', sets: 3, reps: '15次', rest: 40, muscle: '臀部' },
      { name: '低冲击快走 / 动感单车(轻阻)', sets: 1, reps: '15分钟', rest: 0, muscle: '持续燃脂' }
    ]
  },
  hiit: {
    id: 'hiit',
    label: 'HIIT燃脂',
    short: 'HIIT',
    color: '#F59E0B',
    durationMin: 25,
    kcal: 305,
    isHighImpact: true,
    focus: '短时高强度间歇 · 提升后燃效应',
    exercises: [
      { name: '开合跳 + 关节活动', sets: 2, reps: '45秒', rest: 20, muscle: '热身' },
      { name: '高抬腿冲刺', sets: 4, reps: '30秒', rest: 30, muscle: '心肺' },
      { name: '简化/标准波比跳', sets: 4, reps: '10次', rest: 40, muscle: '全身爆发' },
      { name: '交替箭步蹲', sets: 3, reps: '20次', rest: 35, muscle: '臀腿' },
      { name: '登山跑', sets: 4, reps: '30秒', rest: 30, muscle: '核心/心肺' },
      { name: '心率回落拉伸', sets: 1, reps: '4分钟', rest: 0, muscle: '恢复' }
    ]
  },
  stretch: {
    id: 'stretch',
    label: '拉伸恢复',
    short: '拉伸',
    color: '#8B5CF6',
    durationMin: 20,
    kcal: 75,
    isHighImpact: false,
    focus: '改善体态与酸痛 · 促进肌肉修复',
    exercises: [
      { name: '颈肩斜方肌放松', sets: 2, reps: '40秒/侧', rest: 10, muscle: '肩颈' },
      { name: '胸椎旋转打开', sets: 2, reps: '10次/侧', rest: 15, muscle: '上背体态' },
      { name: '鸽子式开髋拉伸', sets: 2, reps: '45秒/侧', rest: 15, muscle: '髋臀' },
      { name: '泡沫轴滚压大腿前后侧', sets: 1, reps: '5分钟', rest: 0, muscle: '筋膜放松' }
    ]
  },
  rest: {
    id: 'rest',
    label: '完全休息',
    short: '休息',
    color: '#94A3B8',
    durationMin: 0,
    kcal: 0,
    isHighImpact: false,
    focus: '肌肉修复与皮质醇回落 · 保持日常步数即可',
    exercises: [
      { name: '日常轻松步行 (NEAT)', sets: 1, reps: '6000~8000步', rest: 0, muscle: '基础活动' }
    ]
  }
};

const WORKOUT_TYPE_LIST = Object.values(WORKOUT_LIBRARY);

// 饮食策略模板（与方案深度绑定）
const DIET_STRATEGIES = {
  balanced: {
    id: 'balanced',
    name: '均衡控卡',
    summary: '每日稳定温和缺口，最易上手与外食适配',
    trainDeficitDelta: 0,
    restDeficitDelta: 60,
    carbRatioTrain: 0.44,
    carbRatioRest: 0.40
  },
  carb_cycle: {
    id: 'carb_cycle',
    name: '碳水循环',
    summary: '训练日提高碳水保力量，休息日低碳提燃脂',
    trainDeficitDelta: -100,
    restDeficitDelta: 130,
    carbRatioTrain: 0.50,
    carbRatioRest: 0.30
  },
  if_168: {
    id: 'if_168',
    name: '16+8 轻断食',
    summary: '进食集中在 11:00–19:00，降低晚间血糖波动',
    trainDeficitDelta: 0,
    restDeficitDelta: 80,
    carbRatioTrain: 0.42,
    carbRatioRest: 0.36
  },
  lean_surplus: {
    id: 'lean_surplus',
    name: '干净微盈余',
    summary: '训练日微盈余供能长肌，休息日维持热量防囤脂',
    trainDeficitDelta: -120,
    restDeficitDelta: 80,
    carbRatioTrain: 0.50,
    carbRatioRest: 0.42
  }
};

// 7 天不重样餐单模板池（供方案按天自动装配，确保周一到周日天天不单调）
const DAILY_MEAL_TEMPLATES = {
  train_a: {
    breakfast: [{ foodId: 'oats', grams: 45 }, { foodId: 'skim_milk', grams: 250 }, { foodId: 'boiled_egg', grams: 100 }],
    lunch: [{ foodId: 'brown_rice', grams: 150 }, { foodId: 'chicken_breast', grams: 140 }, { foodId: 'broccoli', grams: 150 }, { foodId: 'olive_oil', grams: 6 }],
    dinner: [{ foodId: 'purple_potato', grams: 130 }, { foodId: 'shrimp', grams: 150 }, { foodId: 'spinach', grams: 150 }],
    snack: [{ foodId: 'greek_yogurt', grams: 130 }, { foodId: 'blueberry', grams: 70 }]
  },
  train_b: {
    breakfast: [{ foodId: 'whole_wheat_bread', grams: 70 }, { foodId: 'boiled_egg', grams: 100 }, { foodId: 'skim_milk', grams: 250 }],
    lunch: [{ foodId: 'quinoa_rice', grams: 150 }, { foodId: 'lean_beef', grams: 130 }, { foodId: 'mushrooms', grams: 160 }, { foodId: 'cherry_tomato', grams: 100 }],
    dinner: [{ foodId: 'soba', grams: 140 }, { foodId: 'basa_fish', grams: 150 }, { foodId: 'asparagus', grams: 150 }],
    snack: [{ foodId: 'apple', grams: 160 }, { foodId: 'mixed_nuts', grams: 15 }]
  },
  train_c: {
    breakfast: [{ foodId: 'bagel', grams: 85 }, { foodId: 'boiled_egg', grams: 100 }, { foodId: 'black_coffee', grams: 350 }],
    lunch: [{ foodId: 'brown_rice', grams: 140 }, { foodId: 'salmon', grams: 130 }, { foodId: 'broccoli', grams: 150 }, { foodId: 'cucumber', grams: 120 }],
    dinner: [{ foodId: 'corn', grams: 140 }, { foodId: 'chicken_breast', grams: 140 }, { foodId: 'spinach', grams: 160 }],
    snack: [{ foodId: 'greek_yogurt', grams: 140 }, { foodId: 'mixed_nuts', grams: 15 }]
  },
  rest_a: {
    breakfast: [{ foodId: 'oats', grams: 35 }, { foodId: 'boiled_egg', grams: 100 }, { foodId: 'cherry_tomato', grams: 120 }],
    lunch: [{ foodId: 'purple_potato', grams: 110 }, { foodId: 'shrimp', grams: 160 }, { foodId: 'mushrooms', grams: 160 }, { foodId: 'avocado', grams: 50 }],
    dinner: [{ foodId: 'tofu', grams: 160 }, { foodId: 'basa_fish', grams: 150 }, { foodId: 'broccoli', grams: 170 }],
    snack: [{ foodId: 'greek_yogurt', grams: 120 }, { foodId: 'blueberry', grams: 60 }]
  },
  rest_b: {
    breakfast: [{ foodId: 'whole_wheat_bread', grams: 50 }, { foodId: 'boiled_egg', grams: 100 }, { foodId: 'skim_milk', grams: 250 }],
    lunch: [{ foodId: 'poke_bowl', grams: 380 }],
    dinner: [{ foodId: 'corn', grams: 100 }, { foodId: 'lean_beef', grams: 120 }, { foodId: 'asparagus', grams: 160 }, { foodId: 'olive_oil', grams: 6 }],
    snack: [{ foodId: 'apple', grams: 150 }, { foodId: 'mixed_nuts', grams: 15 }]
  },
  if168_day: {
    breakfast: [{ foodId: 'black_coffee', grams: 350 }],
    lunch: [{ foodId: 'brown_rice', grams: 160 }, { foodId: 'salmon', grams: 140 }, { foodId: 'broccoli', grams: 160 }, { foodId: 'boiled_egg', grams: 100 }],
    dinner: [{ foodId: 'purple_potato', grams: 130 }, { foodId: 'chicken_breast', grams: 150 }, { foodId: 'mushrooms', grams: 160 }, { foodId: 'avocado', grams: 50 }],
    snack: [{ foodId: 'greek_yogurt', grams: 150 }, { foodId: 'blueberry', grams: 70 }]
  },
  bulk_day: {
    breakfast: [{ foodId: 'bagel', grams: 85 }, { foodId: 'boiled_egg', grams: 100 }, { foodId: 'skim_milk', grams: 250 }, { foodId: 'avocado', grams: 50 }],
    lunch: [{ foodId: 'brown_rice', grams: 190 }, { foodId: 'salmon', grams: 140 }, { foodId: 'broccoli', grams: 150 }, { foodId: 'cherry_tomato', grams: 120 }],
    dinner: [{ foodId: 'purple_potato', grams: 160 }, { foodId: 'lean_beef', grams: 140 }, { foodId: 'mushrooms', grams: 150 }, { foodId: 'olive_oil', grams: 8 }],
    snack: [{ foodId: 'whey_protein', grams: 30 }, { foodId: 'mixed_nuts', grams: 20 }, { foodId: 'blueberry', grams: 80 }]
  }
};

// 5 套「练 + 吃」一体化完整周期方案
const BUILTIN_PLANS = [
  {
    id: 'plan_gentle_cut',
    name: '28天科学温和减脂',
    tag: '推荐首选',
    goal: 'fat_loss',
    durationWeeks: 4,
    currentWeek: 2,
    dietStrategy: 'carb_cycle',
    deficit: 350,
    weeklyRate: 0.45,
    durationMin: 38,
    intensity: 'medium',
    suitableFor: 'BMI 21~27 · 稳步掉脂不掉肌',
    summary: '碳水循环饮食 + 每周4次力量与有氧交替，训练日供能充足，休息日平稳燃脂。',
    phases: [
      { week: 1, title: '适应启动', desc: '建立饮食记录习惯，熟悉力量基础动作，缺口 300 kcal' },
      { week: 2, title: '稳定燃脂', desc: '正式启用练高休低碳循环，保持蛋白 1.6g/kg' },
      { week: 3, title: '代谢进阶', desc: '抗阻组数提升，日均步数增加 1000 步防平台期' },
      { week: 4, title: '巩固收官', desc: '复测围度与体脂，生成阶段评估报告并衔接下周期' }
    ],
    schedule: ['upper', 'cardio', 'rest', 'lower', 'core', 'rest', 'stretch']
  },
  {
    id: 'plan_knee_safe',
    name: '28天大基数护膝燃脂',
    tag: '零跳跃护膝',
    goal: 'fat_loss',
    durationWeeks: 4,
    currentWeek: 2,
    dietStrategy: 'balanced',
    deficit: 450,
    weeklyRate: 0.6,
    durationMin: 35,
    intensity: 'low',
    suitableFor: 'BMI ≥ 26 · 膝盖敏感或久坐重启',
    summary: '均衡高饱腹控卡饮食 + 全程零跑跳训练，保护膝踝关节同时稳定减重。',
    phases: [
      { week: 1, title: '关节唤醒', desc: '零冲击有氧 + 核心稳定，优先改善饮食结构' },
      { week: 2, title: '稳步降重', desc: '维持 450 kcal 温和缺口，增加日常快走' },
      { week: 3, title: '肌力强化', desc: '强化臀腿护膝肌群，预防减重期代谢下降' },
      { week: 4, title: '习惯固化', desc: '评估体成分变化，逐步解锁更多训练动作' }
    ],
    schedule: ['upper', 'low_cardio', 'rest', 'core', 'low_cardio', 'rest', 'stretch']
  },
  {
    id: 'plan_office_30',
    name: '职场30分钟高效塑形',
    tag: '碎片省时',
    goal: 'fat_loss',
    durationWeeks: 4,
    currentWeek: 1,
    dietStrategy: 'if_168',
    deficit: 350,
    weeklyRate: 0.5,
    durationMin: 30,
    intensity: 'high',
    suitableFor: '时间紧张上班族 · 有运动基础',
    summary: '16+8 轻断食省去早间繁琐备餐 + 高效 30 分钟力量/HIIT 组合。',
    phases: [
      { week: 1, title: '节奏切换', desc: '适应 11:00–19:00 进食窗口，外食优选高蛋白' },
      { week: 2, title: '高效燃脂', desc: '力量搭配两次短时 HIIT，拉升全天消耗' },
      { week: 3, title: '体能突破', desc: '缩短组间歇至 35 秒，提升心肺与后燃效应' },
      { week: 4, title: '线条收紧', desc: '复盘腰围变化，调整外食与居家饮食配比' }
    ],
    schedule: ['upper', 'hiit', 'rest', 'lower', 'hiit', 'rest', 'stretch']
  },
  {
    id: 'plan_home_tone',
    name: '居家无器械紧致塑形',
    tag: '微缺口塑形',
    goal: 'recomp',
    durationWeeks: 4,
    currentWeek: 1,
    dietStrategy: 'balanced',
    deficit: 200,
    weeklyRate: 0.25,
    durationMin: 32,
    intensity: 'medium',
    suitableFor: '小基数体脂偏高 · 居家瑜伽垫',
    summary: '200 kcal 极微缺口高蛋白饮食 + 臀腿核心雕刻，减脂同时收紧腰腹线条。',
    phases: [
      { week: 1, title: '核心激活', desc: '建立深层核心发力感，蛋白达标 1.7g/kg' },
      { week: 2, title: '臀腿雕刻', desc: '提升单侧动作控制，消除体态代偿' },
      { week: 3, title: '紧致提升', desc: '保持优质碳水与睡眠，稳定体脂下降' },
      { week: 4, title: '体态评估', desc: '对比腰臀比与肌肉线条改善' }
    ],
    schedule: ['core', 'lower', 'rest', 'upper', 'stretch', 'core', 'rest']
  },
  {
    id: 'plan_lean_bulk',
    name: '干净微增肌与线条重塑',
    tag: '增肌防囤脂',
    goal: 'muscle_gain',
    durationWeeks: 4,
    currentWeek: 2,
    dietStrategy: 'lean_surplus',
    deficit: -200,
    weeklyRate: -0.2,
    durationMin: 45,
    intensity: 'high',
    suitableFor: '偏瘦或体脂已达标 · 打造紧致线条',
    summary: '训练日 200 kcal 干净盈余 + 四分化渐进抗阻，只长肌肉少囤脂。',
    phases: [
      { week: 1, title: '神经募集', desc: '校准动作幅度与发力，建立高蛋白饮食习惯' },
      { week: 2, title: '渐进负荷', desc: '主项力量尝试微增重量或次数，训练后及时充碳' },
      { week: 3, title: '容量累积', desc: '保证 7.5h 以上优质睡眠支持肌肉合成' },
      { week: 4, title: '减载恢复', desc: '适当回调训练容量，评估肌肉与力量增长' }
    ],
    schedule: ['upper', 'lower', 'rest', 'upper', 'lower', 'stretch', 'rest']
  }
];

const MEAL_INSPIRATIONS = [
  { id: 'quick_b', slot: 'breakfast', scene: '居家5分钟', title: '燕麦酸奶蓝莓碗', items: [{ foodId: 'oats', grams: 40 }, { foodId: 'greek_yogurt', grams: 150 }, { foodId: 'blueberry', grams: 70 }, { foodId: 'boiled_egg', grams: 50 }] },
  { id: 'cvs_b', slot: 'breakfast', scene: '便利店通勤', title: '全麦吐司蛋奶组合', items: [{ foodId: 'whole_wheat_bread', grams: 70 }, { foodId: 'boiled_egg', grams: 100 }, { foodId: 'skim_milk', grams: 250 }, { foodId: 'cherry_tomato', grams: 100 }] },
  { id: 'beef_l', slot: 'lunch', scene: '告别鸡胸肉', title: '卤牛腱紫薯杂菌盘', items: [{ foodId: 'purple_potato', grams: 150 }, { foodId: 'lean_beef', grams: 130 }, { foodId: 'mushrooms', grams: 160 }, { foodId: 'spinach', grams: 120 }] },
  { id: 'salmon_l', slot: 'lunch', scene: '抗炎优质脂', title: '三文鱼糙米牛油果碗', items: [{ foodId: 'brown_rice', grams: 140 }, { foodId: 'salmon', grams: 130 }, { foodId: 'broccoli', grams: 150 }, { foodId: 'avocado', grams: 50 }] },
  { id: 'takeout_l', slot: 'lunch', scene: '外卖友好', title: '清汤自选麻辣烫控卡搭', items: [{ foodId: 'malatang_clean', grams: 420 }, { foodId: 'boiled_egg', grams: 50 }] },
  { id: 'shrimp_d', slot: 'dinner', scene: '高饱腹低脂', title: '白灼鲜虾荞麦面', items: [{ foodId: 'soba', grams: 130 }, { foodId: 'shrimp', grams: 160 }, { foodId: 'broccoli', grams: 160 }, { foodId: 'cucumber', grams: 120 }] },
  { id: 'fish_d', slot: 'dinner', scene: '清淡排水肿', title: '巴沙鱼北豆腐芦笋盘', items: [{ foodId: 'corn', grams: 120 }, { foodId: 'basa_fish', grams: 150 }, { foodId: 'tofu', grams: 120 }, { foodId: 'asparagus', grams: 160 }] },
  { id: 'snack_a', slot: 'snack', scene: '下午防馋', title: '酸奶坚果脆苹果', items: [{ foodId: 'greek_yogurt', grams: 120 }, { foodId: 'mixed_nuts', grams: 15 }, { foodId: 'apple', grams: 120 }] }
];

const EATING_OUT_GUIDE = [
  { scene: '麻辣烫 / 冒菜', green: '番茄或菌汤底、瘦牛肉、虾滑、豆腐、魔芋丝、大量绿叶菜与菌菇', yellow: '玉米、土豆片、粉丝（三选一）', red: '油面筋、炸腐竹、厚麻酱、喝红油汤' },
  { scene: '便利店', green: '即食鸡胸/卤牛肉、茶叶蛋、甜玉米、无糖酸奶、关东煮萝卜海带、冰美式', yellow: '金枪鱼三明治、全麦饭团', red: '肉松小贝、厚沙拉酱吐司、烤肠、含糖奶茶' },
  { scene: '火锅聚餐', green: '清汤/番茄锅、吊龙、鲜虾、鱼片、毛肚、冬瓜生菜；醋+蒜泥+小米辣蘸料', yellow: '冻豆腐、山药、宽粉（先肉菜后主食）', red: '高脂肥牛卷、午餐肉、大半碗香油、炸酥肉' },
  { scene: '轻食 / 快餐', green: '油醋汁分装蘸取；快餐选去皮鸡鸭腿饭（少饭）+青菜+蒸蛋', yellow: '凯撒酱/千岛酱减半', red: '全淋沙拉酱、炸鸡排拌面、重油盖浇饭' }
];

// 本周 7 天日期定义（以 2026-12-05 周六为“今日”，索引 5；为演示直观我们把本周设为周一 11/30 ~ 周日 12/06，今日为周六 12/05 index=5）
const WEEK_DATES = [
  { idx: 0, wk: '周一', shortWk: '一', date: '11/30' },
  { idx: 1, wk: '周二', shortWk: '二', date: '12/01' },
  { idx: 2, wk: '周三', shortWk: '三', date: '12/02' },
  { idx: 3, wk: '周四', shortWk: '四', date: '12/03' },
  { idx: 4, wk: '周五', shortWk: '五', date: '12/04' },
  { idx: 5, wk: '周六', shortWk: '六', date: '12/05', isToday: true },
  { idx: 6, wk: '周日', shortWk: '日', date: '12/06' }
];

const TODAY_INDEX = 5;

const PERSONA_PRESETS = {
  linwan: {
    label: '林晚 (温和减脂)',
    profile: {
      name: '林晚',
      gender: 'female',
      age: 27,
      height: 164,
      weight: 61.2,
      startWeight: 63.8,
      targetWeight: 55.0,
      bodyFat: 27.6,
      waist: 74,
      hip: 95,
      activity: 1.375,
      injuries: []
    },
    activePlanId: 'plan_gentle_cut',
    readiness: 'normal',
    waterMl: 1250,
    steps: 7840,
    sleepHours: 7.2,
    streakDays: 12,
    completedWorkoutDays: [0, 1, 3, 4],
    weightHistory: [
      { date: '11-22', weight: 63.8, bodyFat: 29.1 },
      { date: '11-24', weight: 63.5, bodyFat: 28.9 },
      { date: '11-26', weight: 63.1, bodyFat: 28.7 },
      { date: '11-28', weight: 63.3, bodyFat: 28.6 },
      { date: '11-30', weight: 62.6, bodyFat: 28.3 },
      { date: '12-01', weight: 62.2, bodyFat: 28.1 },
      { date: '12-02', weight: 62.0, bodyFat: 27.9 },
      { date: '12-03', weight: 61.6, bodyFat: 27.8 },
      { date: '12-04', weight: 61.5, bodyFat: 27.7 },
      { date: '12-05', weight: 61.2, bodyFat: 27.6 }
    ]
  },
  chenhao: {
    label: '陈浩 (大基数护膝)',
    profile: {
      name: '陈浩',
      gender: 'male',
      age: 32,
      height: 176,
      weight: 91.5,
      startWeight: 96.2,
      targetWeight: 78.0,
      bodyFat: 28.4,
      waist: 98,
      hip: 105,
      activity: 1.375,
      injuries: ['knee']
    },
    activePlanId: 'plan_knee_safe',
    readiness: 'energetic',
    waterMl: 1750,
    steps: 9420,
    sleepHours: 6.8,
    streakDays: 19,
    completedWorkoutDays: [0, 1, 3, 4],
    weightHistory: [
      { date: '11-22', weight: 96.2, bodyFat: 30.2 },
      { date: '11-24', weight: 95.6, bodyFat: 30.0 },
      { date: '11-26', weight: 94.9, bodyFat: 29.7 },
      { date: '11-28', weight: 94.4, bodyFat: 29.5 },
      { date: '11-30', weight: 93.7, bodyFat: 29.2 },
      { date: '12-01', weight: 93.1, bodyFat: 29.0 },
      { date: '12-02', weight: 92.8, bodyFat: 28.8 },
      { date: '12-03', weight: 92.2, bodyFat: 28.6 },
      { date: '12-04', weight: 91.9, bodyFat: 28.5 },
      { date: '12-05', weight: 91.5, bodyFat: 28.4 }
    ]
  },
  suhe: {
    label: '苏禾 (偏瘦增肌)',
    profile: {
      name: '苏禾',
      gender: 'female',
      age: 24,
      height: 166,
      weight: 49.5,
      startWeight: 48.2,
      targetWeight: 53.0,
      bodyFat: 20.5,
      waist: 62,
      hip: 88,
      activity: 1.55,
      injuries: []
    },
    activePlanId: 'plan_lean_bulk',
    readiness: 'energetic',
    waterMl: 1500,
    steps: 8300,
    sleepHours: 7.8,
    streakDays: 21,
    completedWorkoutDays: [0, 1, 3, 4],
    weightHistory: [
      { date: '11-22', weight: 48.2, bodyFat: 20.8 },
      { date: '11-25', weight: 48.5, bodyFat: 20.7 },
      { date: '11-28', weight: 48.7, bodyFat: 20.7 },
      { date: '12-01', weight: 49.0, bodyFat: 20.6 },
      { date: '12-03', weight: 49.3, bodyFat: 20.5 },
      { date: '12-05', weight: 49.5, bodyFat: 20.5 }
    ]
  }
};

if (typeof module !== 'undefined') {
  module.exports = {
    FOOD_DB, FOOD_MAP, MEAL_SLOTS, WORKOUT_LIBRARY, WORKOUT_TYPE_LIST,
    DIET_STRATEGIES, DAILY_MEAL_TEMPLATES, BUILTIN_PLANS,
    MEAL_INSPIRATIONS, EATING_OUT_GUIDE, WEEK_DATES, TODAY_INDEX, PERSONA_PRESETS
  };
}
