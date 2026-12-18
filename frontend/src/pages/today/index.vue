<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { BodyErrorCode } from '@/api/body'
import { ApiError } from '@/api/http'
import { getToday, updateTodaySleep, updateTodayStatus, updateTodayWater } from '@/api/plan'
import { getWorkoutRoutine } from '@/api/training'
import type { Readiness, TodayVo, WorkoutRoutineVo } from '@/api/types'
import { READINESS_OPTIONS, WEEKDAY_LABELS } from '@/constants/labels'
import { ROUTES, TAB_ROUTES } from '@/constants/routes'
import { useBodyStore } from '@/stores/body'
import { showError } from '@/utils/feedback'

/**
 * 今日：当日热量与三大营养素目标、四餐预算、训练安排与状态打卡。
 * 目标全部由后端按方案与当日状态计算；没有方案时后端按默认参数给出目标。
 */

const body = useBodyStore()
/** 今日卡片里预览的动作数. */
const PREVIEW_EXERCISES = 3

const today = ref<TodayVo | null>(null)
const routine = ref<WorkoutRoutineVo | null>(null)
const loading = ref(false)
const saving = ref(false)

const metrics = computed(() => body.metrics)
const targets = computed(() => today.value?.targets ?? null)
const missingProfile = computed(() => body.missingProfile)

const dateText = computed(() => {
  if (!today.value) {
    return ''
  }
  const [, month, day] = today.value.date.split('-').map(Number)
  return `${month}月${day}日 · ${WEEKDAY_LABELS[today.value.targets.dayOfWeek]}`
})

const workoutChanged = computed(
  () =>
    targets.value !== null &&
    targets.value.recommendedWorkout.type !== targets.value.scheduledWorkout.type,
)

const hasWorkout = computed(
  () => targets.value !== null && targets.value.recommendedWorkout.type !== 'REST',
)

const previewExercises = computed(() => routine.value?.exercises.slice(0, PREVIEW_EXERCISES) ?? [])
const replacedCount = computed(
  () => routine.value?.exercises.filter((exercise) => exercise.replacedName).length ?? 0,
)
const moreExercises = computed(() =>
  Math.max(0, (routine.value?.exercises.length ?? 0) - PREVIEW_EXERCISES),
)

onShow(() => {
  load()
})

async function load(): Promise<void> {
  loading.value = true
  try {
    await body.refresh()
    if (body.missingProfile) {
      today.value = null
      return
    }
    today.value = await getToday()
    await loadRoutine(true)
  } catch (error) {
    if (error instanceof ApiError && error.code === BodyErrorCode.PROFILE_NOT_FOUND) {
      today.value = null
      return
    }
    showError(error)
  } finally {
    loading.value = false
  }
}

/**
 * 拉取建议训练的训练课。进入页面时总是重新拉取（档案里的伤病可能改过，动作替换随之变化）；
 * 切换今日状态时只在建议训练变了（如疲惫后改成拉伸）才拉取.
 */
async function loadRoutine(force = false): Promise<void> {
  const type = today.value?.targets.recommendedWorkout.type
  if (!type || (!force && routine.value?.workout.type === type)) {
    return
  }
  routine.value = await getWorkoutRoutine(type)
}

async function saveStatus(readiness: Readiness, workoutDone: boolean): Promise<void> {
  if (saving.value) {
    return
  }
  saving.value = true
  try {
    today.value = await updateTodayStatus({ readiness, workoutDone })
    await loadRoutine()
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

function selectReadiness(readiness: Readiness): void {
  if (today.value && today.value.readiness !== readiness) {
    saveStatus(readiness, today.value.workoutDone)
  }
}

function toggleWorkoutDone(): void {
  if (today.value) {
    saveStatus(today.value.readiness, !today.value.workoutDone)
  }
}

/** 每次点击记录一杯水 250ml，与原型一致；上限由后端校验. */
const CUP_ML = 250

const waterPercent = computed(() => {
  if (!today.value || today.value.waterTargetMl <= 0) {
    return '0%'
  }
  return `${Math.min(100, Math.round((today.value.waterMl / today.value.waterTargetMl) * 100))}%`
})

const waterCups = computed(() => Math.floor((today.value?.waterMl ?? 0) / CUP_ML))

async function changeWater(cups: number): Promise<void> {
  if (!today.value || saving.value) {
    return
  }
  const waterMl = Math.max(0, today.value.waterMl + cups * CUP_ML)
  if (waterMl === today.value.waterMl) {
    return
  }
  saving.value = true
  try {
    today.value = await updateTodayWater({ waterMl })
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

/** 睡眠时长可选项：0~16 小时，每档 0.5 小时；范围以后端校验为准. */
const SLEEP_OPTIONS = Array.from({ length: 33 }, (_, i) => i / 2)
const DEFAULT_SLEEP_HOURS = 7

const sleepLabels = SLEEP_OPTIONS.map((hours) => `${hours} 小时`)

const sleepIndex = computed(() => {
  const hours = today.value?.sleepHours ?? DEFAULT_SLEEP_HOURS
  const index = SLEEP_OPTIONS.indexOf(Math.round(hours * 2) / 2)
  return index < 0 ? SLEEP_OPTIONS.indexOf(DEFAULT_SLEEP_HOURS) : index
})

async function onSleepChange(e: { detail: { value: number | string } }): Promise<void> {
  if (!today.value || saving.value) {
    return
  }
  saving.value = true
  try {
    today.value = await updateTodaySleep({ sleepHours: SLEEP_OPTIONS[Number(e.detail.value)] })
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

function goDiet(): void {
  uni.switchTab({ url: TAB_ROUTES.diet })
}

function goBody(): void {
  uni.switchTab({ url: TAB_ROUTES.body })
}

function goWorkout(): void {
  uni.navigateTo({ url: ROUTES.workout })
}

function goPlan(): void {
  uni.switchTab({ url: TAB_ROUTES.plan })
}
</script>

<template>
  <view class="page">
    <view class="greeting">
      <text class="greeting-date">{{ dateText }}</text>
      <text class="greeting-title">今天也轻一点</text>
    </view>

    <view v-if="missingProfile" class="card">
      <text class="card-title">先完善身体档案</text>
      <text class="card-desc">填写身高、体重和活动水平后，为你计算每日热量预算与饮水目标。</text>
      <button class="btn btn-primary btn-block onboarding-btn" @tap="goBody">去填写</button>
    </view>

    <template v-else-if="today && targets">
      <view class="card hero">
        <view class="hero-top">
          <text class="hero-label">今日目标摄入</text>
          <text class="hero-tag">{{ targets.dietTag }}</text>
        </view>
        <view class="hero-value">
          <text class="hero-num">{{ targets.targetKcal }}</text>
          <text class="hero-unit">kcal</text>
        </view>
        <text class="hero-note">
          {{ targets.dayDeficitKcal >= 0 ? `热量缺口 ${targets.dayDeficitKcal}` : `热量盈余 ${-targets.dayDeficitKcal}` }} kcal
          <template v-if="targets.extraBurnKcal > 0"> · 已计入训练消耗 {{ targets.extraBurnKcal }} kcal</template>
        </text>
        <view class="hero-plan" @tap="goPlan">
          <text v-if="today.plan">
            {{ today.plan.name }} · 第 {{ today.plan.currentWeek }}/{{ today.plan.durationWeeks }} 周
          </text>
          <text v-else>还没有启用方案，当前按默认温和缺口计算 · 去选方案 ›</text>
        </view>
      </view>

      <view v-if="targets.adjustmentNote" class="alert alert-amber">{{ targets.adjustmentNote }}</view>

      <view class="macros card">
        <view class="macro">
          <text class="macro-value">{{ targets.proteinG }}g</text>
          <text class="macro-label">蛋白质</text>
        </view>
        <view class="macro">
          <text class="macro-value">{{ targets.carbsG }}g</text>
          <text class="macro-label">碳水</text>
        </view>
        <view class="macro">
          <text class="macro-value">{{ targets.fatG }}g</text>
          <text class="macro-label">脂肪</text>
        </view>
        <view class="macro">
          <text class="macro-value">{{ targets.fiberG }}g</text>
          <text class="macro-label">膳食纤维</text>
        </view>
      </view>

      <view class="sec-bar">今日状态</view>
      <view class="card">
        <view class="chips">
          <view
            v-for="option in READINESS_OPTIONS"
            :key="option.value"
            class="chip"
            :class="{ on: today.readiness === option.value }"
            @tap="selectReadiness(option.value)"
          >
            {{ option.label }}
          </view>
        </view>
        <text class="card-desc status-desc">疲惫或生理期时会自动回调热量缺口，并把训练换成拉伸恢复。</text>
      </view>

      <view class="sec-bar">今日训练</view>
      <view class="card">
        <view class="workout-head">
          <text class="card-title">{{ targets.recommendedWorkout.label }}</text>
          <text v-if="workoutChanged" class="tag tag-amber">原计划 {{ targets.scheduledWorkout.label }}</text>
        </view>
        <text class="card-desc">{{ targets.recommendedWorkout.focus }}</text>
        <text v-if="hasWorkout" class="card-desc">
          约 {{ targets.recommendedWorkout.durationMinutes }} 分钟 · 消耗约
          {{ targets.recommendedWorkout.energyKcal }} kcal · {{ routine?.exercises.length ?? 0 }} 个动作
        </text>
        <view v-if="previewExercises.length" class="preview">
          <view v-for="(exercise, index) in previewExercises" :key="exercise.name" class="preview-item">
            <text>
              {{ index + 1 }}. {{ exercise.name }}
              <text v-if="exercise.replacedName" class="replaced-mark">（已替换）</text>
            </text>
            <text class="preview-dose">{{ exercise.sets }} 组 × {{ exercise.reps }}</text>
          </view>
          <text v-if="moreExercises > 0" class="preview-more">另有 {{ moreExercises }} 个动作…</text>
          <text v-if="routine?.safetyNotice" class="preview-safety">
            {{ replacedCount > 0 ? `已按你的伤病情况替换 ${replacedCount} 个动作` : '已按你的伤病情况调整训练' }}，开始跟练前请阅读安全提示
          </text>
        </view>
        <view class="btn-row done-btn">
          <button v-if="hasWorkout" class="btn btn-primary" @tap="goWorkout">
            {{ today.workoutDone ? '再次跟练' : '开始跟练' }}
          </button>
          <button
            class="btn btn-soft"
            :disabled="saving"
            @tap="toggleWorkoutDone"
          >
            <template v-if="hasWorkout">{{ today.workoutDone ? '已打卡 · 撤销' : '直接打卡' }}</template>
            <template v-else>{{ today.workoutDone ? '步数已达标 · 撤销' : '标记今日步数达标' }}</template>
          </button>
        </view>
      </view>

      <view class="sec-bar">四餐热量预算</view>
      <view class="budgets">
        <view v-for="budget in targets.mealBudgets" :key="budget.slot" class="card budget">
          <text class="budget-slot">{{ budget.slotLabel }}</text>
          <text class="budget-kcal">{{ budget.energyKcal }}</text>
          <text class="budget-unit">kcal</text>
        </view>
      </view>

      <view class="diet-link" @tap="goDiet">逐餐记录、评分与换菜 ›</view>

      <view class="sec-bar">饮水打卡</view>
      <view class="card">
        <view class="water-head">
          <text class="water-value">
            <text class="water-num">{{ today.waterMl }}</text> / {{ today.waterTargetMl }} ml
          </text>
          <text class="water-cups">已喝 {{ waterCups }} 杯</text>
        </view>
        <view class="water-bar">
          <view class="water-fill" :style="{ width: waterPercent }" />
        </view>
        <view class="btn-row water-btns">
          <button class="btn btn-soft" :disabled="saving || today.waterMl === 0" @tap="changeWater(-1)">
            撤销一杯
          </button>
          <button class="btn btn-primary" :disabled="saving" @tap="changeWater(1)">+1 杯（250ml）</button>
        </view>
      </view>

      <view class="sec-bar">睡眠记录</view>
      <picker :range="sleepLabels" :value="sleepIndex" :disabled="saving" @change="onSleepChange">
        <view class="card sleep">
          <view>
            <text class="sleep-label">昨晚睡了</text>
            <text v-if="today.sleepHours !== null" class="sleep-value">
              <text class="sleep-num">{{ today.sleepHours }}</text> 小时
            </text>
            <text v-else class="sleep-empty">还没记录</text>
          </view>
          <text class="sleep-action">{{ today.sleepHours === null ? '记录' : '修改' }} ›</text>
        </view>
      </picker>

      <view v-if="metrics" class="card metrics">
        <view class="metric">
          <text class="metric-label">TDEE</text>
          <text class="metric-value">{{ metrics.tdeeKcal }}</text>
        </view>
        <view class="metric">
          <text class="metric-label">安全下限</text>
          <text class="metric-value">{{ metrics.safeMinKcal }}</text>
        </view>
        <view class="metric">
          <text class="metric-label">BMI</text>
          <text class="metric-value">{{ metrics.bmi }}</text>
        </view>
        <view class="metric">
          <text class="metric-label">饮水 ml</text>
          <text class="metric-value">{{ metrics.targetWaterMl }}</text>
        </view>
      </view>
    </template>

    <view v-else-if="loading" class="empty">加载中…</view>
  </view>
</template>

<style scoped>
.diet-link {
  margin: -4rpx 4rpx 8rpx;
  text-align: right;
  font-size: 24rpx;
  font-weight: 600;
  color: var(--brand-dark);
}

.sleep {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sleep-label {
  display: block;
  font-size: 23rpx;
  color: var(--ink-3);
}

.sleep-value {
  display: block;
  margin-top: 4rpx;
  font-size: 26rpx;
  color: var(--ink-2);
}

.sleep-num {
  font-size: 40rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.sleep-empty {
  display: block;
  margin-top: 4rpx;
  font-size: 28rpx;
  font-weight: 600;
  color: var(--ink-3);
}

.sleep-action {
  font-size: 25rpx;
  font-weight: 600;
  color: var(--brand-dark);
}

.water-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
}

.water-value {
  font-size: 24rpx;
  color: var(--ink-2);
}

.water-num {
  font-size: 40rpx;
  font-weight: 700;
  color: var(--blue);
}

.water-cups {
  font-size: 22rpx;
  color: var(--ink-3);
}

.water-bar {
  margin-top: 16rpx;
  height: 14rpx;
  border-radius: 14rpx;
  background: var(--blue-soft);
  overflow: hidden;
}

.water-fill {
  height: 100%;
  border-radius: 14rpx;
  background: var(--blue);
}

.water-btns {
  margin-top: 20rpx;
}

.greeting {
  display: flex;
  flex-direction: column;
  margin: 8rpx 4rpx 24rpx;
}

.greeting-date {
  min-height: 34rpx;
  font-size: 24rpx;
  color: var(--ink-3);
}

.greeting-title {
  margin-top: 6rpx;
  font-size: 40rpx;
  font-weight: 700;
}

.onboarding-btn {
  margin-top: 24rpx;
}

.hero {
  background: var(--brand);
  border-color: var(--brand);
  color: #ffffff;
}

.hero-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.hero-label {
  font-size: 24rpx;
  opacity: 0.85;
}

.hero-tag {
  padding: 4rpx 14rpx;
  border-radius: 8rpx;
  background: rgba(255, 255, 255, 0.18);
  font-size: 21rpx;
  font-weight: 600;
}

.hero-value {
  display: flex;
  align-items: baseline;
  margin: 8rpx 0 6rpx;
}

.hero-num {
  font-size: 72rpx;
  font-weight: 700;
}

.hero-unit {
  margin-left: 10rpx;
  font-size: 26rpx;
  opacity: 0.85;
}

.hero-note {
  font-size: 22rpx;
  opacity: 0.85;
}

.hero-plan {
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1px solid rgba(255, 255, 255, 0.25);
  font-size: 23rpx;
  font-weight: 600;
}

.macros,
.metrics {
  display: flex;
  justify-content: space-between;
}

.macro,
.metric {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.macro-value {
  font-size: 32rpx;
  font-weight: 700;
}

.macro-label,
.metric-label {
  margin-top: 4rpx;
  font-size: 21rpx;
  color: var(--ink-3);
}

.metric-value {
  margin-top: 4rpx;
  font-size: 27rpx;
  font-weight: 600;
}

.status-desc {
  margin-top: 16rpx;
}

.workout-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.done-btn {
  margin-top: 20rpx;
}

.btn-row {
  display: flex;
  gap: 20rpx;
}

.btn-row .btn {
  flex: 1;
}

.preview {
  margin-top: 14rpx;
  padding-top: 10rpx;
  border-top: 1px solid var(--line);
}

.preview-item {
  display: flex;
  justify-content: space-between;
  padding: 8rpx 0;
  font-size: 25rpx;
  color: var(--ink-2);
}

.replaced-mark,
.preview-safety {
  color: var(--amber);
}

.preview-safety {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
}

.preview-dose,
.preview-more {
  font-size: 23rpx;
  color: var(--ink-3);
}

.budgets {
  display: flex;
  justify-content: space-between;
  gap: 12rpx;
}

.budget {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-left: 0;
  padding-right: 0;
}

.budget-slot {
  font-size: 22rpx;
  color: var(--ink-3);
}

.budget-kcal {
  margin-top: 6rpx;
  font-size: 32rpx;
  font-weight: 700;
}

.budget-unit {
  font-size: 20rpx;
  color: var(--ink-3);
}
</style>
