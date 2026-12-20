<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { DayMenuVo, MealSlot } from '@/api/types'
import AppIcon from '@/components/AppIcon.vue'
import { PALETTE } from '@/constants/palette'
import { FOOD_IMAGE_CODES } from '@/constants/foods'

const props = defineProps<{ menu: DayMenuVo; emptyText: string }>()
const openSlot = ref<MealSlot | null>(null)
// 只控制进度条宽度，餐单和目标热量都由服务端下发。
const barWidth = computed(() => {
  const { plannedKcal, targetKcal } = props.menu
  return targetKcal ? Math.min(100, plannedKcal / targetKcal * 100) + '%' : '0%'
})

watch(() => props.menu.dayOfWeek, () => {
  openSlot.value = null
})

function names(items: DayMenuVo['meals'][number]['items']): string {
  return items.map((item) => item.foodName).join(' · ')
}
</script>

<template>
  <view class="card meals">
    <view class="heading">
      <text class="card-title">餐单</text>
      <text class="calories"><text class="num planned">{{ menu.plannedKcal }}</text> / 目标 {{ menu.targetKcal }} kcal</text>
    </view>
    <view class="bar">
      <view class="bar-fill" :style="{ width: barWidth }" />
    </view>
    <view v-for="meal in menu.meals" :key="meal.slot" class="meal">
      <view class="row" @tap="meal.items.length && (openSlot = openSlot === meal.slot ? null : meal.slot)">
        <view class="thumb">
          <image
            v-if="meal.items.length && FOOD_IMAGE_CODES.has(meal.items[0].foodCode)"
            class="photo"
            :src="'/static/foods/' + meal.items[0].foodCode + '.jpg'"
            mode="aspectFill"
          />
          <AppIcon v-else name="utensils" :size="36" :color="PALETTE.ink3" />
        </view>
        <view class="intro">
          <text class="slot-label">{{ meal.slotLabel }}</text>
          <text v-if="openSlot !== meal.slot && meal.items.length" class="summary">{{ names(meal.items) }}</text>
        </view>
        <text class="amount">{{ meal.items.length ? meal.energyKcal + ' kcal' : emptyText }}</text>
        <view v-if="meal.items.length" class="toggle" :class="{ up: openSlot === meal.slot }">
          <AppIcon name="chevron-down" :size="28" :color="PALETTE.ink3" />
        </view>
      </view>
      <view v-if="openSlot === meal.slot && meal.items.length" class="ingredients">
        <view v-for="item in meal.items" :key="item.foodCode" class="ingredient">
          <text class="intro">{{ item.foodName }}</text>
          <text class="weight">{{ item.grams }} g</text>
          <text>{{ item.energyKcal }} kcal</text>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped>
.meals { padding: 28rpx 28rpx 8rpx; }
.heading, .row, .ingredient {
  display: flex;
  align-items: center;
  gap: 14rpx;
}
.heading { justify-content: space-between; }
.calories, .amount {
  font-size: 24rpx;
  color: var(--ink-2);
}
.planned { color: var(--brand-dark); font-size: 34rpx; }
.bar { margin: 15rpx 0 12rpx; height: 10rpx; }
.meal + .meal { border-top: 1rpx solid var(--line); }
.row { min-height: 112rpx; }
.thumb, .photo {
  width: 76rpx;
  height: 76rpx;
  border-radius: 50%;
}
.thumb {
  background: var(--bg-subtle);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 4rpx;
}
.intro { flex: 1; min-width: 0; }
.slot-label { font-weight: 650; font-size: 27rpx; }
.summary {
  display: block;
  color: var(--ink-2);
  font-size: 23rpx;
  margin-top: 4rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.toggle { display: flex; transition: transform 0.2s; }
.up { transform: rotate(180deg); }
.ingredients {
  margin-bottom: 20rpx;
  background: var(--bg-subtle);
  padding: 12rpx 24rpx;
  border-radius: var(--r-md);
}
.ingredient { padding: 10rpx 0; color: var(--ink-2); font-size: 25rpx; }
.weight { width: 150rpx; text-align: center; }
</style>
