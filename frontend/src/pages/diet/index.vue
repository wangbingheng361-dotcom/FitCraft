<script setup lang="ts">
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { listFoods } from '@/api/food'
import type { FoodCategory, FoodVo } from '@/api/types'
import { FOOD_CATEGORY_OPTIONS, FOOD_WARNING_LABELS, GLYCEMIC_LABELS } from '@/constants/labels'
import { showError } from '@/utils/feedback'

const foods = ref<FoodVo[]>([])
const category = ref<FoodCategory | undefined>(undefined)
const loading = ref(false)

async function load(): Promise<void> {
  loading.value = true
  try {
    foods.value = await listFoods(category.value)
  } catch (error) {
    showError(error)
  } finally {
    loading.value = false
  }
}

function selectCategory(value?: FoodCategory): void {
  if (category.value === value) {
    return
  }
  category.value = value
  load()
}

function imageOf(food: FoodVo): string {
  return `/static/foods/${food.code}.jpg`
}

onLoad(() => {
  load()
})
</script>

<template>
  <view class="page">
    <scroll-view scroll-x class="filter" :show-scrollbar="false">
      <view class="filter-row">
        <view class="chip" :class="{ on: category === undefined }" @tap="selectCategory()">全部</view>
        <view
          v-for="option in FOOD_CATEGORY_OPTIONS"
          :key="option.value"
          class="chip"
          :class="{ on: category === option.value }"
          @tap="selectCategory(option.value)"
        >
          {{ option.label }}
        </view>
      </view>
    </scroll-view>

    <view class="card list">
      <view class="list-head">
        <text class="card-title">食材库</text>
        <text class="list-meta">单份 · 手掌法估算</text>
      </view>
      <view v-for="food in foods" :key="food.code" class="food-item">
        <image class="food-thumb" :src="imageOf(food)" mode="aspectFill" lazy-load />
        <view class="food-info">
          <view class="food-name">
            <text>{{ food.name }}</text>
            <text v-if="food.warning" class="tag tag-red">{{ FOOD_WARNING_LABELS[food.warning] }}</text>
            <text v-else-if="food.glycemicIndex === 'LOW'" class="tag tag-brand">
              {{ GLYCEMIC_LABELS.LOW }}
            </text>
          </view>
          <text class="food-sub">{{ food.defaultGrams }}g · {{ food.handPortion }}</text>
          <text class="food-macro">
            蛋白 {{ food.defaultPortion.proteinG }}g · 碳水 {{ food.defaultPortion.carbsG }}g · 脂肪
            {{ food.defaultPortion.fatG }}g
          </text>
        </view>
        <view class="food-kcal">
          <text class="kcal-num">{{ food.defaultPortion.energyKcal }}</text>
          <text class="kcal-unit">kcal</text>
        </view>
      </view>
      <view v-if="!loading && foods.length === 0" class="empty">暂无食材</view>
    </view>
  </view>
</template>

<style scoped>
.filter {
  white-space: nowrap;
  margin-bottom: 20rpx;
}

.filter-row {
  display: inline-flex;
  gap: 12rpx;
}

.list-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8rpx;
}

.list-meta {
  font-size: 22rpx;
  color: var(--ink-3);
}

.food-item {
  display: flex;
  align-items: center;
  padding: 20rpx 0;
  border-top: 1px solid var(--line);
}

.food-thumb {
  width: 96rpx;
  height: 96rpx;
  border-radius: 22rpx;
  background: var(--bg-subtle);
  flex-shrink: 0;
}

.food-info {
  flex: 1;
  min-width: 0;
  margin-left: 20rpx;
  display: flex;
  flex-direction: column;
}

.food-name {
  display: flex;
  align-items: center;
  gap: 10rpx;
  font-size: 27rpx;
  font-weight: 600;
}

.food-sub,
.food-macro {
  margin-top: 4rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.food-kcal {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  margin-left: 16rpx;
}

.kcal-num {
  font-size: 32rpx;
  font-weight: 700;
}

.kcal-unit {
  font-size: 20rpx;
  color: var(--ink-3);
}
</style>
