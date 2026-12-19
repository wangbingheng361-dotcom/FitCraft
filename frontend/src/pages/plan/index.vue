<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { BodyErrorCode } from '@/api/body'
import { ApiError } from '@/api/http'
import {
  PlanErrorCode,
  activateCustomPlan,
  activateTemplatePlan,
  checkCustomPlan,
  endPlan,
  getActivePlan,
  getPrepList,
  getWeekMenu,
  listPlanTemplates,
} from '@/api/plan'
import { listWorkoutRoutines } from '@/api/training'
import type {
  ActivePlanVo,
  CustomPlanCmd,
  DayMenuVo,
  DayOfWeek,
  DietStrategy,
  IssueLevel,
  PlanCheckVo,
  PlanGoal,
  PlanSettingsVo,
  PlanTemplateVo,
  PrepGroupVo,
  WorkoutRoutineVo,
  WorkoutType,
} from '@/api/types'
import {
  DIET_STRATEGY_OPTIONS,
  PLAN_GOAL_OPTIONS,
  WEEKDAY_LABELS,
  WORKOUT_OPTIONS,
  WORKOUT_SHORT_LABELS,
} from '@/constants/labels'
import AppIcon from '@/components/AppIcon.vue'
import BottomSheet from '@/components/BottomSheet.vue'
import { PALETTE } from '@/constants/palette'
import { TAB_ROUTES } from '@/constants/routes'
import { showError } from '@/utils/feedback'

/**
 * 方案中心：当前执行（阶段、一周练吃日历、备餐清单）、方案库、自定义方案把关。
 * 目标热量、餐单克重与安全把关都由后端领域层计算，页面只负责展示和收集参数。
 * 当前执行页以周进度和一周日历为主，阶段说明、备餐清单收进横滑卡片和弹层。
 */

type Segment = 'active' | 'library' | 'custom'

interface PickerChange {
  detail: { value: number | string }
}

/** 自定义编辑器的表单；数字先按字符串收集，提交前只检查格式，范围以后端提示为准. */
interface CustomForm {
  goal: PlanGoal
  dietStrategy: DietStrategy
  deficitKcal: string
  weeklyRateKg: string
  sessionMinutes: string
  schedule: WorkoutType[]
}

const SEGMENTS: { value: Segment; label: string }[] = [
  { value: 'active', label: '执行中' },
  { value: 'library', label: '方案库' },
  { value: 'custom', label: '自定义' },
]

/** 自定义参数的加减步长：只调整输入框里的数字，取值范围以后端把关为准. */
const FIELD_STEPS = {
  deficitKcal: { step: 50, digits: 0 },
  weeklyRateKg: { step: 0.1, digits: 1 },
  sessionMinutes: { step: 5, digits: 0 },
} as const

type StepField = keyof typeof FIELD_STEPS

const STATUS_TONES: Record<PlanCheckVo['status'], string> = {
  SAFE: 'var(--brand)',
  WARN: 'var(--amber)',
  BLOCKED: 'var(--red)',
}

const DAY_ORDER = Object.keys(WEEKDAY_LABELS) as DayOfWeek[]
const WEEKDAYS = Object.values(WEEKDAY_LABELS)

const ISSUE_TONES: Record<IssueLevel, string> = {
  RED: 'var(--red)',
  AMBER: 'var(--amber)',
  GREEN: 'var(--brand)',
}

const segment = ref<Segment>('active')
const loading = ref(false)
/** 加载失败（网络或服务冷启动超时）：显示重试，而不是误显示“还没有方案”. */
const failed = ref(false)
const missingProfile = ref(false)
const busy = ref(false)

const activePlan = ref<ActivePlanVo | null>(null)
const weekMenu = ref<DayMenuVo[]>([])
const prepList = ref<PrepGroupVo[]>([])
const selectedDay = ref(0)
const templates = ref<PlanTemplateVo[]>([])
const routines = ref<WorkoutRoutineVo[]>([])
const prepSheet = ref(false)

const form = reactive<CustomForm>({
  goal: 'FAT_LOSS',
  dietStrategy: 'BALANCED',
  deficitKcal: '350',
  weeklyRateKg: '0.5',
  sessionMinutes: '40',
  schedule: ['UPPER', 'CARDIO', 'REST', 'LOWER', 'CORE', 'REST', 'STRETCH'],
})
const formTouched = ref(false)
const checkResult = ref<PlanCheckVo | null>(null)
/** 结果对应的表单快照，表单改动后提示重新把关. */
const checkedSnapshot = ref('')

const selectedMenu = computed(() => weekMenu.value[selectedDay.value] ?? null)
const selectedRoutine = computed(
  () =>
    routines.value.find((routine) => routine.workout.type === selectedMenu.value?.workout.type) ??
    null,
)
const todayIndex = computed(() =>
  activePlan.value ? DAY_ORDER.indexOf(activePlan.value.todayDayOfWeek) : -1,
)
const currentPhase = computed(
  () => activePlan.value?.phases.find((phase) => phase.week === activePlan.value?.currentWeek) ?? null,
)
const emptyMealText = computed(() =>
  activePlan.value?.settings.dietStrategy === 'FASTING_16_8' ? '断食窗口外' : '本餐不安排',
)
const isFatLoss = computed(() => form.goal === 'FAT_LOSS')
const checkStale = computed(
  () => checkResult.value !== null && checkedSnapshot.value !== JSON.stringify(form),
)
const canActivateCustom = computed(
  () => checkResult.value !== null && !checkStale.value && checkResult.value.status !== 'BLOCKED',
)

onShow(() => {
  loadAll()
})

async function loadAll(): Promise<void> {
  loading.value = true
  failed.value = false
  try {
    const [templateList, routineList] = await Promise.all([
      listPlanTemplates(),
      listWorkoutRoutines(),
    ])
    templates.value = templateList
    routines.value = routineList
    await loadActive()
    if (!formTouched.value) {
      fillForm(activePlan.value?.settings ?? templates.value[0]?.settings)
    }
  } catch (error) {
    failed.value = true
    showError(error)
  } finally {
    loading.value = false
  }
}

/** 加载执行中的方案；没有方案（6003）或未建档（3001）时显示对应的空状态. */
async function loadActive(): Promise<void> {
  try {
    const plan = await getActivePlan()
    const [menu, prep] = await Promise.all([getWeekMenu(), getPrepList()])
    activePlan.value = plan
    weekMenu.value = menu
    prepList.value = prep
    missingProfile.value = false
    selectedDay.value = Math.max(0, DAY_ORDER.indexOf(plan.todayDayOfWeek))
  } catch (error) {
    activePlan.value = null
    weekMenu.value = []
    prepList.value = []
    if (error instanceof ApiError && error.code === PlanErrorCode.NO_ACTIVE_PLAN) {
      return
    }
    if (error instanceof ApiError && error.code === BodyErrorCode.PROFILE_NOT_FOUND) {
      missingProfile.value = true
      return
    }
    throw error
  }
}

function fillForm(settings: PlanSettingsVo | undefined): void {
  if (!settings) {
    return
  }
  form.goal = settings.goal
  form.dietStrategy = settings.dietStrategy
  form.deficitKcal = String(settings.deficitKcal)
  form.weeklyRateKg = String(settings.weeklyRateKg)
  form.sessionMinutes = String(settings.sessionMinutes)
  form.schedule = [...settings.schedule]
}

function markTouched(): void {
  formTouched.value = true
}

function selectGoal(goal: PlanGoal): void {
  form.goal = goal
  markTouched()
}

function selectStrategy(strategy: DietStrategy): void {
  form.dietStrategy = strategy
  markTouched()
}

function onScheduleChange(dayIndex: number, e: PickerChange): void {
  form.schedule[dayIndex] = WORKOUT_OPTIONS[Number(e.detail.value)].value
  markTouched()
}

function workoutIndex(type: WorkoutType): number {
  return WORKOUT_OPTIONS.findIndex((option) => option.value === type)
}

/** 只做必填与数字格式检查；取值范围由后端返回提示. */
function buildCmd(): CustomPlanCmd | null {
  const numbers = [form.deficitKcal, form.weeklyRateKg, form.sessionMinutes]
  if (numbers.some((value) => value.trim() === '' || Number.isNaN(Number(value)))) {
    uni.showToast({ title: '请填写热量缺口、每周减重和单次时长的数字', icon: 'none' })
    return null
  }
  return {
    goal: form.goal,
    dietStrategy: form.dietStrategy,
    deficitKcal: Math.round(Number(form.deficitKcal)),
    weeklyRateKg: Number(form.weeklyRateKg),
    sessionMinutes: Math.round(Number(form.sessionMinutes)),
    schedule: [...form.schedule],
  }
}

async function runCheck(): Promise<void> {
  const cmd = buildCmd()
  if (!cmd) {
    return
  }
  busy.value = true
  try {
    checkResult.value = await checkCustomPlan(cmd)
    checkedSnapshot.value = JSON.stringify(form)
  } catch (error) {
    handlePlanError(error)
  } finally {
    busy.value = false
  }
}

async function applySuggestion(): Promise<void> {
  if (!checkResult.value) {
    return
  }
  fillForm(checkResult.value.suggestedSettings)
  markTouched()
  await runCheck()
}

async function activateCustom(): Promise<void> {
  const cmd = buildCmd()
  if (!cmd || !(await confirmSwitch('我的自定义方案'))) {
    return
  }
  await activate(() => activateCustomPlan(cmd))
}

async function activateTemplate(template: PlanTemplateVo): Promise<void> {
  if (!(await confirmSwitch(template.name))) {
    return
  }
  await activate(() => activateTemplatePlan({ templateCode: template.code }))
}

async function activate(call: () => Promise<ActivePlanVo>): Promise<void> {
  busy.value = true
  try {
    await call()
    uni.showToast({ title: '方案已启用', icon: 'success' })
    segment.value = 'active'
    formTouched.value = false
    await loadActive()
  } catch (error) {
    handlePlanError(error)
  } finally {
    busy.value = false
  }
}

/** 已有执行中的方案时，切换前提醒会从今天重新开始. */
function confirmSwitch(name: string): Promise<boolean> {
  if (!activePlan.value) {
    return Promise.resolve(true)
  }
  return new Promise((resolve) => {
    uni.showModal({
      title: '切换方案',
      content: `将结束「${activePlan.value?.name}」，改为执行「${name}」，从今天的第 1 周开始。`,
      success: (res) => resolve(res.confirm),
      fail: () => resolve(false),
    })
  })
}

async function confirmEndPlan(): Promise<void> {
  const confirmed = await new Promise<boolean>((resolve) => {
    uni.showModal({
      title: '结束方案',
      content: '结束后今日目标将按默认参数计算，可随时重新启用方案。',
      success: (res) => resolve(res.confirm),
      fail: () => resolve(false),
    })
  })
  if (!confirmed) {
    return
  }
  busy.value = true
  try {
    await endPlan()
    await loadActive()
  } catch (error) {
    showError(error)
  } finally {
    busy.value = false
  }
}

/** 安全把关拦截时用弹窗完整展示原因，其它错误用轻提示. */
function handlePlanError(error: unknown): void {
  if (error instanceof ApiError && error.code === PlanErrorCode.PLAN_BLOCKED) {
    uni.showModal({ title: '无法启用', content: error.message, showCancel: false })
    return
  }
  if (error instanceof ApiError && error.code === BodyErrorCode.PROFILE_NOT_FOUND) {
    missingProfile.value = true
  }
  showError(error)
}

function goBody(): void {
  uni.switchTab({ url: TAB_ROUTES.body })
}

function signed(value: number): string {
  return value > 0 ? `+${value}` : String(value)
}

/** 周日历与排期格子只显示星期的最后一个字. */
function weekChar(index: number): string {
  return WEEKDAYS[index].slice(1)
}

/** 加减按钮：在输入框现有数字上加减一个步长. */
function stepField(field: StepField, direction: 1 | -1): void {
  const { step, digits } = FIELD_STEPS[field]
  const current = Number(form[field])
  const base = Number.isNaN(current) ? 0 : current
  form[field] = (base + direction * step).toFixed(digits)
  markTouched()
}

function itemsText(items: DayMenuVo['meals'][number]['items']): string {
  return items.map((item) => `${item.foodName} ${item.grams}g`).join('、')
}
</script>

<template>
  <view class="page">
    <view class="seg top-seg">
      <view
        v-for="item in SEGMENTS"
        :key="item.value"
        class="seg-item"
        :class="{ on: segment === item.value }"
        @tap="segment = item.value"
      >
        {{ item.label }}
      </view>
    </view>

    <view v-if="missingProfile && segment !== 'library'" class="card empty-state">
      <view class="empty-icon">
        <AppIcon name="user" :size="60" :color="PALETTE.brand" />
      </view>
      <text class="empty-title">先建个身体档案</text>
      <text class="empty-desc">方案的热量和安全把关都按你的身体数据计算</text>
      <button class="btn btn-primary" @tap="goBody">去建档</button>
    </view>

    <!-- 执行中 -->
    <template v-else-if="segment === 'active'">
      <view v-if="loading && !activePlan">
        <view class="skeleton sk-hero" />
        <view class="skeleton sk-week" />
      </view>
<view v-else-if="failed" class="card empty-state">
            <view class="empty-icon">
              <AppIcon name="refresh" :size="56" :color="PALETTE.ink3" />
            </view>
            <text class="empty-title">没加载出来</text>
            <text class="empty-desc">网络不太好，点一下再试</text>
            <button class="btn btn-primary" @tap="loadAll">重试</button>
          </view>
      <view v-else-if="!activePlan" class="card empty-state">
        <view class="empty-icon">
          <AppIcon name="target" :size="60" :color="PALETTE.brand" />
        </view>
        <text class="empty-title">还没有执行中的方案</text>
        <text class="empty-desc">挑一套现成方案，或按自己的节奏定制</text>
        <button class="btn btn-primary" @tap="segment = 'library'">去方案库</button>
        <text class="empty-link" @tap="segment = 'custom'">自己定制</text>
      </view>

      <template v-else>
        <view class="hero">
          <text class="hero-k">执行中</text>
          <text class="hero-name">{{ activePlan.name }}</text>
          <view class="hero-weeks">
            <view
              v-for="phase in activePlan.phases"
              :key="phase.week"
              class="hero-week"
              :class="{ done: phase.week < activePlan.currentWeek, now: phase.week === activePlan.currentWeek }"
            />
          </view>
          <view class="hero-progress">
            <text class="hero-progress-main">第 {{ activePlan.currentWeek }}/{{ activePlan.durationWeeks }} 周</text>
            <text v-if="currentPhase" class="hero-progress-sub">{{ currentPhase.title }}</text>
          </view>
          <view class="hero-chips">
            <text class="hero-chip">{{ activePlan.settings.goalLabel }}</text>
            <text class="hero-chip">{{ activePlan.settings.dietStrategyLabel }}</text>
            <text class="hero-chip">每周 {{ activePlan.settings.trainingDays }} 练</text>
            <text class="hero-chip">{{ activePlan.settings.sessionMinutes }} 分钟/次</text>
          </view>
        </view>

        <view v-if="activePlan.completed" class="note note-brand done-note">
          <AppIcon name="check" :size="30" :color="PALETTE.brand" />
          <text>本周期已完成，复测体重后可以启用下一套方案</text>
        </view>

        <!-- 一周练吃日历 -->
        <view class="section-head week-head">
          <text class="section-title">这一周</text>
        </view>
        <view class="week">
          <view
            v-for="(day, index) in weekMenu"
            :key="day.dayOfWeek"
            class="week-day"
            :class="{ on: index === selectedDay, train: day.trainingDay, today: index === todayIndex }"
            @tap="selectedDay = index"
          >
            <text class="week-name">{{ index === todayIndex ? '今' : weekChar(index) }}</text>
            <text class="week-workout">{{ day.workout.shortLabel }}</text>
          </view>
        </view>

        <view v-if="selectedMenu" class="card day">
          <view class="day-head">
            <text class="day-title">{{ selectedMenu.workout.label }}</text>
            <text class="tag" :class="{ 'tag-brand': selectedMenu.trainingDay }">{{ selectedMenu.dietTag }}</text>
          </view>
          <view class="stats">
            <view class="stat">
              <text class="stat-v num">{{ selectedMenu.targetKcal }}</text>
              <text class="stat-k">目标 kcal</text>
            </view>
            <view class="stat">
              <text class="stat-v num">{{ selectedMenu.plannedKcal }}</text>
              <text class="stat-k">餐单 kcal</text>
            </view>
            <view class="stat">
              <text class="stat-v num">{{ selectedMenu.workout.durationMinutes || '—' }}</text>
              <text class="stat-k">训练分钟</text>
            </view>
          </view>

          <view v-if="selectedRoutine && selectedMenu.workout.durationMinutes > 0" class="block">
            <text class="block-title">训练动作</text>
            <view v-for="(exercise, index) in selectedRoutine.exercises" :key="exercise.name" class="ex">
              <text class="ex-no num">{{ index + 1 }}</text>
              <text class="ex-name">{{ exercise.name }}</text>
              <text v-if="exercise.replacedName" class="ex-flag">已替换</text>
              <text class="ex-dose">{{ exercise.sets }}×{{ exercise.reps }}</text>
            </view>
          </view>

          <view class="block">
            <text class="block-title">餐单</text>
            <view v-for="meal in selectedMenu.meals" :key="meal.slot" class="dish">
              <view class="dish-head">
                <text class="dish-slot">{{ meal.slotLabel }}</text>
                <text class="dish-kcal">{{ meal.items.length ? `${meal.energyKcal} kcal` : emptyMealText }}</text>
              </view>
              <text v-if="meal.items.length" class="dish-items">{{ itemsText(meal.items) }}</text>
            </view>
          </view>
        </view>

        <!-- 分周阶段 -->
        <view class="section-head">
          <text class="section-title">阶段安排</text>
        </view>
        <scroll-view scroll-x class="phases" :show-scrollbar="false">
          <view class="phase-row">
            <view
              v-for="phase in activePlan.phases"
              :key="phase.week"
              class="phase"
              :class="{ now: phase.week === activePlan.currentWeek }"
            >
              <text class="phase-week">第 {{ phase.week }} 周</text>
              <text class="phase-title">{{ phase.title }}</text>
              <text class="phase-desc">{{ phase.description }}</text>
            </view>
          </view>
        </scroll-view>

        <view class="card links">
          <view class="list-row" @tap="prepSheet = true">
            <view class="link-icon"><AppIcon name="list" :size="34" :color="PALETTE.brand" /></view>
            <text class="list-label">一周备餐清单</text>
            <AppIcon name="chevron-right" :size="30" :color="PALETTE.ink4" />
          </view>
          <view class="list-row" @tap="segment = 'library'">
            <view class="link-icon"><AppIcon name="swap" :size="34" :color="PALETTE.brand" /></view>
            <text class="list-label">换一套方案</text>
            <AppIcon name="chevron-right" :size="30" :color="PALETTE.ink4" />
          </view>
        </view>
        <text class="end-link" @tap="confirmEndPlan">结束当前方案</text>
      </template>
    </template>

    <!-- 方案库 -->
    <template v-else-if="segment === 'library'">
<view v-if="failed && templates.length === 0" class="card empty-state">
            <view class="empty-icon">
              <AppIcon name="refresh" :size="56" :color="PALETTE.ink3" />
            </view>
            <text class="empty-title">没加载出来</text>
            <text class="empty-desc">网络不太好，点一下再试</text>
            <button class="btn btn-primary" @tap="loadAll">重试</button>
          </view>
      <view v-else-if="loading && templates.length === 0">
        <view class="skeleton sk-tpl" />
        <view class="skeleton sk-tpl" />
      </view>
      <view v-for="template in templates" :key="template.code" class="card tpl">
        <view class="tpl-head">
          <text class="tpl-name">{{ template.name }}</text>
          <text class="tag tag-brand">{{ template.tag }}</text>
        </view>
        <text class="tpl-for">{{ template.suitableFor }}</text>
        <view class="stats tpl-stats">
          <view class="stat">
            <text class="stat-v num">{{ template.durationWeeks }}</text>
            <text class="stat-k">周</text>
          </view>
          <view class="stat">
            <text class="stat-v">{{ template.intensityLabel }}</text>
            <text class="stat-k">强度</text>
          </view>
          <view class="stat">
            <text class="stat-v num">{{ signed(-template.settings.deficitKcal) }}</text>
            <text class="stat-k">kcal/天</text>
          </view>
          <view class="stat">
            <text class="stat-v num">{{ template.settings.trainingDays }}</text>
            <text class="stat-k">练/周</text>
          </view>
        </view>
        <view class="mini-week">
          <view
            v-for="(type, index) in template.settings.schedule"
            :key="index"
            class="mini-day"
            :class="{ rest: type === 'REST' || type === 'STRETCH' }"
          >
            <text class="mini-name">{{ weekChar(index) }}</text>
            <text class="mini-type">{{ WORKOUT_SHORT_LABELS[type] }}</text>
          </view>
        </view>
        <text class="tpl-summary">{{ template.summary }}</text>
        <button
          class="btn btn-block tpl-btn"
          :class="activePlan?.templateCode === template.code ? 'btn-soft' : 'btn-primary'"
          :disabled="busy || activePlan?.templateCode === template.code"
          @tap="activateTemplate(template)"
        >
          {{ activePlan?.templateCode === template.code ? '执行中' : '启用这套方案' }}
        </button>
      </view>
    </template>

    <!-- 自定义 -->
    <template v-else>
      <view class="card">
        <text class="field-label">目标</text>
        <view class="chips">
          <view
            v-for="option in PLAN_GOAL_OPTIONS"
            :key="option.value"
            class="chip"
            :class="{ on: form.goal === option.value }"
            @tap="selectGoal(option.value)"
          >
            {{ option.label }}
          </view>
        </view>
        <text class="field-label field-gap">饮食策略</text>
        <view class="chips">
          <view
            v-for="option in DIET_STRATEGY_OPTIONS"
            :key="option.value"
            class="chip"
            :class="{ on: form.dietStrategy === option.value }"
            @tap="selectStrategy(option.value)"
          >
            {{ option.label }}
          </view>
        </view>
      </view>

      <view class="card steppers">
        <view class="stepper" :class="{ disabled: !isFatLoss }">
          <text class="stepper-label">每日热量缺口</text>
          <view class="stepper-ctrl">
            <view class="step-btn" @tap="isFatLoss && stepField('deficitKcal', -1)">
              <AppIcon name="minus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
            <input v-model="form.deficitKcal" class="stepper-input num" type="number" :disabled="!isFatLoss" @input="markTouched" />
            <view class="step-btn" @tap="isFatLoss && stepField('deficitKcal', 1)">
              <AppIcon name="plus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
          </view>
          <text class="stepper-unit">kcal</text>
        </view>
        <view class="stepper" :class="{ disabled: !isFatLoss }">
          <text class="stepper-label">每周减重</text>
          <view class="stepper-ctrl">
            <view class="step-btn" @tap="isFatLoss && stepField('weeklyRateKg', -1)">
              <AppIcon name="minus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
            <input v-model="form.weeklyRateKg" class="stepper-input num" type="digit" :disabled="!isFatLoss" @input="markTouched" />
            <view class="step-btn" @tap="isFatLoss && stepField('weeklyRateKg', 1)">
              <AppIcon name="plus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
          </view>
          <text class="stepper-unit">kg</text>
        </view>
        <view class="stepper">
          <text class="stepper-label">单次训练</text>
          <view class="stepper-ctrl">
            <view class="step-btn" @tap="stepField('sessionMinutes', -1)">
              <AppIcon name="minus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
            <input v-model="form.sessionMinutes" class="stepper-input num" type="number" @input="markTouched" />
            <view class="step-btn" @tap="stepField('sessionMinutes', 1)">
              <AppIcon name="plus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
          </view>
          <text class="stepper-unit">分钟</text>
        </view>
        <text v-if="!isFatLoss" class="hint">非减脂目标的热量按目标预设计算</text>
      </view>

      <view class="card">
        <text class="field-label">每周排期 <text class="field-sub">点格子切换</text></text>
        <view class="schedule">
          <picker
            v-for="(type, index) in form.schedule"
            :key="index"
            class="schedule-pick"
            :range="WORKOUT_OPTIONS"
            range-key="label"
            :value="workoutIndex(type)"
            @change="onScheduleChange(index, $event)"
          >
            <view class="sched" :class="{ rest: type === 'REST' || type === 'STRETCH' }">
              <text class="sched-day">{{ weekChar(index) }}</text>
              <text class="sched-type">{{ WORKOUT_SHORT_LABELS[type] }}</text>
            </view>
          </picker>
        </view>
      </view>

      <button class="btn btn-primary btn-block check-btn" :disabled="busy" @tap="runCheck">
        <AppIcon name="shield" :size="34" color="#ffffff" />
        <text class="btn-text">{{ busy ? '把关中…' : '安全把关' }}</text>
      </button>

      <template v-if="checkResult">
        <view class="card result">
          <view class="result-head">
            <view class="result-badge" :style="{ background: STATUS_TONES[checkResult.status] }">
              <text class="result-score num">{{ checkResult.score }}</text>
            </view>
            <view class="result-main">
              <text class="result-status" :style="{ color: STATUS_TONES[checkResult.status] }">
                {{ checkResult.statusLabel }}
              </text>
              <text class="result-meta">预计 {{ checkResult.estimatedWeeks }} 周达成目标</text>
            </view>
          </view>
          <view class="stats result-stats">
            <view class="stat">
              <text class="stat-v num">{{ checkResult.trainingDayKcal }}</text>
              <text class="stat-k">训练日 kcal</text>
            </view>
            <view class="stat">
              <text class="stat-v num">{{ checkResult.restDayKcal }}</text>
              <text class="stat-k">休息日 kcal</text>
            </view>
            <view class="stat">
              <text class="stat-v num">{{ checkResult.trainingDays }}</text>
              <text class="stat-k">练/周</text>
            </view>
          </view>
          <view v-if="checkStale" class="note note-amber stale">
            <AppIcon name="info" :size="30" :color="PALETTE.amber" />
            <text>参数改过了，重新把关后才能启用</text>
          </view>
          <view v-for="issue in checkResult.issues" :key="issue.code" class="issue">
            <view class="issue-dot" :style="{ background: ISSUE_TONES[issue.level] }" />
            <view class="issue-body">
              <text class="issue-title">{{ issue.title }}</text>
              <text class="issue-detail">{{ issue.detail }}</text>
            </view>
          </view>
        </view>
        <view class="btn-row">
          <button v-if="checkResult.status !== 'SAFE'" class="btn btn-soft" :disabled="busy" @tap="applySuggestion">
            一键修正
          </button>
          <button class="btn btn-primary" :disabled="busy || !canActivateCustom" @tap="activateCustom">
            启用
          </button>
        </view>
      </template>
    </template>

    <BottomSheet v-if="prepSheet" title="一周备餐清单" @close="prepSheet = false">
      <view v-for="group in prepList" :key="group.category" class="prep-group">
        <text class="prep-title">{{ group.categoryLabel }}</text>
        <view v-for="item in group.items" :key="item.foodCode" class="prep-item">
          <text class="prep-name">{{ item.foodName }}</text>
          <text class="prep-amount"><text class="num">{{ item.totalGrams }}</text>g</text>
          <text class="prep-times">{{ item.times }} 餐</text>
        </view>
      </view>
      <text class="prep-hint">外食饮品不计入；克重为生重估算，按包装取整采购即可</text>
    </BottomSheet>
  </view>
</template>

<style scoped>
.top-seg {
  margin-bottom: 28rpx;
}

.empty-link {
  margin-top: 24rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: var(--brand-dark);
}

/* 执行中：头图 */
.hero {
  padding: 36rpx 32rpx 32rpx;
  border-radius: var(--r-xl);
  background: var(--brand-grad);
  box-shadow: var(--shadow-float);
  color: #ffffff;
}

.hero-k {
  font-size: 22rpx;
  opacity: 0.8;
}

.hero-name {
  display: block;
  margin-top: 4rpx;
  font-size: 40rpx;
  font-weight: 800;
}

.hero-weeks {
  display: flex;
  gap: 10rpx;
  margin-top: 28rpx;
}

.hero-week {
  flex: 1;
  height: 12rpx;
  border-radius: 12rpx;
  background: rgba(255, 255, 255, 0.25);
}

.hero-week.done {
  background: rgba(255, 255, 255, 0.7);
}

.hero-week.now {
  background: #ffffff;
}

.hero-progress {
  display: flex;
  align-items: baseline;
  gap: 16rpx;
  margin-top: 14rpx;
}

.hero-progress-main {
  font-size: 28rpx;
  font-weight: 700;
}

.hero-progress-sub {
  font-size: 24rpx;
  opacity: 0.85;
}

.hero-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 24rpx;
}

.hero-chip {
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.18);
  font-size: 22rpx;
}

.done-note {
  margin-top: 24rpx;
}

/* 一周日历 */
.week-head {
  margin-top: 40rpx;
}

.week {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.week-day {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 88rpx;
  padding: 16rpx 0;
  border-radius: 28rpx;
  background: var(--bg-card);
}

.week-day.train {
  background: var(--brand-soft);
}

.week-name {
  font-size: 22rpx;
  color: var(--ink-3);
}

.week-day.today .week-name {
  font-weight: 700;
  color: var(--brand);
}

.week-workout {
  margin-top: 6rpx;
  font-size: 23rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.week-day.on {
  background: var(--ink-1);
}

.week-day.on .week-name,
.week-day.on .week-workout {
  color: #ffffff;
}

.day-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.day-title {
  font-size: 32rpx;
  font-weight: 700;
}

.stats {
  display: flex;
  margin-top: 24rpx;
  padding: 20rpx 0;
  border-radius: var(--r-lg);
  background: var(--bg-subtle);
}

.stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat + .stat {
  border-left: 1px solid var(--line-strong);
}

.stat-v {
  font-size: 32rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.stat-k {
  margin-top: 2rpx;
  font-size: 21rpx;
  color: var(--ink-3);
}

.block {
  margin-top: 28rpx;
}

.block-title {
  display: block;
  margin-bottom: 8rpx;
  font-size: 24rpx;
  font-weight: 700;
  color: var(--ink-3);
}

.ex {
  display: flex;
  align-items: center;
  gap: 16rpx;
  height: 64rpx;
}

.ex-no {
  width: 36rpx;
  font-size: 24rpx;
  color: var(--ink-3);
}

.ex-name {
  flex: 1;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 27rpx;
}

.ex-flag {
  padding: 0 10rpx;
  border-radius: 8rpx;
  background: var(--amber-soft);
  font-size: 20rpx;
  color: var(--amber);
}

.ex-dose {
  font-size: 23rpx;
  color: var(--ink-3);
}

.dish {
  padding: 14rpx 0;
  border-bottom: 1px solid var(--line);
}

.dish:last-child {
  border-bottom: none;
}

.dish-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.dish-slot {
  font-size: 27rpx;
  font-weight: 600;
}

.dish-kcal {
  font-size: 23rpx;
  color: var(--ink-3);
}

.dish-items {
  display: block;
  margin-top: 4rpx;
  font-size: 23rpx;
  line-height: 1.6;
  color: var(--ink-2);
}

/* 阶段 */
.phases {
  margin: 0 -32rpx 24rpx;
  white-space: nowrap;
}

.phase-row {
  display: inline-flex;
  gap: 20rpx;
  padding: 0 32rpx 8rpx;
}

.phase {
  display: inline-flex;
  flex-direction: column;
  width: 280rpx;
  padding: 24rpx;
  border-radius: var(--r-xl);
  background: var(--bg-card);
  box-shadow: var(--shadow-card);
  white-space: normal;
}

.phase.now {
  background: var(--ink-1);
}

.phase-week {
  font-size: 22rpx;
  color: var(--ink-3);
}

.phase-title {
  margin-top: 6rpx;
  font-size: 29rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.phase-desc {
  margin-top: 8rpx;
  font-size: 23rpx;
  line-height: 1.5;
  color: var(--ink-2);
}

.phase.now .phase-week,
.phase.now .phase-desc {
  color: rgba(255, 255, 255, 0.7);
}

.phase.now .phase-title {
  color: #ffffff;
}

.links {
  padding: 8rpx 28rpx;
}

.link-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 64rpx;
  height: 64rpx;
  margin-right: 20rpx;
  border-radius: 20rpx;
  background: var(--brand-soft);
}

.end-link {
  display: block;
  margin-top: 24rpx;
  text-align: center;
  font-size: 25rpx;
  color: var(--ink-3);
}

/* 方案库 */
.tpl-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.tpl-name {
  font-size: 34rpx;
  font-weight: 800;
}

.tpl-for {
  display: block;
  margin-top: 6rpx;
  font-size: 24rpx;
  color: var(--ink-3);
}

.tpl-stats {
  margin-top: 20rpx;
}

.mini-week {
  display: flex;
  gap: 8rpx;
  margin-top: 20rpx;
}

.mini-day {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10rpx 0;
  border-radius: 16rpx;
  background: var(--brand-soft);
}

.mini-day.rest {
  background: var(--bg-subtle);
}

.mini-name {
  font-size: 19rpx;
  color: var(--ink-3);
}

.mini-type {
  margin-top: 2rpx;
  font-size: 21rpx;
  font-weight: 600;
  color: var(--ink-1);
}

.tpl-summary {
  display: block;
  margin-top: 20rpx;
  font-size: 24rpx;
  line-height: 1.6;
  color: var(--ink-2);
}

.tpl-btn {
  margin-top: 24rpx;
}

/* 自定义 */
.field-label {
  display: block;
  margin-bottom: 16rpx;
  font-size: 26rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.field-sub {
  margin-left: 8rpx;
  font-size: 22rpx;
  font-weight: 400;
  color: var(--ink-3);
}

.field-gap {
  margin-top: 32rpx;
}

.steppers {
  padding: 12rpx 32rpx;
}

.stepper {
  display: flex;
  align-items: center;
  height: 112rpx;
  border-bottom: 1px solid var(--line);
}

.stepper:last-of-type {
  border-bottom: none;
}

.stepper.disabled {
  opacity: 0.4;
}

.stepper-label {
  flex: 1;
  font-size: 27rpx;
}

.stepper-ctrl {
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.step-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60rpx;
  height: 60rpx;
  border-radius: 50%;
  background: var(--bg-subtle);
}

.stepper-input {
  width: 120rpx;
  height: 60rpx;
  background: transparent;
  text-align: center;
  font-size: 32rpx;
  color: var(--ink-1);
}

.stepper-unit {
  width: 64rpx;
  margin-left: 8rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.schedule {
  display: flex;
  gap: 8rpx;
}

.schedule-pick {
  flex: 1;
}

.sched {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16rpx 0;
  border-radius: 20rpx;
  background: var(--brand-soft);
}

.sched.rest {
  background: var(--bg-subtle);
}

.sched-day {
  font-size: 21rpx;
  color: var(--ink-3);
}

.sched-type {
  margin-top: 4rpx;
  font-size: 23rpx;
  font-weight: 700;
}

.check-btn {
  margin: 8rpx 0 24rpx;
}

.btn-text {
  margin-left: 10rpx;
}

.result-head {
  display: flex;
  align-items: center;
  gap: 24rpx;
}

.result-badge {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 104rpx;
  height: 104rpx;
  border-radius: 32rpx;
}

.result-score {
  font-size: 44rpx;
  color: #ffffff;
}

.result-status {
  display: block;
  font-size: 34rpx;
  font-weight: 800;
}

.result-meta {
  font-size: 24rpx;
  color: var(--ink-3);
}

.result-stats {
  margin-bottom: 8rpx;
}

.stale {
  margin-top: 16rpx;
}

.issue {
  display: flex;
  align-items: flex-start;
  gap: 18rpx;
  padding: 20rpx 0;
  border-bottom: 1px solid var(--line);
}

.issue:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.issue-dot {
  flex: none;
  width: 16rpx;
  height: 16rpx;
  margin-top: 14rpx;
  border-radius: 50%;
}

.issue-body {
  flex: 1;
}

.issue-title {
  display: block;
  font-size: 27rpx;
  font-weight: 700;
}

.issue-detail {
  display: block;
  margin-top: 4rpx;
  font-size: 24rpx;
  line-height: 1.6;
  color: var(--ink-2);
}

/* 备餐清单 */
.prep-group {
  margin-bottom: 20rpx;
}

.prep-title {
  display: block;
  padding: 8rpx 0;
  font-size: 24rpx;
  font-weight: 700;
  color: var(--ink-3);
}

.prep-item {
  display: flex;
  align-items: center;
  height: 72rpx;
  border-bottom: 1px solid var(--line);
}

.prep-name {
  flex: 1;
  font-size: 27rpx;
}

.prep-amount {
  font-size: 22rpx;
  color: var(--ink-3);
}

.prep-amount .num {
  font-size: 30rpx;
  color: var(--ink-1);
}

.prep-times {
  width: 96rpx;
  text-align: right;
  font-size: 22rpx;
  color: var(--ink-3);
}

.prep-hint {
  display: block;
  padding: 8rpx 0 16rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

/* 加载骨架 */
.sk-hero {
  height: 320rpx;
  margin-bottom: 24rpx;
}

.sk-week {
  height: 300rpx;
}

.sk-tpl {
  height: 480rpx;
  margin-bottom: 24rpx;
}
</style>
