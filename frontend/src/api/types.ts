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
/** 等值换菜分组；分组决定食材大类，INDULGE（放纵食物）只用于系统食材. */
export type SwapGroup =
  | 'STAPLE'
  | 'STAPLE_DRY'
  | 'LEAN_PROTEIN'
  | 'FATTY_PROTEIN'
  | 'EGG_DAIRY'
  | 'GREEN_VEG'
  | 'FRUIT_VEG'
  | 'HEALTHY_FAT'
  | 'MEAL_BOX'
  | 'DRINK'
  | 'INDULGE'
/** 能量单位：包装上常见千焦，后端统一换算成千卡. */
export type EnergyUnit = 'KCAL' | 'KJ'
export type FoodWarning = 'ADDED_SUGAR' | 'HIGH_FAT_SODIUM'
export type MealSlot = 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK'
export type WorkoutType =
  | 'FULL_BODY'
  | 'WALK'
  | 'UPPER'
  | 'LOWER'
  | 'CORE'
  | 'CARDIO'
  | 'LOW_CARDIO'
  | 'HIIT'
  | 'STRETCH'
  | 'REST'
export type PlanGoal = 'MAINTAIN' | 'FAT_LOSS' | 'RECOMP' | 'MUSCLE_GAIN'
export type DietStrategy = 'STEADY' | 'BALANCED' | 'CARB_CYCLE' | 'FASTING_16_8' | 'LEAN_SURPLUS'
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
export type DietAlertLevel = 'RED' | 'AMBER' | 'GREEN' | 'INFO'
export type DietAlertCode =
  | 'EMPTY_DAY'
  | 'BELOW_BMR'
  | 'OVER_BUDGET'
  | 'LOW_FAT'
  | 'EXTREME_LOW_CARB'
  | 'LOW_PROTEIN'
  | 'INDULGE_DETECTED'
  | 'LOW_FIBER'
  | 'HIGH_GI'
  | 'HIGH_SODIUM'
  | 'ALL_GOOD'
/** ADD_FOODS：调用一键补足接口；OPEN_RESCUE：按 excessKcal 打开大餐对冲. */
export type DietFixAction = 'ADD_FOODS' | 'OPEN_RESCUE'
export type DietDimension = 'CALORIE' | 'PROTEIN' | 'BALANCE' | 'FIBER' | 'CLEAN'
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

/** POST /api/v1/body/weight-records 请求体：同一天再次记录时整体覆盖. */
export interface RecordWeightCmd {
  /** yyyy-MM-dd；不填为今天，可补记今天及之前 60 天. */
  date?: string | null
  weightKg: number
  bodyFatPct?: number | null
  waistCm?: number | null
}

/** 一次体重记录. */
export interface WeightRecordVo {
  /** yyyy-MM-dd. */
  date: string
  weightKg: number
  bodyFatPct: number | null
  waistCm: number | null
}

/** GET /api/v1/body/weight-trend 与 POST /api/v1/body/weight-records 返回. */
export interface WeightTrendVo {
  today: string
  /** 最早可以补记的日期. */
  earliestRecordDate: string
  startWeightKg: number
  currentWeightKg: number
  targetWeightKg: number
  /** 当前减建档，负数表示减轻. */
  changeKg: number
  /** 距目标还差多少（绝对值）. */
  remainingKg: number
  /** 最近 90 天，按日期升序. */
  records: WeightRecordVo[]
}

/** 身体报告的五个维度. */
export type ReportDimension = 'DIET' | 'PROTEIN' | 'WORKOUT' | 'RECOVERY' | 'TREND'

/** 单个维度得分. */
export interface ReportScoreVo {
  dimension: ReportDimension
  label: string
  score: number
}

/** GET /api/v1/report/body 返回：阶段身体报告. */
export interface BodyReportVo {
  planName: string
  planStartDate: string
  statsFrom: string
  statsTo: string
  streakDays: number
  overallScore: number
  scores: ReportScoreVo[]
  currentWeightKg: number
  /** 本周期体重变化；没有记录时为 null. */
  weightChangeKg: number | null
  /** 本周期体脂率变化；记录不足两次时为 null. */
  bodyFatChangePct: number | null
  musclePreservationLabel: string
  plateau: boolean
  workoutDone: number
  workoutDue: number
  avgSleepHours: number | null
  avgWaterMl: number | null
  metrics: BodyMetricsVo
  prescriptions: string[]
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

/** GET /api/v1/foods 列表项：系统食材加上本人的自定义食材（custom 为 true，排在最前）. */
export interface FoodVo {
  /** 食材编码；自定义食材修改后会换成新编码. */
  code: string
  name: string
  category: FoodCategory
  swapGroup: SwapGroup
  glycemicIndex: GlycemicIndex | null
  defaultGrams: number
  /** 推荐单份的份量描述，如 1拳、半个，由后端按份量单位生成. */
  handPortion: string
  portionUnit: PortionUnitVo
  tags: string[]
  warning: FoodWarning | null
  per100g: NutritionVo
  /** 推荐单份（defaultGrams）的营养，由后端领域模型折算，前端不重复计算. */
  defaultPortion: NutritionVo
  /** 是否为本人的自定义食材：可修改、删除，没有食材图片. */
  custom: boolean
}

/** POST /api/v1/foods/custom 与 POST /api/v1/foods/custom/{code}/revise 的入参：按包装营养成分表填每 100g 的数值. */
export interface SaveCustomFoodCmd {
  name: string
  swapGroup: SwapGroup
  energy: number
  energyUnit: EnergyUnit
  proteinG: number
  carbsG: number
  fatG: number
  /** 选填，不填按 0 计. */
  fiberG: number | null
  sodiumMg: number
  glycemicIndex: GlycemicIndex
  defaultGrams: number
  /** 份量单位，如 根、包；选填，不填时为“份”. */
  portionUnit: string | null
  /** 每个份量单位的克重 g；选填，不填时为推荐单份克重. */
  portionUnitGrams: number | null
}

/** 食材的份量单位：按份量记录时的刻度范围与换算参考，份数按半份调整. */
export interface PortionUnitVo {
  /** 单位名称，如 拳、个、碗. */
  name: string
  /** 每个单位约合的克重 g. */
  grams: number
  minUnits: number
  maxUnits: number
}

/** GET /api/v1/foods/{code}/portion：按克重或份数预览份量，换算与营养由后端领域层计算. */
export interface PortionPreviewVo {
  foodCode: string
  /** 克重 g；按份数预览时为换算后的克重，保存餐单时直接使用. */
  grams: number
  /** 最接近的份数（精度 0.5），不到四分之一份时为 0. */
  units: number
  /** 份量描述，如 1拳、约1.5拳. */
  handPortion: string
  nutrition: NutritionVo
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
  /** 训练日实际课程时长范围，含分钟单位. */
  durationLabel: string
  /** 周一到周日，共 7 项. */
  schedule: WorkoutType[]
  trainingDays: number
}

export interface PlanPhaseVo {
  week: number
  title: string
  description: string
}

/** 按最新身体档案评估，推荐只作为挑选起点. */
export interface TemplateAssessmentVo {
  recommendation: string | null
  blockers: string[]
  cautions: string[]
}

/** 标准状态下，未完成训练前的单日预算. */
export interface TemplateDayVo {
  recommendedWorkout: WorkoutType
  targetKcal: number
  proteinG: number
  carbsG: number
  fatG: number
  fiberG: number
}

/** GET /api/v1/plan/templates 列表项. */
export interface PlanTemplateVo {
  code: string
  name: string
  tag: string
  suitableFor: string
  summary: string
  equipment: string | null
  nutritionTip: string | null
  assessment: TemplateAssessmentVo | null
  preview: TemplateDayVo[]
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
  /** 当日已饮水量 ml. */
  waterMl: number
  /** 每日饮水目标 ml，来自身体档案的代谢指标. */
  waterTargetMl: number
  /** 昨晚睡眠（小时）；今天还没记录时为 null. */
  sleepHours: number | null
}

/** PUT /api/v1/plan/today/water 请求体：整体覆盖当天饮水量. */
export interface UpdateWaterCmd {
  waterMl: number
}

/** PUT /api/v1/plan/today/sleep 请求体：整体覆盖今天记录的睡眠. */
export interface UpdateSleepCmd {
  sleepHours: number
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

/** 饮食周历上的一天. */
export interface DietDaySummaryVo {
  /** yyyy-MM-dd. */
  date: string
  dayOfWeek: DayOfWeek
  today: boolean
  /** 调整过为 true；否则沿用方案推荐餐单. */
  customized: boolean
  targetKcal: number
  energyKcal: number
  /** 0~100；没有添加食材时为 0. */
  score: number
  /** S/A/B/C/D，没有添加食材时为“-”. */
  grade: string
  status: DietAlertLevel
}

/** GET /api/v1/diet/week 返回：本周周一到周日. */
export interface DietWeekVo {
  /** yyyy-MM-dd（业务时区）. */
  today: string
  days: DietDaySummaryVo[]
}

export interface DietItemVo {
  foodCode: string
  foodName: string
  category: FoodCategory
  grams: number
  /** 按克重生成的份量描述，如 2个、约1.5拳. */
  handPortion: string
  portionUnit: PortionUnitVo
  nutrition: NutritionVo
  highGi: boolean
  warning: FoodWarning | null
  warningLabel: string | null
}

export interface DietMealVo {
  slot: MealSlot
  slotLabel: string
  energyKcal: number
  /** 本餐建议预算 kcal. */
  budgetKcal: number
  items: DietItemVo[]
}

export interface DimensionScoreVo {
  dimension: DietDimension
  label: string
  score: number
  maxScore: number
}

export interface DietAlertVo {
  code: DietAlertCode
  level: DietAlertLevel
  title: string
  detail: string
  /** 一键修正按钮文案；没有时为 null. */
  fixLabel: string | null
  fixAction: DietFixAction | null
  /** 超预算的热量 kcal，只有 OVER_BUDGET 有值. */
  excessKcal: number | null
}

export interface DietEvaluationVo {
  totals: NutritionVo
  score: number
  grade: string
  gradeLabel: string
  status: DietAlertLevel
  uniqueFoods: number
  dimensions: DimensionScoreVo[]
  alerts: DietAlertVo[]
}

/** GET /api/v1/diet/days/{date} 与饮食记录写接口返回. */
export interface DietDayVo {
  date: string
  dayOfWeek: DayOfWeek
  today: boolean
  customized: boolean
  /** 今天按当天打卡的身体状态与训练完成情况计算. */
  targets: DayTargetsVo
  /** 四餐，按餐次顺序排列. */
  meals: DietMealVo[]
  evaluation: DietEvaluationVo
}

export interface DietItemCmd {
  foodCode: string
  grams: number
}

export interface DietMealCmd {
  slot: MealSlot
  items: DietItemCmd[]
}

/** PUT /api/v1/diet/days/{date} 请求体：缺少的餐次视为空. */
export interface SaveDietDayCmd {
  meals: DietMealCmd[]
}

/** POST /api/v1/diet/days/{date}/copy 请求体. */
export interface CopyDietDayCmd {
  /** yyyy-MM-dd，须在本周内. */
  targetDate: string
}

/** GET /api/v1/diet/swaps 列表项. */
export interface SwapOptionVo {
  foodCode: string
  foodName: string
  grams: number
  /** 按换算后克重生成的份量描述. */
  handPortion: string
  nutrition: NutritionVo
  /** 与原食材的热量差 kcal，正数表示更高. */
  kcalDiff: number
  /** 是否为本人的自定义食材（没有食材图片）. */
  custom: boolean
}

/** GET /api/v1/diet/inspirations 列表项. */
export interface MealInspirationVo {
  code: string
  slot: MealSlot
  slotLabel: string
  scene: string
  title: string
  energyKcal: number
  items: DietItemVo[]
}

/** GET /api/v1/diet/eating-out-guides 列表项. */
export interface EatingOutGuideVo {
  scene: string
  recommended: string
  moderate: string
  avoid: string
}

/** GET /api/v1/diet/rescue 返回. */
export interface CheatMealRescueVo {
  excessKcal: number
  fatEquivGrams: number
  perDayTrimKcal: number
  walkMinutes: number
  reassurance: string
  steps: string[]
}
