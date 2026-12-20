import type {
  ActivityLevel,
  DayOfWeek,
  DietAlertLevel,
  DietStrategy,
  FoodCategory,
  FoodWarning,
  Gender,
  GlycemicIndex,
  Injury,
  SwapGroup,
  PlanGoal,
  Readiness,
  WorkoutType,
} from '@/api/types'

/** 枚举的展示文案：主文案与后端枚举 label 一致，可附加说明；新增枚举值时两端同步. */

export interface Option<T extends string> {
  value: T
  label: string
}

export const GENDER_OPTIONS: Option<Gender>[] = [
  { value: 'FEMALE', label: '女' },
  { value: 'MALE', label: '男' },
]

export const ACTIVITY_OPTIONS: Option<ActivityLevel>[] = [
  { value: 'SEDENTARY', label: '久坐（几乎不运动）' },
  { value: 'LIGHT', label: '轻度（每周 1–3 次）' },
  { value: 'MODERATE', label: '中度（每周 3–5 次）' },
  { value: 'ACTIVE', label: '高频（每周 6–7 次）' },
]

export const INJURY_OPTIONS: Option<Injury>[] = [
  { value: 'KNEE', label: '膝盖不适' },
  { value: 'LUMBAR', label: '腰椎敏感' },
]

export const FOOD_CATEGORY_OPTIONS: Option<FoodCategory>[] = [
  { value: 'CARB', label: '主食碳水' },
  { value: 'PROTEIN', label: '优质蛋白' },
  { value: 'VEGGIE', label: '蔬果纤维' },
  { value: 'FAT', label: '优质脂肪' },
  { value: 'DINING', label: '外食饮品' },
]

/** 自定义食材可选的换菜分组（不含放纵食物）；分组决定食材大类与等值换菜的候选. */
export const CUSTOM_SWAP_GROUP_OPTIONS: Option<SwapGroup>[] = [
  { value: 'STAPLE', label: '熟主食（米饭、薯类、面）' },
  { value: 'STAPLE_DRY', label: '干主食（燕麦、吐司、饼干）' },
  { value: 'LEAN_PROTEIN', label: '低脂蛋白（鸡胸、虾、瘦肉）' },
  { value: 'FATTY_PROTEIN', label: '含脂蛋白（三文鱼、牛排）' },
  { value: 'EGG_DAIRY', label: '蛋奶（鸡蛋、牛奶、酸奶）' },
  { value: 'GREEN_VEG', label: '绿叶菜与菌菇' },
  { value: 'FRUIT_VEG', label: '水果与即食蔬果' },
  { value: 'HEALTHY_FAT', label: '健康油脂与坚果' },
  { value: 'MEAL_BOX', label: '外食套餐' },
  { value: 'DRINK', label: '饮品' },
]

export const GLYCEMIC_OPTIONS: Option<GlycemicIndex>[] = [
  { value: 'LOW', label: '低（粗粮、豆类、多数蔬菜）' },
  { value: 'MID', label: '中（不确定时选这个）' },
  { value: 'HIGH', label: '高（精米白面、含糖饮料）' },
]

export const GLYCEMIC_LABELS: Record<GlycemicIndex, string> = {
  LOW: '低GI',
  MID: '中GI',
  HIGH: '高GI',
}

export const FOOD_WARNING_LABELS: Record<FoodWarning, string> = {
  ADDED_SUGAR: '高糖',
  HIGH_FAT_SODIUM: '高油高钠',
}

export const PLAN_GOAL_OPTIONS: Option<PlanGoal>[] = [
  { value: 'MAINTAIN', label: '维持体重' },
  { value: 'FAT_LOSS', label: '减脂降重' },
  { value: 'RECOMP', label: '紧致塑形' },
  { value: 'MUSCLE_GAIN', label: '温和增肌' },
]

export const DIET_STRATEGY_OPTIONS: Option<DietStrategy>[] = [
  { value: 'STEADY', label: '每日均衡' },
  { value: 'BALANCED', label: '均衡控卡' },
  { value: 'CARB_CYCLE', label: '碳水循环' },
  { value: 'FASTING_16_8', label: '16+8 轻断食' },
  { value: 'LEAN_SURPLUS', label: '干净微盈余' },
]

/** 训练类型的完整名称与排期格子里的短名称，与后端 WorkoutType 一致. */
export const WORKOUT_OPTIONS: (Option<WorkoutType> & { shortLabel: string })[] = [
  { value: 'FULL_BODY', label: '全身力量', shortLabel: '全身' },
  { value: 'WALK', label: '节奏步行', shortLabel: '步行' },
  { value: 'UPPER', label: '上肢力量', shortLabel: '上肢' },
  { value: 'LOWER', label: '下肢臀腿', shortLabel: '下肢' },
  { value: 'CORE', label: '核心紧致', shortLabel: '核心' },
  { value: 'CARDIO', label: '中速有氧', shortLabel: '有氧' },
  { value: 'LOW_CARDIO', label: '护膝有氧', shortLabel: '护膝' },
  { value: 'HIIT', label: 'HIIT燃脂', shortLabel: 'HIIT' },
  { value: 'STRETCH', label: '拉伸恢复', shortLabel: '拉伸' },
  { value: 'REST', label: '完全休息', shortLabel: '休息' },
]

export const WORKOUT_SHORT_LABELS = Object.fromEntries(
  WORKOUT_OPTIONS.map((option) => [option.value, option.shortLabel]),
) as Record<WorkoutType, string>

/** 今日状态：label 用于选择列表，shortLabel 用于打卡格子. */
export const READINESS_OPTIONS: (Option<Readiness> & { shortLabel: string })[] = [
  { value: 'NORMAL', label: '标准', shortLabel: '标准' },
  { value: 'ENERGETIC', label: '充沛', shortLabel: '充沛' },
  { value: 'TIRED', label: '疲惫降档', shortLabel: '疲惫' },
  { value: 'PERIOD', label: '生理期护养', shortLabel: '生理期' },
]

/** 周一在前，与后端 DayOfWeek 顺序一致. */
export const WEEKDAY_LABELS: Record<DayOfWeek, string> = {
  MONDAY: '周一',
  TUESDAY: '周二',
  WEDNESDAY: '周三',
  THURSDAY: '周四',
  FRIDAY: '周五',
  SATURDAY: '周六',
  SUNDAY: '周日',
}

/** 饮食状态灯颜色（引用设计令牌）. */
export const DIET_STATUS_TONES: Record<DietAlertLevel, string> = {
  RED: 'var(--red)',
  AMBER: 'var(--amber)',
  GREEN: 'var(--brand)',
  INFO: 'var(--ink-3)',
}

/** 饮食评分等级颜色，键为后端给出的等级符号；“-”表示还没有添加食材. */
export const DIET_GRADE_TONES: Record<string, string> = {
  S: 'var(--brand)',
  A: 'var(--brand)',
  B: 'var(--blue)',
  C: 'var(--amber)',
  D: 'var(--red)',
  '-': 'var(--ink-3)',
}
