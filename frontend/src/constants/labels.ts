import type {
  ActivityLevel,
  FoodCategory,
  FoodWarning,
  Gender,
  GlycemicIndex,
  Injury,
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

export const GLYCEMIC_LABELS: Record<GlycemicIndex, string> = {
  LOW: '低GI',
  MID: '中GI',
  HIGH: '高GI',
}

export const FOOD_WARNING_LABELS: Record<FoodWarning, string> = {
  ADDED_SUGAR: '高糖',
  HIGH_FAT_SODIUM: '高油高钠',
}
