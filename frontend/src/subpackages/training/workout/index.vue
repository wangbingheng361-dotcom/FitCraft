<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { getToday, updateTodayStatus } from '@/api/plan'
import { getWorkoutRoutine } from '@/api/training'
import type { TodayVo, WorkoutRoutineVo } from '@/api/types'
import AppIcon from '@/components/AppIcon.vue'
import BottomSheet from '@/components/BottomSheet.vue'
import ProgressRing from '@/components/ProgressRing.vue'
import { PALETTE } from '@/constants/palette'
import { showError } from '@/utils/feedback'

/**
 * 训练跟练：执行今天建议的训练课（由后端结合方案、当日状态与伤病选出），按组打勾并做组间休息倒计时，
 * 结束时打卡并把消耗计入今日目标。计时只用于交互，按时间戳计算，切到后台再回来也不会走偏。
 * 页面只突出“现在做哪个动作、点哪里完成一组”，其余动作折成列表，注意事项收进弹层。
 */

const today = ref<TodayVo | null>(null)
const routine = ref<WorkoutRoutineVo | null>(null)
const setsDone = ref<number[]>([])
const loading = ref(true)
const saving = ref(false)

const startedAt = ref(0)
const now = ref(Date.now())
const restEndsAt = ref(0)
const restExercise = ref('')
const restTotal = ref(0)
/** 用户点选的动作；为空时跟随第一个没做完的动作. */
const pickedIndex = ref<number | null>(null)
const noticeSheet = ref(false)
let timer: ReturnType<typeof setInterval> | undefined
let restAlerted = true

const workout = computed(() => routine.value?.workout ?? null)
const isRestDay = computed(() => workout.value?.type === 'REST')
const totalSets = computed(() => routine.value?.totalSets ?? 0)
const finishedSets = computed(() =>
  setsDone.value.reduce((sum, done, index) => sum + Math.min(done, setOf(index)), 0),
)
const remainingSets = computed(() => totalSets.value - finishedSets.value)
const currentIndex = computed(() => setsDone.value.findIndex((done, index) => done < setOf(index)))
const restLeft = computed(() => Math.max(0, Math.ceil((restEndsAt.value - now.value) / 1000)))
const elapsedText = computed(() => clock(Math.floor((now.value - startedAt.value) / 1000)))
const focusIndex = computed(() => {
  const picked = pickedIndex.value
  if (picked !== null && setsDone.value[picked] < setOf(picked)) {
    return picked
  }
  return currentIndex.value
})
const focusExercise = computed(() =>
  focusIndex.value >= 0 ? (routine.value?.exercises[focusIndex.value] ?? null) : null,
)
/** 环形进度：休息时画剩余休息时间，否则画已完成组数；只用于展示. */
const ringPercent = computed(() => {
  if (restLeft.value > 0 && restTotal.value > 0) {
    return (restLeft.value / restTotal.value) * 100
  }
  return totalSets.value > 0 ? (finishedSets.value / totalSets.value) * 100 : 0
})
const notices = computed(() =>
  [today.value?.targets.adjustmentNote, routine.value?.safetyNotice].filter(
    (text): text is string => !!text,
  ),
)

onLoad(() => {
  load()
})

onUnload(() => {
  stopTimer()
})

async function load(): Promise<void> {
  loading.value = true
  try {
    today.value = await getToday()
    routine.value = await getWorkoutRoutine(today.value.targets.recommendedWorkout.type)
    setsDone.value = routine.value.exercises.map(() => 0)
    if (!isRestDay.value) {
      startTimer()
    }
  } catch (error) {
    showError(error)
  } finally {
    loading.value = false
  }
}

function startTimer(): void {
  startedAt.value = Date.now()
  now.value = startedAt.value
  timer = setInterval(tick, 1000)
  // #ifdef MP-WEIXIN
  uni.setKeepScreenOn({ keepScreenOn: true })
  // #endif
}

function stopTimer(): void {
  if (timer) {
    clearInterval(timer)
    timer = undefined
  }
  // #ifdef MP-WEIXIN
  uni.setKeepScreenOn({ keepScreenOn: false })
  // #endif
}

function tick(): void {
  now.value = Date.now()
  if (!restAlerted && restLeft.value === 0) {
    restAlerted = true
    uni.vibrateShort({ fail: () => undefined })
  }
}

function setOf(index: number): number {
  return routine.value?.exercises[index]?.sets ?? 0
}

function clock(totalSeconds: number): string {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
}

/** 完成一组：做满后再点一次清零重做；还有剩余组时开始组间休息倒计时. */
function completeSet(index: number): void {
  const exercise = routine.value?.exercises[index]
  if (!exercise) {
    return
  }
  const next = setsDone.value[index] >= exercise.sets ? 0 : setsDone.value[index] + 1
  setsDone.value[index] = next
  if (next > 0 && exercise.restSeconds > 0 && remainingSets.value > 0) {
    restEndsAt.value = Date.now() + exercise.restSeconds * 1000
    restExercise.value = exercise.name
    restTotal.value = exercise.restSeconds
    restAlerted = false
    now.value = Date.now()
  }
}

function pickExercise(index: number): void {
  pickedIndex.value = index
}

function setLabel(index: number): string {
  const done = setsDone.value[index]
  return done >= setOf(index) ? '已完成' : `${done}/${setOf(index)}`
}

function skipRest(): void {
  restEndsAt.value = 0
  restAlerted = true
}

async function finish(): Promise<void> {
  if (!today.value || saving.value) {
    return
  }
  if (remainingSets.value > 0 && !(await confirmEarlyFinish())) {
    return
  }
  saving.value = true
  try {
    if (!today.value.workoutDone) {
      today.value = await updateTodayStatus({ readiness: today.value.readiness, workoutDone: true })
    }
    stopTimer()
    uni.showToast({ title: '训练完成，已计入今日消耗', icon: 'none' })
    setTimeout(() => uni.navigateBack(), 800)
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

function confirmEarlyFinish(): Promise<boolean> {
  return new Promise((resolve) => {
    uni.showModal({
      title: '提前结束',
      content: `还有 ${remainingSets.value} 组没有完成，确定结束并打卡吗？`,
      success: (res) => resolve(res.confirm),
      fail: () => resolve(false),
    })
  })
}

function goBack(): void {
  uni.navigateBack()
}
</script>

<template>
  <view class="page">
    <view v-if="loading">
      <view class="skeleton sk-board" />
      <view class="skeleton sk-focus" />
    </view>

    <template v-else-if="routine && workout && today">
      <!-- 计时板 -->
      <view class="board">
        <view class="board-top">
          <view class="board-head">
            <text class="board-title">{{ workout.label }}</text>
            <text class="board-focus">{{ workout.focus }}</text>
          </view>
          <view v-if="notices.length" class="board-tip" @tap="noticeSheet = true">
            <AppIcon name="shield" :size="28" color="#fcd34d" />
            <text class="board-tip-text">注意</text>
          </view>
        </view>

        <view v-if="!isRestDay" class="board-ring" @tap="restLeft > 0 && skipRest()">
          <ProgressRing
            :percent="ringPercent"
            :size="300"
            :thickness="14"
            :color="restLeft > 0 ? PALETTE.sky : PALETTE.brand"
            track="rgba(255, 255, 255, 0.1)"
            inner="var(--ink-1)"
          >
            <template v-if="restLeft > 0">
              <text class="ring-k">组间休息</text>
              <text class="ring-num num rest">{{ restLeft }}</text>
              <text class="ring-sub">点一下跳过</text>
            </template>
            <template v-else>
              <text class="ring-k">已用时</text>
              <text class="ring-num num">{{ elapsedText }}</text>
              <text class="ring-sub">{{ finishedSets }}/{{ totalSets }} 组</text>
            </template>
          </ProgressRing>
        </view>

        <view v-if="!isRestDay" class="board-stats">
          <view class="board-stat">
            <text class="board-stat-v num">{{ workout.durationMinutes }}</text>
            <text class="board-stat-k">建议分钟</text>
          </view>
          <view class="board-stat">
            <text class="board-stat-v num">{{ workout.energyKcal }}</text>
            <text class="board-stat-k">约 kcal</text>
          </view>
          <view class="board-stat">
            <text class="board-stat-v num">{{ remainingSets }}</text>
            <text class="board-stat-k">剩余组</text>
          </view>
        </view>
      </view>

      <!-- 当前动作 -->
      <view v-if="!isRestDay && focusExercise" class="card focus">
        <text class="focus-k">第 {{ focusIndex + 1 }}/{{ routine.exercises.length }} 个动作</text>
        <view class="focus-title">
          <text class="focus-name">{{ focusExercise.name }}</text>
          <text v-if="focusExercise.replacedName" class="tag tag-amber">已替换</text>
        </view>
        <text class="focus-meta">{{ focusExercise.muscle }} · {{ focusExercise.reps }}</text>
        <view class="sets">
          <view
            v-for="set in focusExercise.sets"
            :key="set"
            class="set"
            :class="{ on: set <= setsDone[focusIndex], next: set === setsDone[focusIndex] + 1 }"
          >
            <AppIcon v-if="set <= setsDone[focusIndex]" name="check" :size="30" color="#ffffff" :stroke="3" />
            <text v-else class="set-no num">{{ set }}</text>
          </view>
        </view>
        <button class="btn btn-primary btn-block focus-btn" @tap="completeSet(focusIndex)">
          完成第 {{ setsDone[focusIndex] + 1 }} 组
        </button>
      </view>

      <view v-else-if="!isRestDay" class="card all-done">
        <view class="all-done-icon">
          <AppIcon name="check" :size="56" color="#ffffff" :stroke="3" />
        </view>
        <text class="all-done-title">全部完成</text>
        <text class="all-done-desc">用时 {{ elapsedText }}，记得打卡</text>
      </view>

      <!-- 动作列表 -->
      <view class="section-head list-head">
        <text class="section-title">{{ isRestDay ? '今日建议' : '全部动作' }}</text>
      </view>
      <view class="card list">
        <view
          v-for="(exercise, index) in routine.exercises"
          :key="exercise.name"
          class="ex"
          :class="{ on: !isRestDay && index === focusIndex, done: setsDone[index] >= exercise.sets }"
          @tap="pickExercise(index)"
        >
          <view class="ex-badge">
            <AppIcon
              v-if="!isRestDay && setsDone[index] >= exercise.sets"
              name="check"
              :size="26"
              color="#ffffff"
              :stroke="3"
            />
            <text v-else class="ex-no num">{{ index + 1 }}</text>
          </view>
          <view class="ex-body">
            <text class="ex-name">{{ exercise.name }}</text>
            <text class="ex-meta">{{ exercise.sets }} 组 × {{ exercise.reps }}</text>
          </view>
          <text v-if="!isRestDay" class="ex-progress">{{ setLabel(index) }}</text>
        </view>
      </view>

      <view class="bottom-space" />
      <view class="bottom-bar">
        <button v-if="isRestDay" class="btn btn-soft btn-block" @tap="goBack">返回今日</button>
        <button v-else class="btn btn-primary btn-block" :disabled="saving" @tap="finish">
          {{ today.workoutDone ? '结束跟练' : '完成并打卡' }}
        </button>
      </view>
    </template>

    <view v-else class="card empty-state">
      <view class="empty-icon">
        <AppIcon name="dumbbell" :size="60" :color="PALETTE.brand" />
      </view>
      <text class="empty-title">训练课没加载出来</text>
      <button class="btn btn-primary" @tap="load">重试</button>
    </view>

    <BottomSheet v-if="noticeSheet" title="训练注意事项" @close="noticeSheet = false">
      <view v-for="text in notices" :key="text" class="notice">
        <AppIcon name="info" :size="32" :color="PALETTE.amber" />
        <text class="notice-text">{{ text }}</text>
      </view>
      <view v-for="exercise in routine?.exercises ?? []" :key="exercise.name">
        <view v-if="exercise.replacedName" class="notice">
          <AppIcon name="swap" :size="32" :color="PALETTE.brand" />
          <text class="notice-text">
            {{ exercise.replacedForLabel }}：用「{{ exercise.name }}」代替「{{ exercise.replacedName }}」
          </text>
        </view>
      </view>
    </BottomSheet>
  </view>
</template>

<style scoped>
/* 计时板 */
.board {
  padding: 32rpx;
  border-radius: var(--r-2xl);
  background: var(--ink-1);
  box-shadow: var(--shadow-float);
  color: #ffffff;
}

.board-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.board-head {
  display: flex;
  flex-direction: column;
}

.board-title {
  font-size: 36rpx;
  font-weight: 800;
}

.board-focus {
  margin-top: 4rpx;
  font-size: 23rpx;
  opacity: 0.6;
}

.board-tip {
  display: flex;
  align-items: center;
  gap: 6rpx;
  padding: 8rpx 18rpx;
  border-radius: 999rpx;
  background: rgba(252, 211, 77, 0.15);
}

.board-tip-text {
  font-size: 23rpx;
  font-weight: 600;
  color: #fcd34d;
}

.board-ring {
  display: flex;
  justify-content: center;
  margin: 32rpx 0 28rpx;
}

.ring-k {
  font-size: 22rpx;
  opacity: 0.6;
}

.ring-num {
  margin: 4rpx 0;
  font-size: 72rpx;
  line-height: 1.1;
  color: #ffffff;
}

.ring-num.rest {
  color: var(--sky);
}

.ring-sub {
  font-size: 22rpx;
  opacity: 0.6;
}

.board-stats {
  display: flex;
  padding-top: 24rpx;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.board-stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.board-stat-v {
  font-size: 34rpx;
}

.board-stat-k {
  margin-top: 2rpx;
  font-size: 20rpx;
  opacity: 0.55;
}

/* 当前动作 */
.focus {
  margin-top: 24rpx;
  padding: 36rpx 32rpx 32rpx;
}

.focus-k {
  font-size: 22rpx;
  font-weight: 600;
  color: var(--brand);
}

.focus-title {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-top: 8rpx;
}

.focus-name {
  font-size: 40rpx;
  font-weight: 800;
}

.focus-meta {
  display: block;
  margin-top: 6rpx;
  font-size: 25rpx;
  color: var(--ink-3);
}

.sets {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
  margin-top: 32rpx;
}

.set {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 80rpx;
  height: 80rpx;
  border-radius: 50%;
  background: var(--bg-subtle);
}

.set.on {
  background: var(--brand);
}

.set.next {
  background: var(--brand-soft);
  box-shadow: inset 0 0 0 3rpx var(--brand);
}

.set-no {
  font-size: 30rpx;
  color: var(--ink-3);
}

.set.next .set-no {
  color: var(--brand-dark);
}

.focus-btn {
  margin-top: 36rpx;
  height: 104rpx;
  font-size: 32rpx;
}

.all-done {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: 24rpx;
  padding: 48rpx 32rpx;
}

.all-done-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 112rpx;
  height: 112rpx;
  border-radius: 50%;
  background: var(--brand-grad);
}

.all-done-title {
  margin-top: 20rpx;
  font-size: 36rpx;
  font-weight: 800;
}

.all-done-desc {
  margin-top: 6rpx;
  font-size: 25rpx;
  color: var(--ink-3);
}

/* 动作列表 */
.list-head {
  margin-top: 40rpx;
}

.list {
  padding: 8rpx 16rpx;
}

.ex {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 20rpx 16rpx;
  border-radius: var(--r-md);
}

.ex.on {
  background: var(--brand-soft);
}

.ex-badge {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 52rpx;
  height: 52rpx;
  border-radius: 50%;
  background: var(--bg-subtle);
}

.ex.on .ex-badge {
  background: var(--brand-dark);
}

.ex.done .ex-badge {
  background: var(--brand);
}

.ex-no {
  font-size: 24rpx;
  color: var(--ink-2);
}

.ex.on .ex-no {
  color: #ffffff;
}

.ex-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.ex-name {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 28rpx;
  font-weight: 600;
}

.ex.done .ex-name {
  color: var(--ink-3);
}

.ex-meta {
  margin-top: 2rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.ex-progress {
  font-size: 23rpx;
  font-weight: 600;
  color: var(--ink-3);
}

.ex.done .ex-progress {
  color: var(--brand);
}

/* 底部按钮 */
.bottom-space {
  height: 160rpx;
}

.bottom-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 10;
  padding: 20rpx 32rpx calc(20rpx + env(safe-area-inset-bottom));
  background: rgba(244, 245, 247, 0.92);
  backdrop-filter: blur(12px);
}

/* 注意事项 */
.notice {
  display: flex;
  align-items: flex-start;
  gap: 16rpx;
  padding: 20rpx 0;
  border-bottom: 1px solid var(--line);
}

.notice-text {
  flex: 1;
  font-size: 26rpx;
  line-height: 1.7;
  color: var(--ink-2);
}

.sk-board {
  height: 560rpx;
  border-radius: var(--r-2xl);
}

.sk-focus {
  height: 400rpx;
  margin-top: 24rpx;
}
</style>
