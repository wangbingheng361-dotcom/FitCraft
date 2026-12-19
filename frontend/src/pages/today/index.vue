<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { BodyErrorCode } from '@/api/body'
import { getDietDay } from '@/api/diet'
import { ApiError } from '@/api/http'
import { getToday, updateTodaySleep, updateTodayStatus, updateTodayWater } from '@/api/plan'
import { getWorkoutRoutine } from '@/api/training'
import type { DietDayVo, Readiness, TodayVo, WorkoutRoutineVo } from '@/api/types'
import AppIcon from '@/components/AppIcon.vue'
import ProgressRing from '@/components/ProgressRing.vue'
import { DIET_STATUS_TONES, READINESS_OPTIONS, WEEKDAY_LABELS } from '@/constants/labels'
import { PALETTE } from '@/constants/palette'
import { ROUTES, TAB_ROUTES } from '@/constants/routes'
import { useBodyStore } from '@/stores/body'
import { showError } from '@/utils/feedback'

/**
 * 今日：热量环是视觉中心（当天餐单对目标），训练卡给出今天的主操作，喝水、睡眠、体重、状态做成打卡格子。
 * 目标与餐单热量全部由后端计算；页面只把数值换成进度比例和完成状态。
 */

const body = useBodyStore()

/** 每次点水杯记录 250ml，与原型一致；上限由后端校验. */
const CUP_ML = 250
/** 睡眠时长可选项：0~16 小时，每档 0.5 小时；范围以后端校验为准. */
const SLEEP_OPTIONS = Array.from({ length: 33 }, (_, i) => i / 2)
const DEFAULT_SLEEP_HOURS = 7
const sleepLabels = SLEEP_OPTIONS.map((hours) => `${hours} 小时`)

const today = ref<TodayVo | null>(null)
const dietDay = ref<DietDayVo | null>(null)
const routine = ref<WorkoutRoutineVo | null>(null)
const loading = ref(false)
const saving = ref(false)

const targets = computed(() => today.value?.targets ?? null)
const totals = computed(() => dietDay.value?.evaluation.totals ?? null)

const dateText = computed(() => {
  if (!today.value) {
    return ''
  }
  const [, month, day] = today.value.date.split('-').map(Number)
  return `${month}月${day}日 ${WEEKDAY_LABELS[today.value.targets.dayOfWeek]}`
})

/** 问候语只跟随手机时间，不参与任何业务判断. */
const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 11) {
    return '早上好'
  }
  if (hour < 14) {
    return '中午好'
  }
  return hour < 18 ? '下午好' : '晚上好'
})

const hasWorkout = computed(() => targets.value?.recommendedWorkout.type !== 'REST')
const workoutChanged = computed(
  () =>
    targets.value !== null &&
    targets.value.recommendedWorkout.type !== targets.value.scheduledWorkout.type,
)
const adjustedForInjury = computed(() => Boolean(routine.value?.safetyNotice))

const kcalPercent = computed(() =>
  totals.value && targets.value ? ratio(totals.value.energyKcal, targets.value.targetKcal) : 0,
)

/** 热量环颜色跟随后端的饮食评估状态（超预算等提醒时变色）. */
const ringColor = computed(() =>
  dietDay.value ? DIET_STATUS_TONES[dietDay.value.evaluation.status] : 'var(--brand)',
)

/** 三大营养素：今天的餐单对目标；没有餐单时只显示目标. */
const macroRows = computed(() => {
  const t = targets.value
  if (!t) {
    return []
  }
  const e = totals.value
  return [
    { key: 'protein', label: '蛋白质', value: e?.proteinG ?? null, target: t.proteinG, color: 'var(--c-protein)' },
    { key: 'carbs', label: '碳水', value: e?.carbsG ?? null, target: t.carbsG, color: 'var(--c-carbs)' },
    { key: 'fat', label: '脂肪', value: e?.fatG ?? null, target: t.fatG, color: 'var(--c-fat)' },
  ]
})

/** 四餐：当天餐单的热量对每餐预算；没有餐单时只显示预算. */
const mealRows = computed(() =>
  (targets.value?.mealBudgets ?? []).map((budget) => ({
    slot: budget.slot,
    label: budget.slotLabel,
    budget: budget.energyKcal,
    kcal: dietDay.value?.meals.find((meal) => meal.slot === budget.slot)?.energyKcal ?? null,
  })),
)

const waterDone = computed(
  () => today.value !== null && today.value.waterMl >= today.value.waterTargetMl,
)
const sleepDone = computed(() => today.value?.sleepHours !== null && today.value?.sleepHours !== undefined)
const checkins = computed(() => [
  today.value?.workoutDone ?? false,
  waterDone.value,
  sleepDone.value,
  body.weighedToday,
])
const doneCount = computed(() => checkins.value.filter(Boolean).length)

const readinessShort = computed(
  () => READINESS_OPTIONS.find((option) => option.value === today.value?.readiness)?.shortLabel ?? '',
)

const sleepIndex = computed(() => {
  const hours = today.value?.sleepHours ?? DEFAULT_SLEEP_HOURS
  const index = SLEEP_OPTIONS.indexOf(Math.round(hours * 2) / 2)
  return index < 0 ? SLEEP_OPTIONS.indexOf(DEFAULT_SLEEP_HOURS) : index
})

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
    await Promise.all([loadDiet(), loadRoutine(true)])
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

/** 餐单只在启用方案后才有；没有方案时热量环只显示目标. */
async function loadDiet(): Promise<void> {
  if (!today.value?.plan) {
    dietDay.value = null
    return
  }
  dietDay.value = await getDietDay(today.value.date)
}

/** 进入页面时总是重新拉取（伤病可能改过）；切换状态时只在建议训练变了才拉取. */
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
    await Promise.all([loadRoutine(), loadDiet()])
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

function chooseReadiness(): void {
  uni.showActionSheet({
    itemList: READINESS_OPTIONS.map((option) => option.label),
    success: (res) => {
      const option = READINESS_OPTIONS[res.tapIndex]
      if (today.value && option && option.value !== today.value.readiness) {
        saveStatus(option.value, today.value.workoutDone)
      }
    },
  })
}

function toggleWorkoutDone(): void {
  if (today.value) {
    saveStatus(today.value.readiness, !today.value.workoutDone)
  }
}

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
    if (cups > 0) {
      uni.showToast({ title: `+${CUP_ML}ml`, icon: 'none' })
    }
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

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

function ratio(value: number, max: number): number {
  return max > 0 ? Math.min(100, Math.round((value / max) * 100)) : 0
}

function percentText(value: number, max: number): string {
  return `${ratio(value, max)}%`
}

function goDiet(): void {
  uni.switchTab({ url: TAB_ROUTES.diet })
}

function goPlan(): void {
  uni.switchTab({ url: TAB_ROUTES.plan })
}

function goBody(): void {
  uni.switchTab({ url: TAB_ROUTES.body })
}

function goWeigh(): void {
  body.weightSheetRequested = true
  goBody()
}

function goWorkout(): void {
  uni.navigateTo({ url: ROUTES.workout })
}
</script>

<template>
  <view class="page">
    <view class="top">
      <view>
        <text class="top-date">{{ dateText || ' ' }}</text>
        <text class="top-title">{{ greeting }}</text>
      </view>
      <view v-if="today" class="top-progress">
        <view class="top-dots">
          <view v-for="(done, index) in checkins" :key="index" class="top-dot" :class="{ on: done }" />
        </view>
        <text class="top-progress-text">今日 {{ doneCount }}/4</text>
      </view>
    </view>

    <view v-if="body.missingProfile" class="card empty-state">
      <view class="empty-icon">
        <AppIcon name="user" :size="60" :color="PALETTE.brand" />
      </view>
      <text class="empty-title">先建个身体档案</text>
      <text class="empty-desc">填好身高体重，帮你算出每天该吃多少</text>
      <button class="btn btn-primary" @tap="goBody">去建档</button>
    </view>

    <template v-else-if="today && targets">
      <!-- 热量环：当天餐单对目标 -->
      <view class="card hero" @tap="goDiet">
        <view class="hero-main">
          <ProgressRing :percent="kcalPercent" :size="236" :thickness="22" :color="ringColor">
            <text class="ring-num num">{{ totals ? totals.energyKcal : targets.targetKcal }}</text>
            <text class="ring-sub">{{ totals ? `/ ${targets.targetKcal} kcal` : '目标 kcal' }}</text>
          </ProgressRing>
          <view class="macros">
            <view v-for="row in macroRows" :key="row.key" class="macro">
              <view class="macro-head">
                <text class="macro-label">{{ row.label }}</text>
                <text class="macro-value">
                  <text class="num">{{ row.value ?? row.target }}</text>
                  <text class="macro-target">{{ row.value === null ? 'g' : ` / ${row.target}g` }}</text>
                </text>
              </view>
              <view class="bar">
                <view
                  class="bar-fill"
                  :style="{
                    width: row.value === null ? '0%' : percentText(row.value, row.target),
                    background: row.color,
                  }"
                />
              </view>
            </view>
          </view>
        </view>
        <view class="hero-foot">
          <text class="tag tag-brand">{{ targets.dietTag }}</text>
          <view class="hero-plan" @tap.stop="goPlan">
            <text v-if="today.plan" class="hero-plan-text">
              {{ today.plan.name }} · 第 {{ today.plan.currentWeek }}/{{ today.plan.durationWeeks }} 周
            </text>
            <text v-else class="hero-plan-text hero-plan-cta">选个方案，生成每日餐单</text>
            <AppIcon name="chevron-right" :size="28" :color="PALETTE.ink3" />
          </view>
        </view>
      </view>

      <view v-if="targets.adjustmentNote" class="note note-amber adjust">
        <AppIcon name="info" :size="32" :color="PALETTE.amber" />
        <text>{{ targets.adjustmentNote }}</text>
      </view>

      <!-- 训练：今天的主操作 -->
      <view class="card workout" :class="{ done: today.workoutDone, rest: !hasWorkout }">
        <view class="workout-main" @tap="hasWorkout ? goWorkout() : toggleWorkoutDone()">
          <view class="workout-icon">
            <AppIcon :name="hasWorkout ? 'dumbbell' : 'leaf'" :size="48" color="#ffffff" />
          </view>
          <view class="workout-info">
            <view class="workout-title">
              <text class="workout-name">{{ targets.recommendedWorkout.label }}</text>
              <text v-if="workoutChanged" class="workout-badge">已调整</text>
            </view>
            <text class="workout-meta">
              <template v-if="hasWorkout">
                {{ targets.recommendedWorkout.durationMinutes }} 分钟 · {{ targets.recommendedWorkout.energyKcal }} kcal ·
                {{ routine?.exercises.length ?? 0 }} 个动作
              </template>
              <template v-else>{{ targets.recommendedWorkout.focus }}</template>
            </text>
          </view>
          <view class="workout-go">
            <AppIcon
              :name="today.workoutDone ? 'check' : hasWorkout ? 'play' : 'check'"
              :size="hasWorkout && !today.workoutDone ? 34 : 38"
              :color="today.workoutDone ? PALETTE.brand : hasWorkout ? PALETTE.brand : PALETTE.ink4"
            />
          </view>
        </view>
        <view class="workout-foot">
          <text v-if="!hasWorkout" class="workout-hint">{{ today.workoutDone ? '今天步数已达标' : '点一下标记步数达标' }}</text>
          <text v-else-if="adjustedForInjury && !today.workoutDone" class="workout-hint">已按伤病调整动作</text>
          <text v-else class="workout-hint">{{ today.workoutDone ? '今天已完成训练' : '点开始跟练，结束自动打卡' }}</text>
          <text v-if="hasWorkout" class="workout-toggle" @tap="toggleWorkoutDone">
            {{ today.workoutDone ? '撤销打卡' : '直接打卡' }}
          </text>
        </view>
      </view>

      <!-- 打卡格子 -->
      <view class="grid">
        <view class="tile" @tap="changeWater(1)">
          <view class="tile-head">
            <view class="tile-icon water">
              <AppIcon name="droplet" :size="36" :color="PALETTE.sky" />
            </view>
            <view v-if="today.waterMl > 0" class="tile-minus" @tap.stop="changeWater(-1)">
              <AppIcon name="minus" :size="24" :color="PALETTE.ink3" />
            </view>
          </view>
          <text class="tile-value">
            <text class="num">{{ today.waterMl }}</text>
            <text class="tile-unit">/{{ today.waterTargetMl }}ml</text>
          </text>
          <view class="bar tile-bar">
            <view
              class="bar-fill"
              :style="{ width: percentText(today.waterMl, today.waterTargetMl), background: 'var(--sky)' }"
            />
          </view>
          <view class="tile-foot">
            <text class="tile-label">喝水</text>
            <view class="tile-plus">
              <AppIcon name="plus" :size="24" color="#ffffff" :stroke="3" />
            </view>
          </view>
        </view>

        <picker :range="sleepLabels" :value="sleepIndex" :disabled="saving" @change="onSleepChange">
          <view class="tile">
            <view class="tile-head">
              <view class="tile-icon sleep">
                <AppIcon name="moon" :size="34" :color="PALETTE.violet" />
              </view>
              <AppIcon v-if="sleepDone" name="check" :size="32" :color="PALETTE.brand" :stroke="2.6" />
            </view>
            <text class="tile-value">
              <template v-if="sleepDone">
                <text class="num">{{ today.sleepHours }}</text><text class="tile-unit"> 小时</text>
              </template>
              <text v-else class="tile-empty">未记录</text>
            </text>
            <view class="tile-foot tile-foot-gap">
              <text class="tile-label">昨晚睡眠</text>
              <AppIcon name="chevron-right" :size="26" :color="PALETTE.ink4" />
            </view>
          </view>
        </picker>

        <view class="tile" @tap="goWeigh">
          <view class="tile-head">
            <view class="tile-icon weight">
              <AppIcon name="scale" :size="34" :color="PALETTE.protein" />
            </view>
            <AppIcon v-if="body.weighedToday" name="check" :size="32" :color="PALETTE.brand" :stroke="2.6" />
          </view>
          <text class="tile-value">
            <text class="num">{{ body.trend?.currentWeightKg ?? '—' }}</text>
            <text class="tile-unit"> kg</text>
          </text>
          <view class="tile-foot tile-foot-gap">
            <text class="tile-label">{{ body.weighedToday ? '今天已称' : '称一下体重' }}</text>
            <AppIcon name="chevron-right" :size="26" :color="PALETTE.ink4" />
          </view>
        </view>

        <view class="tile" @tap="chooseReadiness">
          <view class="tile-head">
            <view class="tile-icon mood">
              <AppIcon name="bolt" :size="34" :color="PALETTE.amber" />
            </view>
          </view>
          <text class="tile-value tile-text">{{ readinessShort }}</text>
          <view class="tile-foot tile-foot-gap">
            <text class="tile-label">今天状态</text>
            <AppIcon name="chevron-right" :size="26" :color="PALETTE.ink4" />
          </view>
        </view>
      </view>

      <!-- 四餐 -->
      <view class="section">
        <view class="section-head" @tap="goDiet">
          <text class="section-title">今日餐单</text>
          <view class="section-more">
            <text class="section-link">去调整</text>
            <AppIcon name="chevron-right" :size="26" :color="PALETTE.ink3" />
          </view>
        </view>
        <view class="card meals" @tap="goDiet">
          <view v-for="row in mealRows" :key="row.slot" class="meal">
            <text class="meal-slot">{{ row.label }}</text>
            <view class="bar meal-bar">
              <view class="bar-fill" :style="{ width: row.kcal === null ? '0%' : percentText(row.kcal, row.budget) }" />
            </view>
            <text class="meal-kcal">
              <text v-if="row.kcal !== null" class="num">{{ row.kcal }}</text>
              <text class="meal-budget">{{ row.kcal === null ? '' : ' / ' }}{{ row.budget }}</text>
            </text>
          </view>
        </view>
      </view>
    </template>

    <view v-else-if="loading" class="loading">
      <view class="skeleton sk-hero" />
      <view class="skeleton sk-card" />
      <view class="sk-grid">
        <view class="skeleton sk-tile" />
        <view class="skeleton sk-tile" />
      </view>
    </view>

    <view v-else class="card empty-state">
      <view class="empty-icon">
        <AppIcon name="refresh" :size="56" :color="PALETTE.ink3" />
      </view>
      <text class="empty-title">没加载出来</text>
      <text class="empty-desc">网络不太好，点一下再试</text>
      <button class="btn btn-primary" @tap="load">重试</button>
    </view>
  </view>
</template>

<style scoped>
.top {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin: 8rpx 4rpx 28rpx;
}

.top-date {
  display: block;
  font-size: 24rpx;
  color: var(--ink-3);
}

.top-title {
  display: block;
  margin-top: 4rpx;
  font-size: 48rpx;
  font-weight: 800;
  letter-spacing: 1rpx;
}

.top-progress {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  padding-bottom: 8rpx;
}

.top-dots {
  display: flex;
  gap: 8rpx;
}

.top-dot {
  width: 28rpx;
  height: 10rpx;
  border-radius: 10rpx;
  background: var(--ink-4);
}

.top-dot.on {
  background: var(--brand);
}

.top-progress-text {
  margin-top: 10rpx;
  font-size: 22rpx;
  font-weight: 600;
  color: var(--ink-3);
}

/* 热量环 */
.hero {
  padding: 36rpx 32rpx 28rpx;
}

.hero-main {
  display: flex;
  align-items: center;
  gap: 40rpx;
}

.ring-num {
  font-size: 56rpx;
  line-height: 1.1;
  color: var(--ink-1);
}

.ring-sub {
  margin-top: 4rpx;
  font-size: 21rpx;
  color: var(--ink-3);
}

.macros {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 26rpx;
}

.macro-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 10rpx;
}

.macro-label {
  font-size: 24rpx;
  color: var(--ink-2);
}

.macro-value {
  font-size: 28rpx;
  color: var(--ink-1);
}

.macro-target {
  font-size: 21rpx;
  color: var(--ink-3);
}

.hero-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 28rpx;
  padding-top: 24rpx;
  border-top: 1px solid var(--line);
}

.hero-plan {
  display: flex;
  align-items: center;
  gap: 4rpx;
  max-width: 440rpx;
}

.hero-plan-text {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 24rpx;
  color: var(--ink-2);
}

.hero-plan-cta {
  font-weight: 600;
  color: var(--brand-dark);
}

.adjust {
  margin-bottom: 24rpx;
}

/* 训练卡 */
.workout {
  padding: 0;
  overflow: hidden;
  background: var(--brand-grad);
  box-shadow: var(--shadow-float);
}

.workout.rest {
  background: linear-gradient(135deg, #a5b4c3 0%, #7b8ea3 100%);
  box-shadow: var(--shadow-card);
}

.workout-main {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: 32rpx 32rpx 24rpx;
}

.workout-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 92rpx;
  height: 92rpx;
  border-radius: 28rpx;
  background: rgba(255, 255, 255, 0.2);
}

.workout-info {
  flex: 1;
  min-width: 0;
}

.workout-title {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.workout-name {
  font-size: 36rpx;
  font-weight: 800;
  color: #ffffff;
}

.workout-badge {
  padding: 2rpx 12rpx;
  border-radius: 8rpx;
  background: rgba(255, 255, 255, 0.22);
  font-size: 20rpx;
  font-weight: 600;
  color: #ffffff;
}

.workout-meta {
  display: block;
  margin-top: 6rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.85);
}

.workout-go {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 88rpx;
  height: 88rpx;
  border-radius: 50%;
  background: #ffffff;
}

.workout-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18rpx 32rpx;
  background: rgba(0, 0, 0, 0.08);
}

.workout-hint {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.85);
}

.workout-toggle {
  font-size: 23rpx;
  font-weight: 600;
  color: #ffffff;
}

/* 打卡格子 */
.grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20rpx;
}

.tile {
  display: flex;
  flex-direction: column;
  height: 236rpx;
  box-sizing: border-box;
  padding: 26rpx 26rpx 22rpx;
  border-radius: var(--r-xl);
  background: var(--bg-card);
  box-shadow: var(--shadow-card);
}

.tile-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.tile-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 64rpx;
  height: 64rpx;
  border-radius: 20rpx;
}

.tile-icon.water {
  background: var(--sky-soft);
}

.tile-icon.sleep {
  background: var(--violet-soft);
}

.tile-icon.weight {
  background: #fff1e8;
}

.tile-icon.mood {
  background: var(--amber-soft);
}

.tile-minus {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 48rpx;
  height: 48rpx;
  border-radius: 50%;
  background: var(--bg-subtle);
}

.tile-value {
  margin-top: 20rpx;
  font-size: 44rpx;
  line-height: 1.2;
  color: var(--ink-1);
}

.tile-text {
  font-size: 40rpx;
  font-weight: 700;
}

.tile-unit {
  font-size: 22rpx;
  font-weight: 500;
  color: var(--ink-3);
}

.tile-empty {
  font-size: 34rpx;
  font-weight: 700;
  color: var(--ink-4);
}

.tile-bar {
  margin-top: 12rpx;
  height: 10rpx;
}

.tile-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
}

.tile-label {
  font-size: 23rpx;
  color: var(--ink-3);
}

.tile-plus {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  background: var(--sky);
}

/* 四餐 */
.section-more {
  display: flex;
  align-items: center;
}

.meals {
  padding: 12rpx 32rpx;
}

.meal {
  display: flex;
  align-items: center;
  gap: 24rpx;
  height: 84rpx;
}

.meal-slot {
  width: 64rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.meal-bar {
  flex: 1;
  height: 10rpx;
}

.meal-kcal {
  width: 168rpx;
  text-align: right;
  font-size: 28rpx;
  color: var(--ink-1);
}

.meal-budget {
  font-size: 22rpx;
  color: var(--ink-3);
}

/* 加载骨架 */
.sk-hero {
  height: 360rpx;
  margin-bottom: 24rpx;
}

.sk-card {
  height: 200rpx;
  margin-bottom: 24rpx;
}

.sk-grid {
  display: flex;
  gap: 20rpx;
}

.sk-tile {
  flex: 1;
  height: 236rpx;
}
</style>
