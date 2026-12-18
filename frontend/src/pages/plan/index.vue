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
import { TAB_ROUTES } from '@/constants/routes'
import { showError } from '@/utils/feedback'

/**
 * 方案中心：当前执行（阶段、一周练吃日历、备餐清单）、方案库、自定义方案把关。
 * 目标热量、餐单克重与安全把关都由后端领域层计算，页面只负责展示和收集参数。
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
  { value: 'active', label: '当前执行' },
  { value: 'library', label: '方案库' },
  { value: 'custom', label: '自定义把关' },
]

const DAY_ORDER = Object.keys(WEEKDAY_LABELS) as DayOfWeek[]
const WEEKDAYS = Object.values(WEEKDAY_LABELS)

const ISSUE_TAG: Record<IssueLevel, string> = {
  RED: 'tag-red',
  AMBER: 'tag-amber',
  GREEN: 'tag-brand',
}

const ISSUE_TEXT: Record<IssueLevel, string> = {
  RED: '拦截',
  AMBER: '提醒',
  GREEN: '通过',
}

const segment = ref<Segment>('active')
const loading = ref(false)
const missingProfile = ref(false)
const busy = ref(false)

const activePlan = ref<ActivePlanVo | null>(null)
const weekMenu = ref<DayMenuVo[]>([])
const prepList = ref<PrepGroupVo[]>([])
const selectedDay = ref(0)
const templates = ref<PlanTemplateVo[]>([])
const routines = ref<WorkoutRoutineVo[]>([])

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
</script>

<template>
  <view class="page">
    <view class="seg">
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

    <view v-if="missingProfile && segment !== 'library'" class="card">
      <text class="card-title">先完善身体档案</text>
      <text class="card-desc">方案的热量目标和安全把关都依据你的身高、体重与活动水平计算。</text>
      <button class="btn btn-primary btn-block gap-top" @tap="goBody">去填写</button>
    </view>

    <!-- 当前执行 -->
    <template v-else-if="segment === 'active'">
      <view v-if="loading && !activePlan" class="empty">加载中…</view>
      <view v-else-if="!activePlan" class="card">
        <text class="card-title">还没有启用减脂方案</text>
        <text class="card-desc">从方案库挑一套，或自定义练与吃的参数，通过安全把关后即可启用。</text>
        <view class="btn-row gap-top">
          <button class="btn btn-primary" @tap="segment = 'library'">去方案库</button>
          <button class="btn btn-soft" @tap="segment = 'custom'">自定义方案</button>
        </view>
      </view>

      <template v-else>
        <view class="card hero">
          <view class="hero-head">
            <text class="hero-name">{{ activePlan.name }}</text>
            <text class="hero-week">第 {{ activePlan.currentWeek }}/{{ activePlan.durationWeeks }} 周</text>
          </view>
          <text class="hero-meta">
            {{ activePlan.settings.goalLabel }} · {{ activePlan.settings.dietStrategyLabel }} · 每周
            {{ activePlan.settings.trainingDays }} 练 · 单次 {{ activePlan.settings.sessionMinutes }} 分钟
          </text>
          <text class="hero-meta">{{ activePlan.startDate }} 开始</text>
          <text v-if="activePlan.completed" class="hero-done">本周期已完成，可以复测体重后启用下一套方案</text>
        </view>

        <view class="sec-bar">分周阶段</view>
        <view class="card">
          <view
            v-for="phase in activePlan.phases"
            :key="phase.week"
            class="phase"
            :class="{ current: phase.week === activePlan.currentWeek }"
          >
            <text class="phase-week">W{{ phase.week }}</text>
            <view class="phase-body">
              <text class="phase-title">{{ phase.title }}</text>
              <text class="phase-desc">{{ phase.description }}</text>
            </view>
          </view>
        </view>

        <view class="sec-bar">一周练吃日历</view>
        <view class="week-strip">
          <view
            v-for="(day, index) in weekMenu"
            :key="day.dayOfWeek"
            class="day-cell"
            :class="{ on: index === selectedDay, train: day.trainingDay }"
            @tap="selectedDay = index"
          >
            <text class="day-name">{{ WEEKDAYS[index] }}</text>
            <text class="day-workout">{{ day.workout.shortLabel }}</text>
            <text class="day-kcal">{{ day.targetKcal }}</text>
          </view>
        </view>

        <view v-if="selectedMenu" class="card">
          <view class="day-head">
            <text class="card-title">{{ WEEKDAY_LABELS[selectedMenu.dayOfWeek] }} · {{ selectedMenu.workout.label }}</text>
            <text class="tag" :class="{ 'tag-brand': selectedMenu.trainingDay }">{{ selectedMenu.dietTag }}</text>
          </view>
          <text class="card-desc">{{ selectedMenu.workout.focus }}</text>
          <text v-if="selectedMenu.workout.durationMinutes > 0" class="card-desc">
            约 {{ selectedMenu.workout.durationMinutes }} 分钟 · 消耗约 {{ selectedMenu.workout.energyKcal }} kcal
          </text>
          <view v-if="selectedRoutine" class="routine">
            <view v-for="(exercise, index) in selectedRoutine.exercises" :key="exercise.name" class="routine-item">
              <text>
                {{ index + 1 }}. {{ exercise.name }}
                <text v-if="exercise.replacedName" class="routine-replaced">（已替换）</text>
              </text>
              <text class="routine-dose">{{ exercise.sets }} 组 × {{ exercise.reps }}</text>
            </view>
          </view>
          <view class="kcal-line">
            <text>目标 {{ selectedMenu.targetKcal }} kcal</text>
            <text>餐单合计 {{ selectedMenu.plannedKcal }} kcal</text>
          </view>
          <view v-for="meal in selectedMenu.meals" :key="meal.slot" class="meal">
            <view class="meal-head">
              <text class="meal-slot">{{ meal.slotLabel }}</text>
              <text class="meal-kcal">{{ meal.items.length ? `${meal.energyKcal} kcal` : emptyMealText }}</text>
            </view>
            <view v-for="item in meal.items" :key="item.foodCode" class="meal-item">
              <text>{{ item.foodName }}</text>
              <text class="meal-grams">{{ item.grams }}g · {{ item.energyKcal }} kcal</text>
            </view>
          </view>
        </view>

        <view class="sec-bar">一周备餐清单</view>
        <view class="card">
          <view v-for="group in prepList" :key="group.category" class="prep-group">
            <text class="prep-title">{{ group.categoryLabel }}</text>
            <view v-for="item in group.items" :key="item.foodCode" class="prep-item">
              <text>{{ item.foodName }}</text>
              <text class="prep-amount">{{ item.totalGrams }}g · {{ item.times }} 餐</text>
            </view>
          </view>
          <text class="card-desc">外食饮品不计入采购；克重为生重估算，按实际包装取整采购即可。</text>
        </view>

        <button class="btn btn-soft btn-block gap-top" :disabled="busy" @tap="confirmEndPlan">结束当前方案</button>
      </template>
    </template>

    <!-- 方案库 -->
    <template v-else-if="segment === 'library'">
      <view v-if="loading && templates.length === 0" class="empty">加载中…</view>
      <view v-for="template in templates" :key="template.code" class="card">
        <view class="tpl-head">
          <text class="card-title">{{ template.name }}</text>
          <text class="tag tag-brand">{{ template.tag }}</text>
        </view>
        <text class="tpl-for">{{ template.suitableFor }}</text>
        <text class="card-desc">{{ template.summary }}</text>
        <view class="tpl-facts">
          <text class="tag">{{ template.settings.goalLabel }}</text>
          <text class="tag">{{ template.settings.dietStrategyLabel }}</text>
          <text class="tag">强度{{ template.intensityLabel }}</text>
          <text class="tag">{{ template.durationWeeks }} 周</text>
          <text class="tag">热量 {{ signed(-template.settings.deficitKcal) }} kcal/天</text>
        </view>
        <view class="mini-week">
          <view v-for="(type, index) in template.settings.schedule" :key="index" class="mini-day">
            <text class="mini-name">{{ WEEKDAYS[index].slice(1) }}</text>
            <text class="mini-type">{{ WORKOUT_SHORT_LABELS[type] }}</text>
          </view>
        </view>
        <button
          class="btn btn-block gap-top"
          :class="activePlan?.templateCode === template.code ? 'btn-soft' : 'btn-primary'"
          :disabled="busy || activePlan?.templateCode === template.code"
          @tap="activateTemplate(template)"
        >
          {{ activePlan?.templateCode === template.code ? '执行中' : '安全把关并启用' }}
        </button>
      </view>
    </template>

    <!-- 自定义把关 -->
    <template v-else>
      <view class="sec-bar">目标与饮食</view>
      <view class="card">
        <text class="field-label">方案目标</text>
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
        <text class="field-label gap-top">饮食策略</text>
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

      <view class="card form">
        <view class="row">
          <text class="row-label">热量缺口 (kcal/天)</text>
          <input v-model="form.deficitKcal" class="row-input" type="number" :disabled="!isFatLoss" @input="markTouched" />
        </view>
        <view class="row">
          <text class="row-label">每周减重 (kg)</text>
          <input v-model="form.weeklyRateKg" class="row-input" type="digit" :disabled="!isFatLoss" @input="markTouched" />
        </view>
        <view class="row">
          <text class="row-label">单次训练 (分钟)</text>
          <input v-model="form.sessionMinutes" class="row-input" type="number" @input="markTouched" />
        </view>
      </view>
      <text v-if="!isFatLoss" class="hint">非减脂目标的热量与体重变化按目标预设值计算。</text>

      <view class="sec-bar">每周排期</view>
      <view class="card form">
        <picker
          v-for="(type, index) in form.schedule"
          :key="index"
          :range="WORKOUT_OPTIONS"
          range-key="label"
          :value="workoutIndex(type)"
          @change="onScheduleChange(index, $event)"
        >
          <view class="row">
            <text class="row-label">{{ WEEKDAYS[index] }}</text>
            <text class="row-value">{{ WORKOUT_OPTIONS[workoutIndex(type)].label }}</text>
          </view>
        </picker>
      </view>

      <button class="btn btn-primary btn-block gap-top" :disabled="busy" @tap="runCheck">
        {{ busy ? '把关中…' : '安全把关' }}
      </button>

      <template v-if="checkResult">
        <view class="card result" :class="`result-${checkResult.status.toLowerCase()}`">
          <view class="result-head">
            <text class="result-status">{{ checkResult.statusLabel }}</text>
            <text class="result-score">{{ checkResult.score }} 分</text>
          </view>
          <text class="result-meta">
            训练日 {{ checkResult.trainingDayKcal }} kcal · 休息日 {{ checkResult.restDayKcal }} kcal · 每周
            {{ checkResult.trainingDays }} 练 · 预计 {{ checkResult.estimatedWeeks }} 周达成目标
          </text>
          <text v-if="checkStale" class="result-stale">参数已修改，请重新把关</text>
        </view>
        <view v-for="issue in checkResult.issues" :key="issue.code" class="card issue">
          <view class="issue-head">
            <text class="tag" :class="ISSUE_TAG[issue.level]">{{ ISSUE_TEXT[issue.level] }}</text>
            <text class="issue-title">{{ issue.title }}</text>
          </view>
          <text class="card-desc">{{ issue.detail }}</text>
        </view>
        <view class="btn-row">
          <button
            v-if="checkResult.status !== 'SAFE'"
            class="btn btn-soft"
            :disabled="busy"
            @tap="applySuggestion"
          >
            一键修正
          </button>
          <button class="btn btn-primary" :disabled="busy || !canActivateCustom" @tap="activateCustom">
            启用自定义方案
          </button>
        </view>
      </template>
    </template>
  </view>
</template>

<style scoped>
.seg {
  display: flex;
  padding: 6rpx;
  margin-bottom: 24rpx;
  border-radius: var(--r-lg);
  background: var(--bg-subtle);
}

.seg-item {
  flex: 1;
  padding: 16rpx 0;
  text-align: center;
  border-radius: var(--r-md);
  font-size: 26rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.seg-item.on {
  background: var(--bg-card);
  color: var(--brand-dark);
}

.gap-top {
  margin-top: 24rpx;
}

.btn-row {
  display: flex;
  gap: 20rpx;
}

.btn-row .btn {
  flex: 1;
}

.hero {
  background: var(--brand);
  border-color: var(--brand);
  color: #ffffff;
}

.hero-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
}

.hero-name {
  font-size: 34rpx;
  font-weight: 700;
}

.hero-week {
  font-size: 26rpx;
  font-weight: 600;
}

.hero-meta {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  opacity: 0.85;
}

.hero-done {
  display: block;
  margin-top: 14rpx;
  font-size: 24rpx;
  font-weight: 600;
}

.phase {
  display: flex;
  padding: 16rpx 0;
  border-top: 1px solid var(--line);
}

.phase:first-child {
  border-top: none;
}

.phase-week {
  width: 70rpx;
  font-size: 24rpx;
  font-weight: 700;
  color: var(--ink-3);
}

.phase.current .phase-week,
.phase.current .phase-title {
  color: var(--brand-dark);
}

.phase-body {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.phase-title {
  font-size: 27rpx;
  font-weight: 600;
}

.phase-desc {
  margin-top: 4rpx;
  font-size: 23rpx;
  color: var(--ink-2);
}

.week-strip {
  display: flex;
  gap: 10rpx;
  margin-bottom: 20rpx;
}

.day-cell {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 14rpx 0;
  border-radius: var(--r-md);
  border: 1px solid var(--line);
  background: var(--bg-card);
}

.day-cell.train {
  background: var(--brand-soft);
  border-color: var(--brand-border);
}

.day-cell.on {
  border-color: var(--brand);
  box-shadow: 0 0 0 2rpx var(--brand);
}

.day-name {
  font-size: 20rpx;
  color: var(--ink-3);
}

.day-workout {
  margin: 6rpx 0;
  font-size: 23rpx;
  font-weight: 700;
}

.day-kcal {
  font-size: 19rpx;
  color: var(--ink-2);
}

.day-head,
.tpl-head,
.meal-head,
.result-head,
.issue-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16rpx;
}

.routine {
  margin-top: 12rpx;
}

.routine-item {
  display: flex;
  justify-content: space-between;
  padding: 6rpx 0;
  font-size: 24rpx;
  color: var(--ink-2);
}

.routine-replaced {
  color: var(--amber);
}

.routine-dose {
  flex-shrink: 0;
  margin-left: 16rpx;
  color: var(--ink-3);
}

.kcal-line {
  display: flex;
  justify-content: space-between;
  margin: 16rpx 0 4rpx;
  padding: 14rpx 20rpx;
  border-radius: var(--r-md);
  background: var(--bg-subtle);
  font-size: 24rpx;
  font-weight: 600;
}

.meal {
  padding: 14rpx 0;
  border-top: 1px solid var(--line);
}

.meal-slot {
  font-size: 26rpx;
  font-weight: 700;
}

.meal-kcal,
.meal-grams,
.prep-amount {
  font-size: 23rpx;
  color: var(--ink-2);
}

.meal-item,
.prep-item {
  display: flex;
  justify-content: space-between;
  margin-top: 8rpx;
  font-size: 25rpx;
}

.prep-group {
  margin-bottom: 20rpx;
}

.prep-title {
  font-size: 26rpx;
  font-weight: 700;
  color: var(--brand-dark);
}

.tpl-for {
  display: block;
  margin-top: 6rpx;
  font-size: 23rpx;
  font-weight: 600;
  color: var(--brand-dark);
}

.tpl-facts {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-top: 14rpx;
}

.mini-week {
  display: flex;
  gap: 8rpx;
  margin-top: 16rpx;
}

.mini-day {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 8rpx 0;
  border-radius: var(--r-sm);
  background: var(--bg-subtle);
}

.mini-name {
  font-size: 19rpx;
  color: var(--ink-3);
}

.mini-type {
  font-size: 21rpx;
  font-weight: 600;
}

.field-label {
  display: block;
  margin-bottom: 14rpx;
  font-size: 25rpx;
  color: var(--ink-2);
}

.form {
  padding-top: 6rpx;
  padding-bottom: 6rpx;
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 92rpx;
  border-top: 1px solid var(--line);
}

.form > .row:first-child,
.form > picker:first-child .row {
  border-top: none;
}

.row-label {
  font-size: 27rpx;
  color: var(--ink-2);
}

.row-value {
  font-size: 27rpx;
  font-weight: 600;
}

.row-input {
  flex: 1;
  margin-left: 24rpx;
  text-align: right;
  font-size: 27rpx;
  font-weight: 600;
}

.hint {
  display: block;
  margin: -8rpx 8rpx 12rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.result {
  margin-top: 24rpx;
}

.result-safe {
  background: var(--brand-soft);
  border-color: var(--brand-border);
}

.result-warn {
  background: var(--amber-soft);
  border-color: var(--amber-soft);
}

.result-blocked {
  background: var(--red-soft);
  border-color: var(--red-soft);
}

.result-status {
  font-size: 32rpx;
  font-weight: 700;
}

.result-safe .result-status {
  color: var(--brand-dark);
}

.result-warn .result-status {
  color: var(--amber);
}

.result-blocked .result-status {
  color: var(--red);
}

.result-score {
  font-size: 30rpx;
  font-weight: 700;
}

.result-meta {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  color: var(--ink-2);
}

.result-stale {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  font-weight: 600;
  color: var(--amber);
}

.issue-head {
  justify-content: flex-start;
}

.issue-head .tag {
  flex-shrink: 0;
}

.issue-title {
  font-size: 26rpx;
  font-weight: 600;
}
</style>
