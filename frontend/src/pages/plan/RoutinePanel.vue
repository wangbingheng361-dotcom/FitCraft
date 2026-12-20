<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { WorkoutRoutineVo } from '@/api/types'
import AppIcon from '@/components/AppIcon.vue'
import { PALETTE } from '@/constants/palette'

const props = defineProps<{ routine: WorkoutRoutineVo; day: number; restLabel?: string }>()
// 休息日课程也可能包含提示性的占位动作。
const hasMoves = computed(
  () => props.routine.workout.durationMinutes > 0 && props.routine.exercises.length > 0,
)
const expanded = ref(false)
const noticeOpen = ref(false)

watch(() => props.day, () => {
  expanded.value = false
  noticeOpen.value = false
})

function toggle(): void {
  if (hasMoves.value) {
    expanded.value = !expanded.value
  }
}
</script>

<template>
  <view class="routine">
    <view class="summary" @tap="toggle">
      <view class="symbol">
        <AppIcon :name="hasMoves ? 'dumbbell' : 'moon'" :size="42" :color="PALETTE.brandDark" />
      </view>
      <view class="main">
        <text class="card-title">{{ routine.workout.label }}</text>
        <text v-if="hasMoves" class="meta">
          {{ routine.workout.durationMinutes }} 分钟 · {{ routine.exercises.length }} 个动作 · {{ routine.totalSets }} 组
        </text>
        <text v-else class="meta">{{ restLabel || routine.workout.focus }}</text>
      </view>
      <view v-if="hasMoves" class="action">
        <text>{{ expanded ? '收起' : '看动作' }}</text>
        <AppIcon :name="expanded ? 'chevron-down' : 'chevron-right'" :size="26" :color="PALETTE.brandDark" />
      </view>
    </view>
    <view v-if="expanded && hasMoves" class="moves">
      <view v-if="routine.safetyNotice" class="notice" @tap="noticeOpen = !noticeOpen">
        <view class="notice-title">
          <AppIcon name="shield" :size="28" :color="PALETTE.amber" />
          <text>训练安全提示 · 疼痛时立即停止</text>
          <AppIcon :name="noticeOpen ? 'chevron-down' : 'chevron-right'" :size="26" :color="PALETTE.ink2" />
        </view>
        <text v-if="noticeOpen" class="notice-detail">{{ routine.safetyNotice }}</text>
      </view>
      <view v-for="(exercise, i) in routine.exercises" :key="i" class="move">
        <text class="num order">{{ i + 1 }}</text>
        <view class="main">
          <text>{{ exercise.name }}</text>
          <text v-if="exercise.replacedName" class="swap">已按{{ exercise.replacedForLabel }}替换</text>
        </view>
        <text class="dose">{{ exercise.sets }} × {{ exercise.reps }}</text>
      </view>
    </view>
  </view>
</template>

<style scoped>
.summary, .move, .action, .symbol {
  display: flex;
  align-items: center;
}
.summary, .move { gap: 18rpx; }
.symbol {
  flex: none;
  justify-content: center;
  width: 86rpx;
  height: 86rpx;
  border-radius: var(--r-lg);
  background: var(--brand-soft);
}
.main { flex: 1; }
.meta, .swap {
  display: block;
  font-size: 23rpx;
  margin-top: 4rpx;
  color: var(--ink-2);
}
.action {
  font-size: 24rpx;
  font-weight: 600;
  gap: 4rpx;
}
.action, .swap { color: var(--brand-dark); }
.moves { margin-top: 20rpx; }
.notice {
  background: var(--amber-soft);
  border-radius: var(--r-md);
  font-size: 24rpx;
  padding: 18rpx;
  margin-bottom: 12rpx;
}
.notice-title {
  display: flex;
  gap: 10rpx;
  align-items: center;
  font-weight: 600;
}
.notice-title text { flex: 1; }
.notice-detail { display: block; margin-top: 14rpx; line-height: 1.6; }
.move {
  padding: 20rpx 0;
  border-top: 1rpx solid var(--line);
  font-size: 26rpx;
}
.move:last-child { padding-bottom: 0; }
.order {
  color: var(--brand-dark);
  width: 34rpx;
  text-align: center;
}
.dose { font-size: 24rpx; color: var(--ink-2); }
</style>
