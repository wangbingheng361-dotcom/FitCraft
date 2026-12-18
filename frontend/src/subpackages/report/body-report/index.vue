<script setup lang="ts">
import { computed, getCurrentInstance, nextTick, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { BodyErrorCode, getBodyReport } from '@/api/body'
import { ApiError } from '@/api/http'
import { PlanErrorCode } from '@/api/plan'
import type { BodyReportVo, ReportScoreVo } from '@/api/types'
import { TAB_ROUTES } from '@/constants/routes'
import { showError } from '@/utils/feedback'

/** 雷达图画布尺寸（rpx），与样式里的 .radar 一致. */
const RADAR_WIDTH = 600
const RADAR_HEIGHT = 440

/** 画布不能使用 CSS 变量，颜色取自 App.vue 的设计令牌. */
const COLOR_BRAND = '#0d9488'
const COLOR_BRAND_FILL = 'rgba(13, 148, 136, 0.18)'
const COLOR_GRID = '#dce0e6'
const COLOR_LABEL = '#4b5563'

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

  ctx.setFontSize(12)
  ctx.setTextAlign('center')
  ctx.setFillStyle(COLOR_LABEL)
  scores.forEach((s, i) => {
    const p = at(i, 1.18)
    ctx.fillText(`${s.label} ${s.score}`, p.x, p.y + 4)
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
    <view v-if="blocker === 'noPlan'" class="card">
      <text class="card-title">还没有执行中的方案</text>
      <text class="card-desc">身体报告按方案的训练排期与饮食目标评分，先选一个方案开始执行。</text>
      <button class="btn btn-primary btn-block gap-top" @tap="goPlan">去选方案</button>
    </view>

    <view v-else-if="blocker === 'noProfile'" class="card">
      <text class="card-title">先完善身体档案</text>
      <text class="card-desc">建档后才能计算代谢指标与身体报告。</text>
      <button class="btn btn-primary btn-block gap-top" @tap="goBody">去建档</button>
    </view>

    <template v-else-if="report">
      <view class="card hero">
        <view class="hero-main">
          <text class="hero-k">阶段身体报告 · {{ shortDate(report.statsFrom) }} ~ {{ shortDate(report.statsTo) }}</text>
          <text class="hero-title">{{ report.planName }}</text>
          <text class="hero-sub">连续打卡 {{ report.streakDays }} 天 · 本周训练 {{ workoutText }}</text>
        </view>
        <view class="hero-score">
          <text class="hero-num">{{ report.overallScore }}</text>
          <text class="hero-k">综合评分</text>
        </view>
      </view>

      <view class="card">
        <text class="card-title">阶段核心数据</text>
        <view class="tiles">
          <view class="tile">
            <text class="tile-k">周期体重变化</text>
            <text class="tile-v" :class="{ down: (report.weightChangeKg ?? 0) < 0 }">{{ weightChangeText }}</text>
            <text class="tile-s">当前 {{ report.currentWeightKg }} kg · 自 {{ shortDate(report.planStartDate) }}</text>
          </view>
          <view class="tile">
            <text class="tile-k">体脂率变化</text>
            <text class="tile-v">{{ bodyFatChangeText }}</text>
            <text class="tile-s">{{ report.musclePreservationLabel }}</text>
          </view>
          <view class="tile">
            <text class="tile-k">BMR / TDEE</text>
            <text class="tile-v">{{ report.metrics.bmrKcal }} / {{ report.metrics.tdeeKcal }}</text>
            <text class="tile-s">BMI {{ report.metrics.bmi }}（{{ report.metrics.bmiLevelLabel }}）</text>
          </view>
          <view class="tile">
            <text class="tile-k">睡眠 / 饮水</text>
            <text class="tile-v">
              {{ report.avgSleepHours === null ? '—' : `${report.avgSleepHours}h` }} /
              {{ report.avgWaterMl === null ? '—' : report.avgWaterMl }}
            </text>
            <text class="tile-s">饮水目标 {{ report.metrics.targetWaterMl }} ml</text>
          </view>
        </view>
      </view>

      <view class="card">
        <text class="card-title">五维评估</text>
        <canvas canvas-id="report-radar" id="report-radar" class="radar" />
        <view class="score-list">
          <view v-for="score in report.scores" :key="score.dimension" class="score-row">
            <text class="score-label">{{ score.label }}</text>
            <view class="score-bar">
              <view class="score-fill" :style="{ width: `${score.score}%` }" />
            </view>
            <text class="score-num">{{ score.score }}</text>
          </view>
        </view>
        <text class="hint">统计 {{ report.statsFrom }} 到今天；睡眠与饮水取记录过的日子的平均值。</text>
      </view>

      <view class="card">
        <text class="card-title">下阶段调整建议</text>
        <view v-if="report.plateau" class="alert alert-amber gap-top">
          检测到短期平台期：建议本周安排 1 天平热量高碳回碳日
        </view>
        <view v-for="(text, index) in report.prescriptions" :key="index" class="advice">
          <text class="advice-no">0{{ index + 1 }}</text>
          <text class="advice-text">{{ text }}</text>
        </view>
      </view>

      <button class="btn btn-soft btn-block" @tap="copySummary">复制报告摘要</button>
    </template>

    <view v-else-if="loading" class="empty">生成报告中…</view>
  </view>
</template>

<style scoped>
.gap-top {
  margin-top: 24rpx;
}

.hero {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  background: var(--ink-1);
  border: none;
  color: #ffffff;
}

.hero-main {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.hero-k {
  font-size: 21rpx;
  opacity: 0.7;
}

.hero-title {
  margin-top: 6rpx;
  font-size: 32rpx;
  font-weight: 800;
}

.hero-sub {
  margin-top: 8rpx;
  font-size: 22rpx;
  opacity: 0.85;
}

.hero-score {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  margin-left: 20rpx;
}

.hero-num {
  font-size: 68rpx;
  font-weight: 800;
  line-height: 1;
  color: #5eead4;
}

.tiles {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  margin-top: 16rpx;
}

.tile {
  display: flex;
  flex-direction: column;
  width: 48.5%;
  margin-bottom: 16rpx;
  padding: 20rpx;
  border-radius: var(--r-md);
  background: var(--bg-subtle);
  box-sizing: border-box;
}

.tile-k {
  font-size: 21rpx;
  color: var(--ink-3);
}

.tile-v {
  margin-top: 6rpx;
  font-size: 30rpx;
  font-weight: 700;
}

.tile-v.down {
  color: var(--brand-dark);
}

.tile-s {
  margin-top: 4rpx;
  font-size: 20rpx;
  color: var(--ink-2);
}

.radar {
  width: 600rpx;
  height: 440rpx;
  margin: 8rpx auto 0;
}

.score-list {
  margin-top: 8rpx;
}

.score-row {
  display: flex;
  align-items: center;
  padding: 8rpx 0;
}

.score-label {
  width: 140rpx;
  font-size: 23rpx;
  color: var(--ink-2);
}

.score-bar {
  flex: 1;
  height: 14rpx;
  border-radius: 7rpx;
  background: var(--bg-subtle);
  overflow: hidden;
}

.score-fill {
  height: 100%;
  border-radius: 7rpx;
  background: var(--brand);
}

.score-num {
  width: 64rpx;
  text-align: right;
  font-size: 24rpx;
  font-weight: 700;
}

.hint {
  display: block;
  margin-top: 12rpx;
  font-size: 21rpx;
  color: var(--ink-3);
}

.advice {
  display: flex;
  padding: 16rpx 0;
  border-top: 1px solid var(--line);
  font-size: 24rpx;
  line-height: 1.6;
}

.advice:first-of-type {
  margin-top: 12rpx;
  border-top: none;
}

.advice-no {
  margin-right: 12rpx;
  font-weight: 800;
  color: var(--ink-1);
}

.advice-text {
  flex: 1;
  color: var(--ink-2);
}
</style>
