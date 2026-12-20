<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import PlanLibrary from './PlanLibrary.vue'
import CoverArt from './CoverArt.vue'
import WeekStrip from './WeekStrip.vue'
import RoutinePanel from './RoutinePanel.vue'
import MealPanel from './MealPanel.vue'
import PhaseList from './PhaseList.vue'
import ScheduleEditor from './ScheduleEditor.vue'
import ProgressRing from '@/components/ProgressRing.vue'
import type { IconName } from '@/constants/icons'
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
} from '@/constants/labels'
import AppIcon from '@/components/AppIcon.vue'
import BottomSheet from '@/components/BottomSheet.vue'
import { PALETTE } from '@/constants/palette'
import { TAB_ROUTES } from '@/constants/routes'
import { showError } from '@/utils/feedback'

/**
 * 方案中心：当前执行（阶段、一周练吃日历、备餐清单）、方案库、自定义方案把关。
 * 目标热量、餐单克重与安全把关都由后端领域层计算，页面只负责展示和收集参数。
 * 当前执行页以周进度和一周日历为主，阶段说明、备餐清单收进弹层。
 */

type Segment = 'active' | 'library' | 'custom'

const GOAL_ICONS: Record<PlanGoal, IconName> = {
  MAINTAIN: 'leaf',
  FAT_LOSS: 'flame',
  RECOMP: 'target',
  MUSCLE_GAIN: 'dumbbell',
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
const panel = ref<'' | 'phases' | 'manage' | 'prep' | 'strategy' | 'check'>('')
const weekWorkouts = computed(() => weekMenu.value.map((day) => day.workout.type))
/** 只记录当前清单上的临时勾选，清单内容变化后清空。 */
const checkedFoods = ref<string[]>([])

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
const strategyName = computed(() =>
  DIET_STRATEGY_OPTIONS.find((item) => item.value === form.dietStrategy)?.label,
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
    missingProfile.value = templateList.length > 0 && templateList[0].assessment === null
    routines.value = routineList
    await loadActive()
    if (!formTouched.value) {
      const defaultPlan = templateList.find((item) => item.settings.goal === form.goal)
      fillForm(activePlan.value?.settings ?? defaultPlan?.settings)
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
    const planChanged = activePlan.value?.templateCode !== plan.templateCode ||
      activePlan.value?.startDate !== plan.startDate || activePlan.value?.currentWeek !== plan.currentWeek
    activePlan.value = plan
    weekMenu.value = menu
    if (planChanged || JSON.stringify(prepList.value) !== JSON.stringify(prep)) {
      checkedFoods.value = []
    }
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
  if (settings.goal === 'FAT_LOSS') {
    form.deficitKcal = String(settings.deficitKcal)
    form.weeklyRateKg = String(settings.weeklyRateKg)
  }
  form.sessionMinutes = String(settings.sessionMinutes)
  form.schedule = [...settings.schedule]
}

function markTouched(): void {
  formTouched.value = true
}

function selectGoal(goal: PlanGoal): void {
  form.goal = goal
  if (goal === 'MAINTAIN') {
    form.dietStrategy = 'STEADY'
  }
  markTouched()
}

function openStrategy(): void {
  if (form.goal !== 'MAINTAIN') {
    panel.value = 'strategy'
  }
}

function selectStrategy(strategy: DietStrategy): void {
  form.dietStrategy = strategy
  panel.value = ''
  markTouched()
}

function saveSchedule(days: WorkoutType[]): void {
  form.schedule = days
  markTouched()
}

/** 只做必填与数字格式检查；取值范围由后端返回提示. */
function buildCmd(): CustomPlanCmd | null {
  const numbers = isFatLoss.value
    ? [form.deficitKcal, form.weeklyRateKg, form.sessionMinutes]
    : [form.sessionMinutes]
  if (numbers.some((value) => value.trim() === '' || Number.isNaN(Number(value)))) {
    uni.showToast({ title: '请用数字填写所有可调参数', icon: 'none' })
    return null
  }
  return {
    goal: form.goal,
    dietStrategy: form.dietStrategy,
    // 非减脂目标也需要传这两个字段，实际值由后端预设。
    deficitKcal: isFatLoss.value ? Math.round(Number(form.deficitKcal)) : 0,
    weeklyRateKg: isFatLoss.value ? Number(form.weeklyRateKg) : 0,
    sessionMinutes: Math.round(Number(form.sessionMinutes)),
    schedule: [...form.schedule],
  }
}

async function runCheck(): Promise<void> {
  if (busy.value) {
    return
  }
  const cmd = buildCmd()
  if (!cmd) {
    return
  }
  busy.value = true
  try {
    const snapshot = JSON.stringify(form)
    checkResult.value = await checkCustomPlan(cmd)
    checkedSnapshot.value = snapshot
    if (segment.value === 'custom' && (panel.value === '' || panel.value === 'check')) {
      panel.value = 'check'
    }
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
  if (!cmd || !canActivateCustom.value || !(await confirmSwitch('我的自定义方案'))) {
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
    switchTo('active')
    formTouched.value = false
    checkResult.value = null
    await loadActive()
    fillForm(activePlan.value?.settings)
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
    panel.value = ''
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

/** 加减按钮：在输入框现有数字上加减一个步长. */
function stepField(field: StepField, direction: 1 | -1): void {
  const { step, digits } = FIELD_STEPS[field]
  const current = Number(form[field])
  const base = Number.isNaN(current) ? 0 : current
  form[field] = (base + direction * step).toFixed(digits)
  markTouched()
}

function switchTo(next: Segment): void {
  panel.value = ''
  segment.value = next
  uni.pageScrollTo({ scrollTop: 0, duration: 0 })
}

function toggleFood(code: string): void {
  const index = checkedFoods.value.indexOf(code)
  if (index === -1) {
    checkedFoods.value.push(code)
  } else {
    checkedFoods.value.splice(index, 1)
  }
}
</script>

<template>
  <view class="page plan-page">
    <view class="switcher">
      <view class="seg">
        <view
          v-for="item in SEGMENTS"
          :key="item.value"
          class="seg-item"
          :class="{ on: segment === item.value }"
          @tap="switchTo(item.value)"
        >
          {{ item.label }}
        </view>
      </view>
    </view>

    <view v-if="!failed && missingProfile && segment !== 'library'" class="card empty-state">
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
        <button class="btn btn-primary" @tap="switchTo('library')">去方案库</button>
        <text class="empty-link" @tap="switchTo('custom')">自己定制</text>
      </view>

      <template v-else>
        <view class="hero" role="button" aria-label="查看阶段安排" @tap="panel = 'phases'">
          <CoverArt :code="activePlan.templateCode" />
          <view class="hero-copy">
            <view class="hero-k">
              <AppIcon name="target" :size="30" :color="PALETTE.planAccent" />
              <text>{{ activePlan.settings.goalLabel }} · 每周 {{ activePlan.settings.trainingDays }} 练</text>
            </view>
            <text class="hero-name">{{ activePlan.name }}</text>
            <text class="hero-meta">{{ activePlan.settings.dietStrategyLabel }} · {{ activePlan.settings.durationLabel }}</text>
            <view class="hero-footer">
              <text class="hero-progress">第 {{ activePlan.currentWeek }} / {{ activePlan.durationWeeks }} 周</text>
              <text v-if="currentPhase">{{ currentPhase.title }}</text>
              <AppIcon name="chevron-right" :size="26" :color="PALETTE.white" />
            </view>
            <view class="hero-weeks">
              <view v-for="phase in activePlan.phases" :key="phase.week" class="hero-week"
                :class="{ filled: phase.week <= activePlan.currentWeek }" />
            </view>
          </view>
          <view class="manage" role="button" aria-label="管理方案" @tap.stop="panel = 'manage'">
            <AppIcon name="more" :size="40" :stroke="3.5" :color="PALETTE.white" />
          </view>
        </view>

        <view v-if="activePlan.completed" class="note note-brand done-note" @tap="switchTo('library')">
          <AppIcon name="check" :size="30" :color="PALETTE.brand" />
          <text>本周期已完成，复测体重后可以启用下一套方案</text>
        </view>

        <view class="section-head">
          <text class="section-title">本周安排</text>
          <view v-if="selectedDay !== todayIndex" class="today-link" @tap="selectedDay = todayIndex">回到今天</view>
          <view class="prep-link" @tap="panel = 'prep'">
            <AppIcon name="list" :size="32" :color="PALETTE.brandDark" />
            <text>备餐清单</text>
          </view>
        </view>
        <view class="card agenda">
          <WeekStrip :days="weekWorkouts" :selected="selectedDay" :today="todayIndex" @pick="selectedDay = $event" />
          <view v-if="selectedRoutine && selectedMenu" class="daily">
            <RoutinePanel :routine="selectedRoutine" :day="selectedDay" :rest-label="selectedMenu.dietTag" />
            <text v-if="selectedMenu.workout.durationMinutes" class="day-diet">{{ selectedMenu.dietTag }}</text>
          </view>
        </view>

        <MealPanel v-if="selectedMenu" :menu="selectedMenu" :empty-text="emptyMealText" />

        <BottomSheet v-if="panel === 'phases'" title="阶段安排" @close="panel = ''">
          <PhaseList :phases="activePlan.phases" :current="activePlan.currentWeek" />
        </BottomSheet>
        <BottomSheet v-if="panel === 'manage'" title="管理方案" @close="panel = ''">
          <view class="list-row" @tap="panel = 'phases'">
            <AppIcon name="calendar" :size="36" :color="PALETTE.brandDark" />
            <text class="list-label">阶段安排</text>
            <AppIcon name="chevron-right" :size="30" :color="PALETTE.ink3" />
          </view>
          <view class="list-row" @tap="switchTo('library')">
            <AppIcon name="swap" :size="36" :color="PALETTE.brandDark" />
            <text class="list-label">换一套方案</text>
            <AppIcon name="chevron-right" :size="30" :color="PALETTE.ink3" />
          </view>
          <button class="btn btn-danger btn-block end" :disabled="busy" @tap="confirmEndPlan">结束当前方案</button>
        </BottomSheet>
      </template>
    </template>

    <!-- 方案库 -->
    <template v-else-if="segment === 'library'">
      <view v-if="failed" class="card empty-state">
        <text class="empty-title">没加载出来</text>
        <button class="btn btn-primary" @tap="loadAll">重试</button>
      </view>
      <view v-else-if="loading && templates.length === 0">
        <view class="skeleton sk-tpl" />
        <view class="skeleton sk-tpl" />
      </view>
      <view v-else-if="!templates.length" class="card empty-state">
        <text class="empty-title">暂时没有上架的方案</text>
        <button class="btn btn-primary" @tap="switchTo('custom')">自己定制</button>
      </view>
      <PlanLibrary
        v-else
        :templates="templates"
        :routines="routines"
        :active-code="activePlan?.templateCode"
        :busy="busy || loading"
        @activate="activateTemplate"
        @profile="goBody"
        @current="switchTo('active')"
      />
    </template>

    <!-- 自定义 -->
    <view v-else-if="failed" class="card empty-state">
      <text class="empty-title">没加载出来</text>
      <button class="btn btn-primary" @tap="loadAll">重试</button>
    </view>
    <view v-else-if="loading && !routines.length" class="skeleton sk-tpl" />
    <template v-else>
      <view class="card objectives">
        <text class="card-title">训练目标</text>
        <view class="goal-options">
          <view
            v-for="option in PLAN_GOAL_OPTIONS"
            :key="option.value"
            class="goal"
            :class="{ picked: form.goal === option.value }"
            @tap="selectGoal(option.value)"
          >
            <AppIcon :name="GOAL_ICONS[option.value]" :size="42"
              :color="form.goal === option.value ? PALETTE.brandDark : PALETTE.ink2" />
            <text>{{ option.label }}</text>
          </view>
        </view>
        <view class="strategy" @tap="openStrategy">
          <text>饮食策略</text>
          <text class="strategy-name">{{ strategyName }}</text>
          <AppIcon v-if="form.goal !== 'MAINTAIN'" name="chevron-right" :size="28" :color="PALETTE.ink2" />
        </view>
        <BottomSheet v-if="panel === 'strategy'" title="饮食策略" @close="panel = ''">
          <view
            v-for="option in DIET_STRATEGY_OPTIONS"
            :key="option.value"
            class="list-row strategy-option"
            :class="{ chosen: form.dietStrategy === option.value }"
            @tap="selectStrategy(option.value)"
          >
            <text>{{ option.label }}</text>
            <AppIcon v-if="form.dietStrategy === option.value" name="check" :size="36" :color="PALETTE.brand" />
          </view>
        </BottomSheet>
      </view>

      <ScheduleEditor :days="form.schedule" :routines="routines" @save="saveSchedule" />

      <view class="card steppers">
        <view v-if="isFatLoss" class="stepper">
          <text class="stepper-label">每日热量缺口</text>
          <view class="stepper-ctrl">
            <view class="step-btn" @tap="stepField('deficitKcal', -1)">
              <AppIcon name="minus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
            <input v-model="form.deficitKcal" class="stepper-input num" type="number" placeholder-class="input-ph" @input="markTouched" />
            <view class="step-btn" @tap="stepField('deficitKcal', 1)">
              <AppIcon name="plus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
          </view>
          <text class="stepper-unit">kcal</text>
        </view>
        <view v-if="isFatLoss" class="stepper">
          <text class="stepper-label">每周减重</text>
          <view class="stepper-ctrl">
            <view class="step-btn" @tap="stepField('weeklyRateKg', -1)">
              <AppIcon name="minus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
            <input v-model="form.weeklyRateKg" class="stepper-input num" type="digit" placeholder-class="input-ph" @input="markTouched" />
            <view class="step-btn" @tap="stepField('weeklyRateKg', 1)">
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
            <input v-model="form.sessionMinutes" class="stepper-input num" type="number" placeholder-class="input-ph" @input="markTouched" />
            <view class="step-btn" @tap="stepField('sessionMinutes', 1)">
              <AppIcon name="plus" :size="28" :color="PALETTE.ink1" :stroke="2.4" />
            </view>
          </view>
          <text class="stepper-unit">分钟</text>
        </view>
      </view>

      <button class="btn btn-primary btn-block check-btn" :disabled="busy" @tap="runCheck">
        <AppIcon name="shield" :size="34" :color="PALETTE.white" />
        <text class="btn-text">{{ busy ? '把关中…' : '安全把关' }}</text>
      </button>

      <BottomSheet v-if="panel === 'check' && checkResult" title="安全把关" footer @close="panel = ''">
        <view class="result">
          <view class="result-head">
            <ProgressRing
              :percent="checkResult.score"
              :size="120"
              :thickness="12"
              :color="STATUS_TONES[checkResult.status]"
            >
              <text class="result-score num" :style="{ color: STATUS_TONES[checkResult.status] }">{{ checkResult.score }}</text>
            </ProgressRing>
            <view class="result-main">
              <text class="result-status" :style="{ color: STATUS_TONES[checkResult.status] }">
                {{ checkResult.statusLabel }}
              </text>
              <text v-if="isFatLoss" class="result-meta">预计 {{ checkResult.estimatedWeeks }} 周达成目标</text>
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
        <template #footer>
          <view class="btn-row">
            <button v-if="checkStale" class="btn btn-primary" :disabled="busy" @tap="runCheck">重新把关</button>
            <template v-else>
              <button v-if="checkResult.status !== 'SAFE'" class="btn btn-soft" :disabled="busy" @tap="applySuggestion">
                一键修正
              </button>
              <button class="btn btn-primary" :disabled="busy || !canActivateCustom" @tap="activateCustom">
                启用方案
              </button>
            </template>
          </view>
        </template>
      </BottomSheet>
    </template>

    <BottomSheet v-if="panel === 'prep'" title="一周备餐清单" @close="panel = ''">
      <view class="prep-status">
        <text>已备齐 {{ checkedFoods.length }} 项</text>
        <text v-if="checkedFoods.length" @tap="checkedFoods = []">重置勾选</text>
      </view>
      <view v-for="group in prepList" :key="group.category" class="prep-group">
        <text class="prep-title">{{ group.categoryLabel }}</text>
        <view v-for="item in group.items" :key="item.foodCode" class="prep-item"
          :class="{ packed: checkedFoods.includes(item.foodCode) }" @tap="toggleFood(item.foodCode)">
          <view class="tick">
            <AppIcon v-if="checkedFoods.includes(item.foodCode)" name="check" :size="24" :color="PALETTE.white" />
          </view>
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
/* #ifdef H5 */
/* H5 的 rpx 达到宽屏阈值后停止放大，内容与封面也保持同一比例。 */
.plan-page {
  max-width: 686rpx;
  margin: 0 auto;
}
.plan-page :deep(.sheet) {
  align-self: center;
  box-sizing: border-box;
  width: 100%;
  max-width: 750rpx;
  max-height: 100%;
}
.plan-page :deep(.sheet-static) {
  display: flex;
  flex-direction: column;
  min-height: 0;
}
.plan-page :deep(.sheet-body), .plan-page :deep(.detail) {
  min-height: 0;
}
.plan-page :deep(.sheet-foot), .plan-page :deep(.tabs) {
  flex-shrink: 0;
}
/* 在横屏矮窗口中由弹层整体承接纵向滚动。 */
@media (min-aspect-ratio: 1/1) {
  .plan-page :deep(.sheet) { overflow-y: auto; }
  .plan-page :deep(.sheet-static), .plan-page :deep(.sheet-body) { flex-shrink: 0; }
}
/* #endif */
.switcher {
  position: sticky;
  z-index: 5;
  top: var(--window-top, 0rpx);
  margin: -24rpx 0 0;
  padding: 24rpx 0;
  background: var(--bg-app);
}
.seg-item {
  transition: color 0.16s, background 0.16s;
}
.seg-item.on {
  color: var(--brand-dark);
}

.empty-link {
  margin-top: 24rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: var(--brand-dark);
}

/* 进度与操作浮在整张封面上，课表和餐单直接可见。 */
.hero {
  position: relative;
  overflow: hidden;
  margin-bottom: 30rpx;
  border-radius: var(--r-xl);
  color: var(--bg-card);
  box-shadow: var(--shadow-card);
}
.hero-copy {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 30rpx 32rpx 28rpx;
  min-height: 246rpx;
}
.hero-k, .hero-footer, .manage, .prep-link, .hero-weeks {
  display: flex;
  align-items: center;
  gap: 10rpx;
}
.hero-k {
  color: var(--plan-accent);
  font-weight: 600;
  font-size: 24rpx;
}
.hero-name {
  font-size: 44rpx;
  font-weight: 800;
  line-height: 1.25;
  margin: 14rpx 0 6rpx;
  width: 70%;
  text-shadow: 0 2rpx 12rpx var(--plan-shade);
}
.hero-meta { font-size: 24rpx; }
.hero-footer {
  margin-top: auto;
  padding-top: 22rpx;
  font-size: 24rpx;
}
.hero-progress {
  font-size: 26rpx;
  font-weight: 700;
  margin-right: 8rpx;
}
.hero-weeks { margin-top: 16rpx; }
.hero-week {
  flex: 1;
  height: 8rpx;
  border-radius: 12rpx;
  background: var(--plan-glass);
}
.filled { background: var(--plan-accent); }
.manage {
  position: absolute;
  top: 20rpx;
  right: 20rpx;
  width: 66rpx;
  height: 66rpx;
  border-radius: 50%;
  justify-content: center;
  background: var(--plan-shade);
}
.done-note { margin-bottom: 24rpx; }
.prep-link, .today-link {
  font-size: 25rpx;
  color: var(--brand-dark);
  font-weight: 600;
}
.prep-link { margin-left: auto; padding: 10rpx 0; }
.today-link {
  padding: 6rpx 16rpx;
  font-size: 22rpx;
  background: var(--brand-soft);
  border-radius: 32rpx;
  margin-left: 16rpx;
}
.agenda { padding: 24rpx; }
.daily {
  border-top: 1rpx solid var(--line);
  margin-top: 24rpx;
  padding: 24rpx 4rpx 2rpx;
}
.day-diet {
  display: block;
  color: var(--ink-2);
  font-size: 23rpx;
  margin: 14rpx 0 0 104rpx;
}
.list-label { margin-left: 18rpx; }
.end { margin-top: 32rpx; }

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
  border-left: 1rpx solid var(--line-strong);
}

.stat-v {
  font-size: 32rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.stat-k {
  margin-top: 2rpx;
  font-size: 21rpx;
  color: var(--ink-2);
}

/* 自定义 */
.objectives { padding: 28rpx 28rpx 0; }
.goal-options {
  display: flex;
  gap: 12rpx;
  margin: 22rpx 0 8rpx;
}
.goal {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 138rpx;
  gap: 12rpx;
  font-size: 24rpx;
  font-weight: 600;
  border-radius: var(--r-md);
  color: var(--ink-2);
  background: var(--bg-subtle);
  transition: color .18s, background .18s;
}
.picked {
  color: var(--brand-dark);
  background: var(--brand-soft);
  box-shadow: inset 0 0 0 2rpx var(--brand);
}
.strategy {
  display: flex;
  align-items: center;
  height: 96rpx;
  gap: 8rpx;
  font-size: 27rpx;
}
.strategy-name { margin-left: auto; color: var(--ink-2); }
.strategy-option { justify-content: space-between; }
.chosen { color: var(--brand-dark); font-weight: 650; }

.steppers {
  padding: 12rpx 32rpx;
}

.stepper {
  display: flex;
  align-items: center;
  height: 104rpx;
  border-bottom: 1rpx solid var(--line);
}

.stepper:last-of-type {
  border-bottom: none;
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
  width: 72rpx;
  height: 72rpx;
  border-radius: 50%;
  background: var(--bg-subtle);
}

.step-btn:active { background: var(--brand-border); }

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
  color: var(--ink-2);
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

.result-score { font-size: 44rpx; }

.result-status {
  display: block;
  font-size: 34rpx;
  font-weight: 800;
}

.result-meta {
  font-size: 24rpx;
  color: var(--ink-2);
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
  border-bottom: 1rpx solid var(--line);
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
.prep-status {
  display: flex;
  justify-content: space-between;
  color: var(--brand-dark);
  font-size: 25rpx;
  font-weight: 600;
  padding: 20rpx 0;
}
.tick {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32rpx;
  height: 32rpx;
  margin-right: 20rpx;
  border: 2rpx solid var(--ink-4);
  border-radius: 50%;
}
.packed .tick {
  background: var(--brand);
  border-color: var(--brand);
}
.packed .prep-name {
  text-decoration: line-through;
  color: var(--ink-2);
}
.prep-group {
  margin-bottom: 20rpx;
}

.prep-title {
  display: block;
  padding: 8rpx 0;
  font-size: 24rpx;
  font-weight: 700;
  color: var(--ink-2);
}

.prep-item {
  display: flex;
  align-items: center;
  height: 72rpx;
  border-bottom: 1rpx solid var(--line);
}

.prep-name {
  flex: 1;
  font-size: 27rpx;
}

.prep-amount {
  font-size: 22rpx;
  color: var(--ink-2);
}

.prep-amount .num {
  font-size: 30rpx;
  color: var(--ink-1);
}

.prep-times {
  width: 96rpx;
  text-align: right;
  font-size: 22rpx;
  color: var(--ink-2);
}

.prep-hint {
  display: block;
  padding: 8rpx 0 16rpx;
  font-size: 22rpx;
  color: var(--ink-2);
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
