<script setup lang="ts">
import type { PlanPhaseVo } from '@/api/types'

defineProps<{ phases: PlanPhaseVo[]; current?: number }>()
</script>

<template>
  <view class="timeline">
    <view v-for="phase in phases" :key="phase.week" class="entry" :class="{ now: phase.week === current }">
      <view class="num week">{{ phase.week }}</view>
      <view class="body">
        <view class="title">
          <text>{{ phase.title }}</text>
          <text v-if="phase.week === current" class="tag tag-brand">本周</text>
        </view>
        <text class="card-desc">{{ phase.description }}</text>
      </view>
    </view>
  </view>
</template>

<style scoped>
.timeline { padding: 16rpx 0; }
.entry {
  display: flex;
  position: relative;
  gap: 22rpx;
  padding-bottom: 32rpx;
}
.entry:last-child { padding-bottom: 0; }
.entry:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 25rpx;
  top: 48rpx;
  bottom: 0;
  width: 3rpx;
  background: var(--brand-border);
}
.week {
  display: flex;
  justify-content: center;
  align-items: center;
  color: var(--brand-dark);
  background: var(--brand-soft);
  border-radius: 50%;
  width: 52rpx;
  height: 52rpx;
  z-index: 1;
}
.now .week { color: var(--bg-card); background: var(--brand-dark); }
.body { flex: 1; }
.title {
  display: flex;
  align-items: center;
  gap: 12rpx;
  font-size: 29rpx;
  font-weight: 700;
  min-height: 52rpx;
}
</style>
