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
export type MealSlot = 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK'
export type WorkoutType =
  | 'UPPER'
  | 'LOWER'
  | 'CORE'
  | 'CARDIO'
  | 'LOW_CARDIO'
  | 'HIIT'
  | 'STRETCH'
  | 'REST'
export type PlanGoal = 'FAT_LOSS' | 'RECOMP' | 'MUSCLE_GAIN'
export type DietStrategy = 'BALANCED' | 'CARB_CYCLE' | 'FASTING_16_8' | 'LEAN_SURPLUS'
export type Intensity = 'LOW' | 'MEDIUM' | 'HIGH'
export type Readiness = 'NORMAL' | 'ENERGETIC' | 'TIRED' | 'PERIOD'
export type CheckStatus = 'SAFE' | 'WARN' | 'BLOCKED'
export type IssueLevel = 'RED' | 'AMBER' | 'GREEN'
export type PlanCheckCode =
  | 'UNDERWEIGHT_FAT_LOSS'
  | 'REST_DAY_BELOW_SAFE_MIN'
  | 'WEEKLY_RATE_TOO_FAST'
  | 'CARB_CYCLE_FEW_TRAINING_DAYS'
  | 'NO_REST_DAY'
  | 'TOO_FEW_TRAINING_DAYS'
  | 'CONSECUTIVE_MAJOR_MUSCLE'
  | 'KNEE_HIGH_IMPACT'
  | 'SESSION_TOO_LONG'
  | 'ALL_PASSED'
/** 后端 java.time.DayOfWeek 的枚举名，周一在前. */
export type DayOfWeek =
  | 'MONDAY'
  | 'TUESDAY'
  | 'WEDNESDAY'
  | 'THURSDAY'
  | 'FRIDAY'
  | 'SATURDAY'
  | 'SUNDAY'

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
  /** 伤病安全提示：系统按通用做法做的训练调整、系统局限与就医建议；无伤病时为 null. */
  injuryNotice: string | null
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

/** 方案的练与吃参数（PlanSettingsVo）；自定义编辑器可直接回填. */
export interface PlanSettingsVo {
  goal: PlanGoal
  goalLabel: string
  dietStrategy: DietStrategy
  dietStrategyLabel: string
  /** 基础热量缺口 kcal，负数为盈余. */
  deficitKcal: number
  /** 期望每周减重 kg，负数为增重. */
  weeklyRateKg: number
  sessionMinutes: number
  /** 周一到周日，共 7 项. */
  schedule: WorkoutType[]
  trainingDays: number
}

export interface PlanPhaseVo {
  week: number
  title: string
  description: string
}

/** GET /api/v1/plan/templates 列表项. */
export interface PlanTemplateVo {
  code: string
  name: string
  tag: string
  suitableFor: string
  summary: string
  intensity: Intensity
  intensityLabel: string
  durationWeeks: number
  settings: PlanSettingsVo
  phases: PlanPhaseVo[]
}

/** GET /api/v1/plan/active 等返回的执行中方案. */
export interface ActivePlanVo {
  /** 来源内置方案编码；自定义方案为 null. */
  templateCode: string | null
  custom: boolean
  name: string
  durationWeeks: number
  currentWeek: number
  completed: boolean
  /** 今天是星期几（业务时区），一周日历默认选中当天. */
  todayDayOfWeek: DayOfWeek
  /** yyyy-MM-dd. */
  startDate: string
  settings: PlanSettingsVo
  phases: PlanPhaseVo[]
}

/** POST /api/v1/plan/active/template 请求体. */
export interface ActivateTemplatePlanCmd {
  templateCode: string
}

/** POST /api/v1/plan/custom/check 与 /active/custom 请求体；范围由后端校验. */
export interface CustomPlanCmd {
  goal: PlanGoal
  dietStrategy: DietStrategy
  deficitKcal: number
  weeklyRateKg: number
  sessionMinutes: number
  schedule: WorkoutType[]
}

export interface PlanIssueVo {
  code: PlanCheckCode
  level: IssueLevel
  title: string
  detail: string
}

/** POST /api/v1/plan/custom/check 返回. */
export interface PlanCheckVo {
  status: CheckStatus
  statusLabel: string
  score: number
  trainingDayKcal: number
  restDayKcal: number
  trainingDays: number
  estimatedWeeks: number
  issues: PlanIssueVo[]
  /** 一键修正后的参数. */
  suggestedSettings: PlanSettingsVo
}

export interface WorkoutVo {
  type: WorkoutType
  label: string
  shortLabel: string
  durationMinutes: number
  energyKcal: number
  highImpact: boolean
  focus: string
}

export interface MealBudgetVo {
  slot: MealSlot
  slotLabel: string
  energyKcal: number
}

export interface DayTargetsVo {
  dayOfWeek: DayOfWeek
  scheduledWorkout: WorkoutVo
  recommendedWorkout: WorkoutVo
  trainingDay: boolean
  dietStrategy: DietStrategy
  dietStrategyLabel: string
  dietTag: string
  /** 当日热量缺口 kcal，负数为盈余. */
  dayDeficitKcal: number
  extraBurnKcal: number
  targetKcal: number
  proteinG: number
  carbsG: number
  fatG: number
  fiberG: number
  adjustmentNote: string | null
  mealBudgets: MealBudgetVo[]
}

export interface TodayPlanVo {
  name: string
  currentWeek: number
  durationWeeks: number
  custom: boolean
}

/** GET /api/v1/plan/today 与 PUT /api/v1/plan/today/status 返回. */
export interface TodayVo {
  /** yyyy-MM-dd（业务时区）. */
  date: string
  readiness: Readiness
  readinessLabel: string
  workoutDone: boolean
  /** 尚未启用方案时为 null，目标按默认参数计算. */
  plan: TodayPlanVo | null
  targets: DayTargetsVo
}

/** PUT /api/v1/plan/today/status 请求体. */
export interface UpdateTodayStatusCmd {
  readiness: Readiness
  workoutDone: boolean
}

export interface MealItemVo {
  foodCode: string
  foodName: string
  grams: number
  energyKcal: number
}

export interface MealVo {
  slot: MealSlot
  slotLabel: string
  energyKcal: number
  items: MealItemVo[]
}

/** GET /api/v1/plan/active/week-menu 列表项（周一到周日）. */
export interface DayMenuVo {
  dayOfWeek: DayOfWeek
  /** 当天建议执行的训练：膝关节需要保护时高冲击训练已替换为护膝有氧. */
  workout: WorkoutVo
  trainingDay: boolean
  dietTag: string
  targetKcal: number
  plannedKcal: number
  meals: MealVo[]
}

export interface PrepItemVo {
  foodCode: string
  foodName: string
  totalGrams: number
  times: number
}

/** GET /api/v1/plan/active/prep-list 列表项. */
export interface PrepGroupVo {
  category: FoodCategory
  categoryLabel: string
  items: PrepItemVo[]
}

/** 训练课里的一个动作. */
export interface ExerciseVo {
  name: string
  sets: number
  /** 每组次数或时长（展示文本），如“12次”“30秒/侧”. */
  reps: string
  /** 组间休息秒数，0 表示不休息. */
  restSeconds: number
  muscle: string
  /** 因伤病被替换的原动作名称；未替换时为 null. */
  replacedName: string | null
  /** 替换原因（伤病名称），如“腰椎敏感”；未替换时为 null. */
  replacedForLabel: string | null
}

/** GET /api/v1/training/routines 列表项与 /routines/{type} 返回，按当前用户的伤病调整. */
export interface WorkoutRoutineVo {
  workout: WorkoutVo
  totalSets: number
  /** 已按当前用户的伤病替换为通用安全的替代动作. */
  exercises: ExerciseVo[]
  /** 伤病安全提示；用户没有伤病时为 null. */
  safetyNotice: string | null
}
