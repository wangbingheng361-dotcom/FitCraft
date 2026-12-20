<script setup lang="ts">
import type { WorkoutType } from '@/api/types'
import { WEEKDAY_LABELS, WORKOUT_SHORT_LABELS } from '@/constants/labels'

/** 在执行页、方案详情和排期编辑器中复用同一周视图。 */
withDefaults(defineProps<{
  days: WorkoutType[]
  selected?: number
  today?: number
}>(), { selected: -1, today: -1 })
const emit = defineEmits<{ pick: [index: number] }>()
const labels = Object.values(WEEKDAY_LABELS)
</script>

<template>
  <view class="week-strip">
    <view
      v-for="(day, i) in days"
      :key="i"
      class="cell"
      :class="{ selected: i === selected, rest: day === 'REST' || day === 'STRETCH' }"
      :aria-label="labels[i] + WORKOUT_SHORT_LABELS[day]"
      role="button"
      @tap="emit('pick', i)"
    >
      <text class="weekday">{{ i === today ? '今' : labels[i].slice(1) }}</text>
      <text class="course">{{ WORKOUT_SHORT_LABELS[day] }}</text>
      <view class="indicator" />
    </view>
  </view>
</template>

<style scoped>
.week-strip {
  display: flex;
  gap: 8rpx;
}
.cell {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
  align-items: center;
  justify-content: center;
  gap: 5rpx;
  height: 116rpx;
  border-radius: var(--r-md);
  background: var(--brand-soft);
  color: var(--brand-dark);
  transition: background 0.18s, color 0.18s, transform 0.18s;
}
.cell:active { transform: scale(0.94); }
.weekday {
  font-size: 22rpx;
  font-weight: 500;
}
.course {
  font-size: 24rpx;
  font-weight: 700;
  white-space: nowrap;
}
.indicator {
  width: 22rpx;
  height: 5rpx;
  margin-top: 3rpx;
  border-radius: 8rpx;
  background: var(--brand);
}
.rest {
  background: var(--bg-subtle);
  color: var(--ink-2);
}
.rest .indicator { background: var(--ink-4); }
.selected {
  background: var(--brand-dark);
  color: var(--bg-card);
}
.selected .indicator { background: var(--plan-accent); }
</style>
