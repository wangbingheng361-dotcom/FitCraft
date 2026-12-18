<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { getToday, updateTodayStatus } from '@/api/plan'
import { getWorkoutRoutine } from '@/api/training'
import type { TodayVo, WorkoutRoutineVo } from '@/api/types'
import { showError } from '@/utils/feedback'

/**
 * 训练跟练：执行今天建议的训练课（由后端结合方案、当日状态与伤病选出），按组打勾并做组间休息倒计时，
 * 结束时打卡并把消耗计入今日目标。计时只用于交互，按时间戳计算，切到后台再回来也不会走偏。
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
    restAlerted = false
    now.value = Date.now()
  }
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
    <view v-if="loading" class="empty">加载中…</view>

    <template v-else-if="routine && workout && today">
      <view class="card board">
        <text class="board-title">{{ workout.label }}</text>
        <text class="board-focus">{{ workout.focus }}</text>
        <template v-if="!isRestDay">
          <text class="board-clock">{{ elapsedText }}</text>
          <text class="board-meta">
            已完成 {{ finishedSets }}/{{ totalSets }} 组 · 建议 {{ workout.durationMinutes }} 分钟 · 约
            {{ workout.energyKcal }} kcal
          </text>
          <view v-if="restLeft > 0" class="rest" @tap="skipRest">
            <text class="rest-num">{{ restLeft }}s</text>
            <text class="rest-text">组间休息 · {{ restExercise }} · 点击跳过</text>
          </view>
        </template>
      </view>

      <view v-if="today.targets.adjustmentNote" class="alert alert-amber">
        {{ today.targets.adjustmentNote }}
      </view>
      <view v-if="routine.safetyNotice" class="alert alert-amber">
        {{ routine.safetyNotice }}
      </view>

      <view
        v-for="(exercise, index) in routine.exercises"
        :key="exercise.name"
        class="card exercise"
        :class="{ done: setsDone[index] >= exercise.sets, current: index === currentIndex }"
      >
        <view class="exercise-head">
          <text class="exercise-no">{{ index + 1 }}</text>
          <view class="exercise-body">
            <view class="exercise-title">
              <text class="exercise-name">{{ exercise.name }}</text>
              <text v-if="exercise.replacedName" class="tag tag-amber">已替换</text>
            </view>
            <text v-if="exercise.replacedName" class="exercise-replaced">
              {{ exercise.replacedForLabel }}：代替「{{ exercise.replacedName }}」
            </text>
            <text class="exercise-meta">
              {{ exercise.muscle }} · {{ exercise.sets }} 组 × {{ exercise.reps }}
              <template v-if="exercise.restSeconds > 0"> · 组间休 {{ exercise.restSeconds }}s</template>
            </text>
          </view>
        </view>
        <view v-if="!isRestDay" class="exercise-foot">
          <view class="dots">
            <view
              v-for="set in exercise.sets"
              :key="set"
              class="dot"
              :class="{ on: set <= setsDone[index] }"
            />
          </view>
          <button
            class="btn set-btn"
            :class="setsDone[index] >= exercise.sets ? 'btn-soft' : 'btn-primary'"
            @tap="completeSet(index)"
          >
            {{ setsDone[index] >= exercise.sets ? '已完成 · 重做' : `完成第 ${setsDone[index] + 1} 组` }}
          </button>
        </view>
      </view>

      <button v-if="isRestDay" class="btn btn-soft btn-block finish" @tap="goBack">返回今日</button>
      <button
        v-else
        class="btn btn-primary btn-block finish"
        :disabled="saving"
        @tap="finish"
      >
        {{ today.workoutDone ? '结束跟练（今日已打卡）' : `完成训练并打卡 · 约 ${workout.energyKcal} kcal` }}
      </button>
    </template>

    <view v-else class="empty">训练课加载失败，请返回重试</view>
  </view>
</template>

<style scoped>
.board {
  display: flex;
  flex-direction: column;
  align-items: center;
  background: var(--ink-1);
  border-color: var(--ink-1);
  color: #ffffff;
  text-align: center;
}

.board-title {
  font-size: 32rpx;
  font-weight: 700;
}

.board-focus {
  margin-top: 6rpx;
  font-size: 22rpx;
  opacity: 0.75;
}

.board-clock {
  margin: 16rpx 0 6rpx;
  font-size: 80rpx;
  font-weight: 700;
  letter-spacing: 2rpx;
}

.board-meta {
  font-size: 22rpx;
  opacity: 0.8;
}

.rest {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: 20rpx;
  padding: 16rpx 32rpx;
  border-radius: var(--r-md);
  background: rgba(255, 255, 255, 0.12);
}

.rest-num {
  font-size: 48rpx;
  font-weight: 700;
  color: #5eead4;
}

.rest-text {
  margin-top: 4rpx;
  font-size: 22rpx;
  opacity: 0.85;
}

.exercise.current {
  border-color: var(--brand);
}

.exercise.done {
  background: var(--brand-soft);
  border-color: var(--brand-border);
}

.exercise-head {
  display: flex;
  align-items: flex-start;
}

.exercise-no {
  width: 44rpx;
  height: 44rpx;
  margin-right: 18rpx;
  border-radius: 50%;
  background: var(--bg-subtle);
  font-size: 22rpx;
  font-weight: 700;
  line-height: 44rpx;
  text-align: center;
  color: var(--ink-2);
}

.exercise.done .exercise-no {
  background: var(--brand);
  color: #ffffff;
}

.exercise-body {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.exercise-title {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.exercise-title .tag {
  flex-shrink: 0;
}

.exercise-name {
  font-size: 28rpx;
  font-weight: 600;
}

.exercise-replaced {
  margin-top: 4rpx;
  font-size: 22rpx;
  color: var(--amber);
}

.exercise-meta {
  margin-top: 4rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.exercise-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18rpx;
}

.dots {
  display: flex;
  gap: 10rpx;
}

.dot {
  width: 22rpx;
  height: 22rpx;
  border-radius: 50%;
  background: var(--line-strong);
}

.dot.on {
  background: var(--brand);
}

.set-btn {
  padding: 0 28rpx;
  height: 64rpx;
  line-height: 64rpx;
  font-size: 24rpx;
}

.finish {
  margin-top: 12rpx;
}
</style>
