/**
 * 与后端接口契约一一对应的类型。字段名、枚举值以后端 Vo / Cmd 为准，改动需两端同步。
 */

/** 后端统一响应包装：HTTP 恒为 200，业务结果看 code. */
export interface Result<T> {
  code: number
  msg: string
  data: T
}

export type Gender = 'MALE' | 'FEMALE'
export type ActivityLevel = 'SEDENTARY' | 'LIGHT' | 'MODERATE' | 'ACTIVE'
export type Injury = 'KNEE' | 'LUMBAR'
export type BmiLevel = 'UNDERWEIGHT' | 'NORMAL' | 'OVERWEIGHT' | 'OBESE'
export type FoodCategory = 'CARB' | 'PROTEIN' | 'VEGGIE' | 'FAT' | 'DINING'
export type GlycemicIndex = 'LOW' | 'MID' | 'HIGH'
export type FoodWarning = 'ADDED_SUGAR' | 'HIGH_FAT_SODIUM'

/** POST /api/v1/auth/wechat-login 返回. */
export interface LoginVo {
  token: string
  expiresInSeconds: number
  userId: number
  newUser: boolean
}

/** PUT /api/v1/body/profile 请求体. */
export interface SaveBodyProfileCmd {
  gender: Gender
  birthYear: number
  heightCm: number
  weightKg: number
  targetWeightKg: number
  activityLevel: ActivityLevel
  bodyFatPct?: number | null
  waistCm?: number | null
  hipCm?: number | null
  injuries: Injury[]
}

/** GET /api/v1/body/profile 返回. */
export interface BodyProfileVo {
  gender: Gender
  birthYear: number
  heightCm: number
  weightKg: number
  bodyFatPct: number | null
  waistCm: number | null
  hipCm: number | null
  startWeightKg: number
  targetWeightKg: number
  activityLevel: ActivityLevel
  injuries: Injury[]
}

/** GET /api/v1/body/metrics 返回. */
export interface BodyMetricsVo {
  bmi: number
  bmiLevel: BmiLevel
  bmiLevelLabel: string
  bmrKcal: number
  tdeeKcal: number
  safeMinKcal: number
  idealWeightMinKg: number
  idealWeightMaxKg: number
  waistHipRatio: number | null
  waistHipRiskHigh: boolean
  targetWaterMl: number
}

/** 营养成分（每 100g 或某一份量）. */
export interface NutritionVo {
  energyKcal: number
  proteinG: number
  carbsG: number
  fatG: number
  fiberG: number
  sodiumMg: number
}

/** GET /api/v1/foods 列表项. */
export interface FoodVo {
  code: string
  name: string
  category: FoodCategory
  swapGroup: string
  glycemicIndex: GlycemicIndex | null
  defaultGrams: number
  handPortion: string
  tags: string[]
  warning: FoodWarning | null
  per100g: NutritionVo
  /** 推荐单份（defaultGrams）的营养，由后端领域模型折算，前端不重复计算. */
  defaultPortion: NutritionVo
}
