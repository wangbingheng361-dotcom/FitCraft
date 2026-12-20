<script setup lang="ts">
import { ref } from 'vue'
import type { WorkoutRoutineVo, WorkoutType } from '@/api/types'
import AppIcon from '@/components/AppIcon.vue'
import BottomSheet from '@/components/BottomSheet.vue'
import { WEEKDAY_LABELS } from '@/constants/labels'
import { PALETTE } from '@/constants/palette'
import WeekStrip from './WeekStrip.vue'

/** 在副本里连续调整多天，点完成时一次性更新，直接关闭会丢弃本次改动。 */
const props = defineProps<{ days: WorkoutType[]; routines: WorkoutRoutineVo[] }>()
const emit = defineEmits<{ save: [days: WorkoutType[]] }>()
const weekdays = Object.values(WEEKDAY_LABELS)
const draft = ref<WorkoutType[]>([])
const selected = ref(0)
const editing = ref(false)

function edit(index: number): void {
  selected.value = index
  draft.value = [...props.days]
  editing.value = true
}

function save(): void {
  emit('save', draft.value)
  editing.value = false
}
</script>

<template>
  <view class="card schedule-editor">
    <view class="section-head">
      <text class="card-title">每周排期</text>
      <view class="edit" @tap="edit(0)">
        <AppIcon name="edit" :size="28" :color="PALETTE.brandDark" />
        <text>编辑</text>
      </view>
    </view>
    <WeekStrip :days="days" @pick="edit" />

    <BottomSheet v-if="editing" title="调整排期" footer @close="editing = false">
      <view class="draft">
        <WeekStrip :days="draft" :selected="selected" @pick="selected = $event" />
      </view>
      <view class="section-head">
        <text class="card-title">{{ weekdays[selected] }}的安排</text>
        <text class="reset" @tap="draft = [...days]">撤销本次修改</text>
      </view>
      <view class="workouts">
        <view
          v-for="{ workout } in routines"
          :key="workout.type"
          class="option"
          :class="{ picked: draft[selected] === workout.type }"
          @tap="draft[selected] = workout.type"
        >
          <text>{{ workout.label }}</text>
          <text v-if="workout.durationMinutes" class="duration">{{ workout.durationMinutes }} 分钟</text>
          <AppIcon v-else name="moon" :size="28" :color="PALETTE.brandDark" />
        </view>
      </view>
      <template #footer>
        <button class="btn btn-primary btn-block" @tap="save">完成排期</button>
      </template>
    </BottomSheet>
  </view>
</template>

<style scoped>
.schedule-editor { padding: 26rpx 24rpx; }
.edit, .reset {
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 6rpx 0;
  font-size: 25rpx;
  font-weight: 600;
  color: var(--brand-dark);
}
.draft { margin: 12rpx 0 28rpx; }
.workouts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14rpx;
  padding-bottom: 4rpx;
}
.option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--bg-subtle);
  color: var(--ink-1);
  border-radius: var(--r-md);
  height: 88rpx;
  padding: 0 20rpx;
  font-weight: 600;
  font-size: 26rpx;
}
.duration { color: var(--ink-2); font-size: 22rpx; font-weight: 400; }
.picked {
  background: var(--brand-soft);
  box-shadow: inset 0 0 0 2rpx var(--brand);
  color: var(--brand-dark);
}
</style>
