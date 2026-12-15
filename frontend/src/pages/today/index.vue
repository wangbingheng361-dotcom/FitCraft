<script setup lang="ts">
import { computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useBodyStore } from '@/stores/body'
import { showError } from '@/utils/feedback'

const WEEKDAYS = ['日', '一', '二', '三', '四', '五', '六']

const body = useBodyStore()
const metrics = computed(() => body.metrics)

const todayText = computed(() => {
  const now = new Date()
  return `${now.getMonth() + 1}月${now.getDate()}日 · 星期${WEEKDAYS[now.getDay()]}`
})

onShow(() => {
  body.refresh().catch(showError)
})

function goBody(): void {
  uni.switchTab({ url: '/pages/body/index' })
}
</script>

<template>
  <view class="page">
    <view class="greeting">
      <text class="greeting-date">{{ todayText }}</text>
      <text class="greeting-title">今天也轻一点</text>
    </view>

    <view v-if="body.missingProfile" class="card">
      <text class="card-title">先完善身体档案</text>
      <text class="card-desc">填写身高、体重和活动水平后，为你计算每日热量预算与饮水目标。</text>
      <button class="btn btn-primary btn-block onboarding-btn" @tap="goBody">去填写</button>
    </view>

    <template v-else-if="metrics">
      <view class="card hero">
        <text class="hero-label">每日维持热量 TDEE</text>
        <view class="hero-value">
          <text class="hero-num">{{ metrics.tdeeKcal }}</text>
          <text class="hero-unit">kcal</text>
        </view>
        <text class="hero-note">减脂期每日摄入不低于安全下限 {{ metrics.safeMinKcal }} kcal</text>
      </view>

      <view class="grid">
        <view class="card stat">
          <text class="stat-label">基础代谢 BMR</text>
          <view class="stat-line">
            <text class="stat-value">{{ metrics.bmrKcal }}</text>
            <text class="stat-unit">kcal</text>
          </view>
        </view>
        <view class="card stat">
          <text class="stat-label">BMI</text>
          <view class="stat-line">
            <text class="stat-value">{{ metrics.bmi }}</text>
            <text class="tag tag-brand">{{ metrics.bmiLevelLabel }}</text>
          </view>
        </view>
        <view class="card stat">
          <text class="stat-label">饮水目标</text>
          <view class="stat-line">
            <text class="stat-value">{{ metrics.targetWaterMl }}</text>
            <text class="stat-unit">ml</text>
          </view>
        </view>
        <view class="card stat">
          <text class="stat-label">理想体重</text>
          <view class="stat-line">
            <text class="stat-value">{{ metrics.idealWeightMinKg }}–{{ metrics.idealWeightMaxKg }}</text>
            <text class="stat-unit">kg</text>
          </view>
        </view>
      </view>

      <view v-if="metrics.waistHipRiskHigh" class="alert alert-amber">
        腰臀比 {{ metrics.waistHipRatio }} 偏高，内脏脂肪风险较大，建议优先控制精制碳水并保持规律有氧。
      </view>
    </template>

    <view v-else-if="body.loading" class="empty">加载中…</view>

    <view class="sec-bar">今日安排</view>
    <view class="card">
      <text class="card-title">训练与三餐打卡</text>
      <text class="card-desc">「方案」模块上线后，这里会展示今天的训练、三餐计划与完成进度。</text>
    </view>
  </view>
</template>

<style scoped>
.greeting {
  display: flex;
  flex-direction: column;
  margin: 8rpx 4rpx 24rpx;
}

.greeting-date {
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

.hero-label {
  font-size: 24rpx;
  opacity: 0.85;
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

.grid {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
}

.stat {
  width: calc(50% - 10rpx);
  box-sizing: border-box;
}

.stat-label {
  font-size: 22rpx;
  color: var(--ink-3);
}

.stat-line {
  display: flex;
  align-items: center;
  margin-top: 10rpx;
}

.stat-value {
  font-size: 36rpx;
  font-weight: 700;
  margin-right: 10rpx;
}

.stat-unit {
  font-size: 22rpx;
  color: var(--ink-3);
}
</style>
