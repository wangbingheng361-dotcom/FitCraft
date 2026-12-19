<script setup lang="ts">
import { computed, getCurrentInstance, nextTick, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { BodyErrorCode, getBodyReport } from '@/api/body'
import { ApiError } from '@/api/http'
import { PlanErrorCode } from '@/api/plan'
import type { BodyReportVo, ReportScoreVo } from '@/api/types'
import AppIcon from '@/components/AppIcon.vue'
import ProgressRing from '@/components/ProgressRing.vue'
import { PALETTE } from '@/constants/palette'
import { TAB_ROUTES } from '@/constants/routes'
import { showError } from '@/utils/feedback'

/** 雷达图画布尺寸（rpx），与样式里的 .radar 一致. */
const RADAR_WIDTH = 600
const RADAR_HEIGHT = 480

/** 画布不能使用 CSS 变量，颜色取自 PALETTE（与 App.vue 的设计令牌一致）. */
const COLOR_BRAND = PALETTE.brand
const COLOR_BRAND_FILL = PALETTE.brandFill
const COLOR_GRID = PALETTE.line
const COLOR_LABEL = PALETTE.ink2

type Blocker = 'noProfile' | 'noPlan' | null

const instance = getCurrentInstance()
const report = ref<BodyReportVo | null>(null)
const blocker = ref<Blocker>(null)
const loading = ref(false)

/** 带正负号的变化量，正数前加“+”. */
function signed(value: number): string {
  return value > 0 ? `+${value}` : String(value)
}

/** yyyy-MM-dd → MM-DD. */
function shortDate(date: string): string {
  return date.slice(5)
}

const weightChangeText = computed(() => {
  const change = report.value?.weightChangeKg
  return change === null || change === undefined ? '—' : `${signed(change)} kg`
})

const bodyFatChangeText = computed(() => {
  const change = report.value?.bodyFatChangePct
  return change === null || change === undefined ? '—' : `${signed(change)}%`
})

/** 数字和单位分开展示：变化量与单位. */
const weightChangeNum = computed(() => {
  const change = report.value?.weightChangeKg
  return change === null || change === undefined ? '—' : signed(change)
})

const bodyFatChangeNum = computed(() => {
  const change = report.value?.bodyFatChangePct
  return change === null || change === undefined ? '—' : signed(change)
})

const workoutText = computed(() => {
  const r = report.value
  return r && r.workoutDue > 0 ? `${r.workoutDone}/${r.workoutDue} 次` : '暂无应练'
})

/** 在画布上画五维雷达：网格、轴线、得分多边形与标签. */
function drawRadar(scores: ReportScoreVo[]): void {
  const ctx = uni.createCanvasContext('report-radar', instance?.proxy)
  const width = uni.upx2px(RADAR_WIDTH)
  const height = uni.upx2px(RADAR_HEIGHT)
  const cx = width / 2
  const cy = height / 2 + 6
  const radius = Math.min(width, height) / 2 - 40
  const angle = (i: number) => -Math.PI / 2 + (i * 2 * Math.PI) / scores.length
  const at = (i: number, ratio: number) => ({
    x: cx + Math.cos(angle(i)) * radius * ratio,
    y: cy + Math.sin(angle(i)) * radius * ratio,
  })

  ctx.setStrokeStyle(COLOR_GRID)
  ctx.setLineWidth(1)
  for (const ratio of [0.25, 0.5, 0.75, 1]) {
    ctx.beginPath()
    scores.forEach((_, i) => {
      const p = at(i, ratio)
      if (i === 0) {
        ctx.moveTo(p.x, p.y)
      } else {
        ctx.lineTo(p.x, p.y)
      }
    })
    ctx.closePath()
    ctx.stroke()
  }
  scores.forEach((_, i) => {
    const p = at(i, 1)
    ctx.beginPath()
    ctx.moveTo(cx, cy)
    ctx.lineTo(p.x, p.y)
    ctx.stroke()
  })

  ctx.beginPath()
  scores.forEach((s, i) => {
    const p = at(i, s.score / 100)
    if (i === 0) {
      ctx.moveTo(p.x, p.y)
    } else {
      ctx.lineTo(p.x, p.y)
    }
  })
  ctx.closePath()
  ctx.setFillStyle(COLOR_BRAND_FILL)
  ctx.fill()
  ctx.setStrokeStyle(COLOR_BRAND)
  ctx.setLineWidth(2)
  ctx.stroke()

  ctx.setFillStyle(COLOR_BRAND)
  scores.forEach((s, i) => {
    const p = at(i, s.score / 100)
    ctx.beginPath()
    ctx.arc(p.x, p.y, 3, 0, 2 * Math.PI)
    ctx.fill()
  })

  ctx.setTextAlign('center')
  scores.forEach((s, i) => {
    // 上半圈的标签整体放在顶点上方，下半圈放在下方，避免压住网格
    const p = at(i, 1.16)
    const labelY = p.y < cy - 1 ? p.y - 16 : p.y + 4
    ctx.setFontSize(12)
    ctx.setFillStyle(COLOR_LABEL)
    ctx.fillText(s.label, p.x, labelY)
    ctx.setFontSize(14)
    ctx.setFillStyle(PALETTE.ink1)
    ctx.fillText(String(s.score), p.x, labelY + 16)
  })
  ctx.draw()
}

function summaryText(r: BodyReportVo): string {
  const lines = [
    `轻塑 FitCraft · 阶段身体报告（${r.statsFrom} ~ ${r.statsTo}）`,
    `方案：${r.planName}，综合评分 ${r.overallScore}`,
    `体重变化 ${weightChangeText.value}，体脂率变化 ${bodyFatChangeText.value}，连续打卡 ${r.streakDays} 天`,
    ...r.scores.map((s) => `${s.label} ${s.score}`),
    ...r.prescriptions.map((p, i) => `${i + 1}. ${p}`),
  ]
  return lines.join('\n')
}

function copySummary(): void {
  if (report.value) {
    uni.setClipboardData({ data: summaryText(report.value) })
  }
}

function waterText(r: BodyReportVo): string {
  return r.avgWaterMl === null ? '—' : String(r.avgWaterMl)
}

function sleepText(r: BodyReportVo): string {
  return r.avgSleepHours === null ? '—' : String(r.avgSleepHours)
}

function goPlan(): void {
  uni.switchTab({ url: TAB_ROUTES.plan })
}

function goBody(): void {
  uni.navigateBack()
}

onShow(async () => {
  loading.value = true
  try {
    report.value = await getBodyReport()
    blocker.value = null
    await nextTick()
    drawRadar(report.value.scores)
  } catch (error) {
    report.value = null
    if (error instanceof ApiError && error.code === PlanErrorCode.NO_ACTIVE_PLAN) {
      blocker.value = 'noPlan'
    } else if (error instanceof ApiError && error.code === BodyErrorCode.PROFILE_NOT_FOUND) {
      blocker.value = 'noProfile'
    } else {
      showError(error)
    }
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <view class="page">
    <view v-if="blocker === 'noPlan'" class="card empty-state">
      <view class="empty-icon">
        <AppIcon name="target" :size="60" :color="PALETTE.brand" />
      </view>
      <text class="empty-title">还没有执行中的方案</text>
      <text class="empty-desc">报告按方案的训练排期和饮食目标评分</text>
      <button class="btn btn-primary" @tap="goPlan">去选方案</button>
    </view>

    <view v-else-if="blocker === 'noProfile'" class="card empty-state">
      <view class="empty-icon">
        <AppIcon name="user" :size="60" :color="PALETTE.brand" />
      </view>
      <text class="empty-title">先建个身体档案</text>
      <button class="btn btn-primary" @tap="goBody">去建档</button>
    </view>

    <template v-else-if="report">
      <!-- 综合评分 -->
      <view class="hero">
        <ProgressRing
          :percent="report.overallScore"
          :size="200"
          :thickness="16"
          color="#ffffff"
          track="rgba(255, 255, 255, 0.2)"
          inner="var(--brand-dark)"
        >
          <text class="hero-num num">{{ report.overallScore }}</text>
          <text class="hero-k">综合评分</text>
        </ProgressRing>
        <view class="hero-main">
          <text class="hero-range">{{ shortDate(report.statsFrom) }} ~ {{ shortDate(report.statsTo) }}</text>
          <text class="hero-title">{{ report.planName }}</text>
          <view class="hero-chips">
            <text class="hero-chip">连续打卡 {{ report.streakDays }} 天</text>
            <text class="hero-chip">本周训练 {{ workoutText }}</text>
          </view>
        </view>
      </view>

      <!-- 核心数据 -->
      <view class="tiles">
        <view class="tile">
          <text class="tile-k">体重变化</text>
          <view class="tile-row">
            <text class="tile-v num" :class="{ down: (report.weightChangeKg ?? 0) < 0 }">{{ weightChangeNum }}</text>
            <text class="tile-u">kg</text>
          </view>
          <text class="tile-s">当前 {{ report.currentWeightKg }} kg</text>
        </view>
        <view class="tile">
          <text class="tile-k">体脂率变化</text>
          <view class="tile-row">
            <text class="tile-v num" :class="{ none: report.bodyFatChangePct === null }">{{ bodyFatChangeNum }}</text>
            <text class="tile-u">%</text>
          </view>
          <text class="tile-s">{{ report.musclePreservationLabel }}</text>
        </view>
        <view class="tile">
          <text class="tile-k">平均睡眠</text>
          <view class="tile-row">
            <text class="tile-v num" :class="{ none: report.avgSleepHours === null }">{{ sleepText(report) }}</text>
            <text class="tile-u">小时</text>
          </view>
          <text class="tile-s">按记录过的日子平均</text>
        </view>
        <view class="tile">
          <text class="tile-k">平均饮水</text>
          <view class="tile-row">
            <text class="tile-v num" :class="{ none: report.avgWaterMl === null }">{{ waterText(report) }}</text>
            <text class="tile-u">ml</text>
          </view>
          <text class="tile-s">目标 {{ report.metrics.targetWaterMl }} ml</text>
        </view>
      </view>

      <!-- 五维评估 -->
      <view class="card">
        <text class="card-title">五维评估</text>
        <canvas canvas-id="report-radar" id="report-radar" class="radar" />
      </view>

      <!-- 调整建议 -->
      <view class="section-head">
        <text class="section-title">下阶段怎么调</text>
      </view>
      <view v-if="report.plateau" class="note note-amber plateau">
        <AppIcon name="trend" :size="30" :color="PALETTE.amber" />
        <text>进入短期平台期：本周安排 1 天平热量高碳回碳日</text>
      </view>
      <view class="card advice-card">
        <view v-for="(text, index) in report.prescriptions" :key="index" class="advice">
          <text class="advice-no num">{{ index + 1 }}</text>
          <text class="advice-text">{{ text }}</text>
        </view>
      </view>

      <button class="btn btn-block copy" @tap="copySummary">
        <AppIcon name="copy" :size="30" :color="PALETTE.ink2" />
        <text class="copy-text">复制报告摘要</text>
      </button>
    </template>

    <view v-else-if="loading">
      <view class="skeleton sk-hero" />
      <view class="skeleton sk-tiles" />
    </view>
  </view>
</template>

<style scoped>
/* 综合评分 */
.hero {
  display: flex;
  align-items: center;
  gap: 32rpx;
  padding: 36rpx 32rpx;
  border-radius: var(--r-2xl);
  background: var(--brand-dark);
  box-shadow: var(--shadow-float);
  color: #ffffff;
}

.hero-num {
  font-size: 64rpx;
  line-height: 1.05;
  color: #ffffff;
}

.hero-k {
  font-size: 20rpx;
  opacity: 0.75;
}

.hero-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.hero-range {
  font-size: 22rpx;
  opacity: 0.7;
}

.hero-title {
  margin-top: 6rpx;
  font-size: 34rpx;
  font-weight: 800;
}

.hero-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-top: 20rpx;
}

.hero-chip {
  padding: 6rpx 14rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.15);
  font-size: 21rpx;
}

/* 核心数据 */
.tiles {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20rpx;
  margin: 24rpx 0;
}

.tile {
  display: flex;
  flex-direction: column;
  padding: 26rpx 28rpx;
  border-radius: var(--r-xl);
  background: var(--bg-card);
  box-shadow: var(--shadow-card);
}

.tile-k {
  font-size: 23rpx;
  color: var(--ink-3);
}

.tile-row {
  display: flex;
  align-items: baseline;
  margin-top: 6rpx;
}

.tile-v {
  font-size: 48rpx;
  color: var(--ink-1);
}

.tile-v.down {
  color: var(--brand);
}

.tile-v.none {
  color: var(--ink-4);
}

.tile-u {
  margin-left: 6rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.tile-s {
  margin-top: 4rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 21rpx;
  color: var(--ink-3);
}

/* 雷达 */
.radar {
  width: 600rpx;
  height: 480rpx;
  margin: 8rpx auto 0;
}

/* 建议 */
.plateau {
  margin-bottom: 20rpx;
}

.advice-card {
  padding: 8rpx 32rpx;
}

.advice {
  display: flex;
  align-items: flex-start;
  gap: 20rpx;
  padding: 24rpx 0;
  border-bottom: 1px solid var(--line);
}

.advice:last-child {
  border-bottom: none;
}

.advice-no {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  background: var(--brand-soft);
  font-size: 24rpx;
  color: var(--brand-dark);
}

.advice-text {
  flex: 1;
  font-size: 26rpx;
  line-height: 1.7;
  color: var(--ink-2);
}

.copy {
  margin-top: 32rpx;
  background: var(--bg-card);
  box-shadow: var(--shadow-card);
  color: var(--ink-2);
}

.copy-text {
  margin-left: 10rpx;
}

.sk-hero {
  height: 272rpx;
  border-radius: var(--r-2xl);
}

.sk-tiles {
  height: 360rpx;
  margin-top: 24rpx;
}
</style>
