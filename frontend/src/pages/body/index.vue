<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import type {
  ActivityLevel,
  BodyProfileVo,
  Gender,
  Injury,
  RecordWeightCmd,
  SaveBodyProfileCmd,
  WeightRecordVo,
} from '@/api/types'
import AppIcon from '@/components/AppIcon.vue'
import BottomSheet from '@/components/BottomSheet.vue'
import { ACTIVITY_OPTIONS, GENDER_OPTIONS, INJURY_OPTIONS } from '@/constants/labels'
import { PALETTE } from '@/constants/palette'
import { ROUTES } from '@/constants/routes'
import { useBodyStore } from '@/stores/body'
import { showError } from '@/utils/feedback'

/** 出生年份可选范围与后端年龄校验（14–80 岁）一致；越界由后端兜底校验. */
const MIN_AGE = 14
const MAX_AGE = 80
const DEFAULT_BIRTH_YEAR = 1995

/** 趋势图绘图区的尺寸（rpx），只用于把后端给的记录画成折线. */
const CHART_WIDTH = 540
const CHART_HEIGHT = 240

/** 近期测量日志展示条数. */
const RECENT_LOGS = 5

type Tab = 'trend' | 'profile'

const TABS: { value: Tab; label: string }[] = [
  { value: 'trend', label: '体重趋势' },
  { value: 'profile', label: '身体档案' },
]

interface PickerChange {
  detail: { value: number | string }
}

interface ProfileForm {
  gender: Gender
  birthYear: number
  heightCm: string
  weightKg: string
  targetWeightKg: string
  activityLevel: ActivityLevel
  bodyFatPct: string
  waistCm: string
  hipCm: string
  injuries: Injury[]
}

interface WeightForm {
  date: string
  weightKg: string
  bodyFatPct: string
  waistCm: string
}

const body = useBodyStore()
const saving = ref(false)
const tab = ref<Tab>('trend')
const weightSheet = ref(false)

const currentYear = new Date().getFullYear()
const birthYears = Array.from(
  { length: MAX_AGE - MIN_AGE + 1 },
  (_, i) => currentYear - MAX_AGE + i,
)

const form = reactive<ProfileForm>({
  gender: 'FEMALE',
  birthYear: DEFAULT_BIRTH_YEAR,
  heightCm: '',
  weightKg: '',
  targetWeightKg: '',
  activityLevel: 'LIGHT',
  bodyFatPct: '',
  waistCm: '',
  hipCm: '',
  injuries: [],
})

const weightForm = reactive<WeightForm>({ date: '', weightKg: '', bodyFatPct: '', waistCm: '' })

const activityIndex = computed(() =>
  ACTIVITY_OPTIONS.findIndex((o) => o.value === form.activityLevel),
)
const birthYearIndex = computed(() => birthYears.indexOf(form.birthYear))

function text(value: number | null): string {
  return value === null ? '' : String(value)
}

/** 带正负号的变化量，正数前加“+”. */
function signed(value: number): string {
  return value > 0 ? `+${value}` : String(value)
}

/** yyyy-MM-dd → MM-DD. */
function shortDate(date: string): string {
  return date.slice(5)
}

function fillForm(profile: BodyProfileVo): void {
  form.gender = profile.gender
  form.birthYear = profile.birthYear
  form.heightCm = text(profile.heightCm)
  form.weightKg = text(profile.weightKg)
  form.targetWeightKg = text(profile.targetWeightKg)
  form.activityLevel = profile.activityLevel
  form.bodyFatPct = text(profile.bodyFatPct)
  form.waistCm = text(profile.waistCm)
  form.hipCm = text(profile.hipCm)
  form.injuries = [...profile.injuries]
}

function selectGender(gender: Gender): void {
  form.gender = gender
}

function onBirthYearChange(e: PickerChange): void {
  form.birthYear = birthYears[Number(e.detail.value)]
}

function onActivityChange(e: PickerChange): void {
  form.activityLevel = ACTIVITY_OPTIONS[Number(e.detail.value)].value
}

function toggleInjury(injury: Injury): void {
  form.injuries = form.injuries.includes(injury)
    ? form.injuries.filter((i) => i !== injury)
    : [...form.injuries, injury]
}

/** 表单里的伤病与已保存的不同：提示保存后才会调整训练. */
const injuriesChanged = computed(() => {
  const saved = body.profile?.injuries ?? []
  return saved.length !== form.injuries.length || form.injuries.some((i) => !saved.includes(i))
})

function optionalNumber(value: string): number | null {
  return value.trim() === '' ? null : Number(value)
}

function hasInvalidNumber(values: string[]): boolean {
  return values.some((value) => value.trim() !== '' && Number.isNaN(Number(value)))
}

/** 只做必填与数字格式检查；取值范围以后端领域校验为准，避免两端规则漂移. */
function buildCmd(): SaveBodyProfileCmd | null {
  const required: [string, string][] = [
    [form.heightCm, '身高'],
    [form.weightKg, '当前体重'],
    [form.targetWeightKg, '目标体重'],
  ]
  const missing = required.find(([value]) => value.trim() === '')
  if (missing) {
    uni.showToast({ title: `请填写${missing[1]}`, icon: 'none' })
    return null
  }
  const numbers = [form.heightCm, form.weightKg, form.targetWeightKg, form.bodyFatPct, form.waistCm, form.hipCm]
  if (hasInvalidNumber(numbers)) {
    uni.showToast({ title: '请输入有效数字', icon: 'none' })
    return null
  }
  return {
    gender: form.gender,
    birthYear: form.birthYear,
    heightCm: Number(form.heightCm),
    weightKg: Number(form.weightKg),
    targetWeightKg: Number(form.targetWeightKg),
    activityLevel: form.activityLevel,
    bodyFatPct: optionalNumber(form.bodyFatPct),
    waistCm: optionalNumber(form.waistCm),
    hipCm: optionalNumber(form.hipCm),
    injuries: form.injuries,
  }
}

async function submit(): Promise<void> {
  const cmd = buildCmd()
  if (!cmd || saving.value) {
    return
  }
  saving.value = true
  try {
    const changed = injuriesChanged.value
    await body.save(cmd)
    const notice = body.profile?.injuryNotice
    if (changed && notice) {
      // 新勾选或改动伤病后，说明系统做了哪些调整、系统的局限，并建议就医或寻求专业指导
      uni.showModal({ title: '训练安全提示', content: notice, showCancel: false, confirmText: '我知道了' })
    } else {
      uni.showToast({ title: '已保存', icon: 'success' })
    }
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

// ---------- 体重记录 ----------

function openWeightSheet(): void {
  if (!body.trend || !body.profile) {
    return
  }
  weightForm.date = body.trend.today
  weightForm.weightKg = text(body.profile.weightKg)
  weightForm.bodyFatPct = text(body.profile.bodyFatPct)
  weightForm.waistCm = text(body.profile.waistCm)
  weightSheet.value = true
}

function onWeightDateChange(e: PickerChange): void {
  weightForm.date = String(e.detail.value)
}

function buildWeightCmd(): RecordWeightCmd | null {
  if (weightForm.weightKg.trim() === '') {
    uni.showToast({ title: '请填写体重', icon: 'none' })
    return null
  }
  if (hasInvalidNumber([weightForm.weightKg, weightForm.bodyFatPct, weightForm.waistCm])) {
    uni.showToast({ title: '请输入有效数字', icon: 'none' })
    return null
  }
  return {
    date: weightForm.date,
    weightKg: Number(weightForm.weightKg),
    bodyFatPct: optionalNumber(weightForm.bodyFatPct),
    waistCm: optionalNumber(weightForm.waistCm),
  }
}

async function submitWeight(): Promise<void> {
  const cmd = buildWeightCmd()
  if (!cmd || saving.value) {
    return
  }
  saving.value = true
  try {
    await body.recordWeight(cmd)
    if (body.profile) {
      fillForm(body.profile)
    }
    weightSheet.value = false
    uni.showToast({ title: '已记录', icon: 'success' })
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

// ---------- 趋势图：只把后端给的记录换算成绘图坐标 ----------

interface ChartPoint {
  key: string
  left: string
  top: string
}

interface ChartSegment {
  key: string
  left: string
  top: string
  width: string
  transform: string
}

const DAY_MS = 24 * 60 * 60 * 1000

function dayNumber(date: string): number {
  return Math.round(Date.parse(`${date}T00:00:00Z`) / DAY_MS)
}

const chart = computed(() => {
  const records = body.trend?.records ?? []
  if (!records.length) {
    return null
  }
  const weights = records.map((r) => r.weightKg)
  const rawMin = Math.min(...weights)
  const rawMax = Math.max(...weights)
  const pad = Math.max(0.3, (rawMax - rawMin) * 0.15)
  const lo = rawMin - pad
  const hi = rawMax + pad
  const firstDay = dayNumber(records[0].date)
  const span = dayNumber(records[records.length - 1].date) - firstDay
  const coords = records.map((r) => ({
    key: r.date,
    x: span === 0 ? CHART_WIDTH / 2 : ((dayNumber(r.date) - firstDay) / span) * CHART_WIDTH,
    y: ((hi - r.weightKg) / (hi - lo)) * CHART_HEIGHT,
  }))
  const points: ChartPoint[] = coords.map((c) => ({
    key: c.key,
    left: `${(c.x / CHART_WIDTH) * 100}%`,
    top: `${(c.y / CHART_HEIGHT) * 100}%`,
  }))
  const segments: ChartSegment[] = coords.slice(1).map((c, i) => {
    const from = coords[i]
    const dx = c.x - from.x
    const dy = c.y - from.y
    const length = Math.sqrt(dx * dx + dy * dy)
    return {
      key: `${from.key}-${c.key}`,
      left: `${(from.x / CHART_WIDTH) * 100}%`,
      top: `${(from.y / CHART_HEIGHT) * 100}%`,
      width: `${uni.upx2px(length)}px`,
      transform: `rotate(${(Math.atan2(dy, dx) * 180) / Math.PI}deg)`,
    }
  })
  const target = body.trend?.targetWeightKg ?? null
  const targetTop =
    target !== null && target >= lo && target <= hi ? `${((hi - target) / (hi - lo)) * 100}%` : null
  return {
    points,
    segments,
    targetTop,
    maxLabel: rawMax.toFixed(1),
    // 只有一个取值时只标一次，避免上下两个相同的刻度
    minLabel: rawMin === rawMax ? '' : rawMin.toFixed(1),
    firstDate: shortDate(records[0].date),
    lastDate: shortDate(records[records.length - 1].date),
  }
})

/** 从建档到目标的完成比例，只用于画进度条；变化量与剩余量由后端给出. */
const goalProgress = computed(() => {
  const trend = body.trend
  if (!trend || trend.startWeightKg === trend.targetWeightKg) {
    return 0
  }
  const done = (trend.startWeightKg - trend.currentWeightKg) / (trend.startWeightKg - trend.targetWeightKg)
  return Math.max(0, Math.min(100, Math.round(done * 100)))
})

const recentLogs = computed<WeightRecordVo[]>(() =>
  [...(body.trend?.records ?? [])].reverse().slice(0, RECENT_LOGS),
)

function goReport(): void {
  uni.navigateTo({ url: ROUTES.bodyReport })
}

/** 加载失败（网络或服务冷启动超时）：显示重试，而不是留一片空白. */
const failed = ref(false)

onShow(() => {
  reload()
})

async function reload(): Promise<void> {
  failed.value = false
  try {
    await body.refresh()
    if (body.profile) {
      fillForm(body.profile)
    } else if (body.missingProfile) {
      tab.value = 'profile'
    }
    // 今日页点了体重格子：切到趋势并直接打开记录弹层
    if (body.weightSheetRequested) {
      body.weightSheetRequested = false
      if (body.trend) {
        tab.value = 'trend'
        openWeightSheet()
      }
    }
  } catch (error) {
    failed.value = true
    showError(error)
  }
}
</script>

<template>
  <view class="page">
    <view v-if="!body.missingProfile" class="seg top-seg">
      <view
        v-for="item in TABS"
        :key="item.value"
        class="seg-item"
        :class="{ on: tab === item.value }"
        @tap="tab = item.value"
      >
        {{ item.label }}
      </view>
    </view>
    <view v-else class="welcome">
      <text class="welcome-title">建个身体档案</text>
      <text class="welcome-desc">1 分钟填完，帮你算出每天吃多少、怎么练</text>
    </view>

    <template v-if="tab === 'trend'">
      <template v-if="body.trend && body.profile">
        <!-- 当前体重与目标进度 -->
        <view class="card hero">
          <view class="hero-top">
            <view>
              <text class="hero-k">当前体重</text>
              <view class="hero-weight">
                <text class="hero-num num">{{ body.trend.currentWeightKg }}</text>
                <text class="hero-unit">kg</text>
                <text class="hero-change" :class="body.trend.changeKg <= 0 ? 'down' : 'up'">
                  {{ signed(body.trend.changeKg) }}
                </text>
              </view>
            </view>
            <button class="btn btn-primary btn-sm hero-btn" @tap="openWeightSheet">
              <AppIcon name="plus" :size="26" color="#ffffff" :stroke="2.8" />
              <text class="btn-text">记录</text>
            </button>
          </view>
          <view class="goal">
            <view class="goal-track">
              <view class="goal-fill" :style="{ width: `${goalProgress}%` }" />
              <view class="goal-pin" :style="{ left: `${goalProgress}%` }" />
            </view>
            <view class="goal-labels">
              <text>建档 {{ body.trend.startWeightKg }}</text>
              <text class="goal-left">还差 {{ body.trend.remainingKg }} kg</text>
              <text>目标 {{ body.trend.targetWeightKg }}</text>
            </view>
          </view>
        </view>

        <!-- 趋势图 -->
        <view class="card">
          <view class="card-head">
            <text class="card-title">近 90 天</text>
            <text class="card-sub">{{ body.trend.records.length }} 次记录</text>
          </view>
          <view v-if="chart" class="chart">
            <view class="chart-axis">
              <text>{{ chart.maxLabel }}</text>
              <text>{{ chart.minLabel }}</text>
            </view>
            <view class="chart-plot">
              <view v-if="chart.targetTop" class="chart-target" :style="{ top: chart.targetTop }">
                <text class="chart-target-label">目标</text>
              </view>
              <view
                v-for="segment in chart.segments"
                :key="segment.key"
                class="chart-line"
                :style="{
                  left: segment.left,
                  top: segment.top,
                  width: segment.width,
                  transform: segment.transform,
                }"
              />
              <view
                v-for="point in chart.points"
                :key="point.key"
                class="chart-dot"
                :style="{ left: point.left, top: point.top }"
              />
            </view>
          </view>
          <view v-if="chart" class="chart-dates">
            <text>{{ chart.firstDate }}</text>
            <text>{{ chart.lastDate }}</text>
          </view>
          <view v-else class="empty">还没有记录</view>
        </view>

        <!-- 身体报告入口 -->
        <view class="card report" @tap="goReport">
          <view class="report-icon">
            <AppIcon name="report" :size="44" color="#ffffff" />
          </view>
          <view class="report-info">
            <text class="report-title">阶段身体报告</text>
            <text class="report-desc">五维评分 · 调整建议</text>
          </view>
          <AppIcon name="chevron-right" :size="32" :color="PALETTE.ink4" />
        </view>

        <!-- 代谢基线 -->
        <view v-if="body.metrics" class="tiles">
          <view class="tile">
            <text class="tile-k">BMI</text>
            <text class="tile-v num">{{ body.metrics.bmi }}</text>
            <text class="tile-s">{{ body.metrics.bmiLevelLabel }}</text>
          </view>
          <view class="tile">
            <text class="tile-k">每日消耗</text>
            <text class="tile-v num">{{ body.metrics.tdeeKcal }}</text>
            <text class="tile-s">基础代谢 {{ body.metrics.bmrKcal }}</text>
          </view>
          <view class="tile">
            <text class="tile-k">体脂率</text>
            <text class="tile-v num">{{ body.profile.bodyFatPct === null ? '—' : `${body.profile.bodyFatPct}%` }}</text>
            <text class="tile-s">理想 {{ body.metrics.idealWeightMinKg }}~{{ body.metrics.idealWeightMaxKg }}kg</text>
          </view>
          <view class="tile">
            <text class="tile-k">腰臀比</text>
            <text class="tile-v num" :class="{ warn: body.metrics.waistHipRiskHigh }">
              {{ body.metrics.waistHipRatio ?? '—' }}
            </text>
            <text class="tile-s">
              {{ body.metrics.waistHipRatio === null ? '填腰围臀围后计算' : body.metrics.waistHipRiskHigh ? '内脏脂肪偏高' : '风险较低' }}
            </text>
          </view>
        </view>

        <!-- 最近记录 -->
        <view v-if="recentLogs.length" class="section">
          <view class="section-head">
            <text class="section-title">最近记录</text>
          </view>
          <view class="card logs">
            <view v-for="log in recentLogs" :key="log.date" class="log">
              <text class="log-date">{{ shortDate(log.date) }}</text>
              <text class="log-extra">
                {{ log.bodyFatPct === null ? '' : `体脂 ${log.bodyFatPct}%` }}{{ log.waistCm === null ? '' : `  腰围 ${log.waistCm}` }}
              </text>
              <text class="log-weight"><text class="num">{{ log.weightKg }}</text> kg</text>
            </view>
          </view>
        </view>
      </template>

      <view v-else-if="body.loading">
        <view class="skeleton sk-hero" />
        <view class="skeleton sk-chart" />
      </view>
      <view v-else-if="failed" class="card empty-state">
            <view class="empty-icon">
              <AppIcon name="refresh" :size="56" :color="PALETTE.ink3" />
            </view>
            <text class="empty-title">没加载出来</text>
            <text class="empty-desc">网络不太好，点一下再试</text>
            <button class="btn btn-primary" @tap="reload">重试</button>
          </view>
    </template>

    <!-- 身体档案 -->
    <template v-else>
      <view class="card form">
        <view class="list-row">
          <text class="list-label">性别</text>
          <view class="seg seg-mini">
            <view
              v-for="option in GENDER_OPTIONS"
              :key="option.value"
              class="seg-item"
              :class="{ on: form.gender === option.value }"
              @tap="selectGender(option.value)"
            >
              {{ option.label }}
            </view>
          </view>
        </view>
        <picker :range="birthYears" :value="birthYearIndex" @change="onBirthYearChange">
          <view class="list-row">
            <text class="list-label">出生年份</text>
            <text class="list-value">{{ form.birthYear }}</text>
            <text class="list-arrow">›</text>
          </view>
        </picker>
        <view class="list-row">
          <text class="list-label">身高</text>
          <input placeholder-class="input-ph" v-model="form.heightCm" class="list-input" type="digit" placeholder="164" />
          <text class="list-unit">cm</text>
        </view>
        <view class="list-row">
          <text class="list-label">当前体重</text>
          <input placeholder-class="input-ph" v-model="form.weightKg" class="list-input" type="digit" placeholder="61.2" />
          <text class="list-unit">kg</text>
        </view>
        <view class="list-row">
          <text class="list-label">目标体重</text>
          <input placeholder-class="input-ph" v-model="form.targetWeightKg" class="list-input" type="digit" placeholder="55" />
          <text class="list-unit">kg</text>
        </view>
        <picker :range="ACTIVITY_OPTIONS" range-key="label" :value="activityIndex" @change="onActivityChange">
          <view class="list-row">
            <text class="list-label">活动水平</text>
            <text class="list-value">{{ ACTIVITY_OPTIONS[activityIndex].label }}</text>
            <text class="list-arrow">›</text>
          </view>
        </picker>
      </view>

      <view class="section-head form-head">
        <text class="section-title">体脂与围度</text>
        <text class="section-link">选填</text>
      </view>
      <view class="card form">
        <view class="list-row">
          <text class="list-label">体脂率</text>
          <input placeholder-class="input-ph" v-model="form.bodyFatPct" class="list-input" type="digit" placeholder="—" />
          <text class="list-unit">%</text>
        </view>
        <view class="list-row">
          <text class="list-label">腰围</text>
          <input placeholder-class="input-ph" v-model="form.waistCm" class="list-input" type="digit" placeholder="—" />
          <text class="list-unit">cm</text>
        </view>
        <view class="list-row">
          <text class="list-label">臀围</text>
          <input placeholder-class="input-ph" v-model="form.hipCm" class="list-input" type="digit" placeholder="—" />
          <text class="list-unit">cm</text>
        </view>
      </view>

      <view class="section-head form-head">
        <text class="section-title">身体限制</text>
        <text class="section-link">影响动作推荐</text>
      </view>
      <view class="card">
        <view class="chips">
          <view
            v-for="option in INJURY_OPTIONS"
            :key="option.value"
            class="chip"
            :class="{ on: form.injuries.includes(option.value) }"
            @tap="toggleInjury(option.value)"
          >
            {{ option.label }}
          </view>
        </view>
        <view v-if="form.injuries.length" class="note note-amber injury-note">
          <AppIcon name="info" :size="30" :color="PALETTE.amber" />
          <text v-if="injuriesChanged">保存后会替换相关训练动作，并给出安全提示</text>
          <text v-else>{{ body.profile?.injuryNotice }}</text>
        </view>
      </view>

      <button class="btn btn-primary btn-block submit" :disabled="saving" @tap="submit">
        {{ saving ? '保存中…' : body.missingProfile ? '完成建档' : '保存' }}
      </button>
      <text v-if="!body.missingProfile" class="hint center-hint">改了体重、体脂或腰围，会同时记为今天的记录</text>
    </template>

    <BottomSheet v-if="weightSheet && body.trend" title="记录体重" @close="weightSheet = false">
      <view class="weigh">
        <input placeholder-class="input-ph" v-model="weightForm.weightKg" class="weigh-input num" type="digit" placeholder="0.0" :focus="weightSheet" />
        <text class="weigh-unit">kg</text>
      </view>
      <view class="card-flat">
        <picker
          mode="date"
          :value="weightForm.date"
          :start="body.trend.earliestRecordDate"
          :end="body.trend.today"
          @change="onWeightDateChange"
        >
          <view class="list-row">
            <text class="list-label">日期</text>
            <text class="list-value">{{ weightForm.date === body.trend.today ? '今天' : weightForm.date }}</text>
            <text class="list-arrow">›</text>
          </view>
        </picker>
        <view class="list-row">
          <text class="list-label">体脂率 <text class="optional">选填</text></text>
          <input placeholder-class="input-ph" v-model="weightForm.bodyFatPct" class="list-input" type="digit" placeholder="—" />
          <text class="list-unit">%</text>
        </view>
        <view class="list-row">
          <text class="list-label">腰围 <text class="optional">选填</text></text>
          <input placeholder-class="input-ph" v-model="weightForm.waistCm" class="list-input" type="digit" placeholder="—" />
          <text class="list-unit">cm</text>
        </view>
      </view>
      <button class="btn btn-primary btn-block weigh-btn" :disabled="saving" @tap="submitWeight">
        {{ saving ? '保存中…' : '保存' }}
      </button>
      <text class="hint center-hint">可补记最近 60 天，同一天再记会覆盖</text>
    </BottomSheet>
  </view>
</template>

<style scoped>
.top-seg {
  margin-bottom: 28rpx;
}

.welcome {
  margin: 16rpx 4rpx 32rpx;
}

.welcome-title {
  display: block;
  font-size: 48rpx;
  font-weight: 800;
}

.welcome-desc {
  display: block;
  margin-top: 8rpx;
  font-size: 26rpx;
  color: var(--ink-3);
}

/* 当前体重 */
.hero {
  padding: 36rpx 32rpx 32rpx;
}

.hero-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.hero-k {
  font-size: 24rpx;
  color: var(--ink-3);
}

.hero-weight {
  display: flex;
  align-items: baseline;
  margin-top: 4rpx;
}

.hero-num {
  font-size: 88rpx;
  line-height: 1.05;
}

.hero-unit {
  margin-left: 8rpx;
  font-size: 28rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.hero-change {
  margin-left: 16rpx;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  font-size: 23rpx;
  font-weight: 700;
}

.hero-change.down {
  background: var(--brand-soft);
  color: var(--brand-dark);
}

.hero-change.up {
  background: var(--amber-soft);
  color: var(--amber);
}

.hero-btn {
  margin-top: 8rpx;
}

.btn-text {
  margin-left: 8rpx;
}

.goal {
  margin-top: 36rpx;
}

.goal-track {
  position: relative;
  height: 16rpx;
  border-radius: 16rpx;
  background: var(--bg-muted);
}

.goal-fill {
  height: 100%;
  border-radius: 16rpx;
  background: var(--brand-grad);
}

.goal-pin {
  position: absolute;
  top: 50%;
  width: 32rpx;
  height: 32rpx;
  margin: -16rpx 0 0 -16rpx;
  border: 6rpx solid #ffffff;
  border-radius: 50%;
  background: var(--brand);
  box-shadow: 0 4rpx 12rpx rgba(13, 148, 136, 0.35);
  box-sizing: border-box;
}

.goal-labels {
  display: flex;
  justify-content: space-between;
  margin-top: 16rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.goal-left {
  font-weight: 700;
  color: var(--brand-dark);
}

/* 趋势图 */
.card-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.card-sub {
  font-size: 22rpx;
  color: var(--ink-3);
}

.chart {
  display: flex;
  height: 240rpx;
}

.chart-axis {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  width: 64rpx;
  font-size: 20rpx;
  color: var(--ink-3);
}

.chart-plot {
  position: relative;
  width: 540rpx;
  height: 240rpx;
  border-bottom: 1px solid var(--line);
}

.chart-target {
  position: absolute;
  left: 0;
  right: 0;
  border-top: 2rpx dashed var(--brand-border);
}

.chart-target-label {
  position: absolute;
  right: 0;
  top: -32rpx;
  font-size: 19rpx;
  color: var(--brand);
}

.chart-line {
  position: absolute;
  height: 5rpx;
  margin-top: -2rpx;
  border-radius: 5rpx;
  background: var(--brand);
  transform-origin: 0 50%;
}

.chart-dot {
  position: absolute;
  width: 16rpx;
  height: 16rpx;
  margin-left: -8rpx;
  margin-top: -8rpx;
  border-radius: 50%;
  background: var(--bg-card);
  border: 4rpx solid var(--brand);
  box-sizing: border-box;
}

.chart-dates {
  display: flex;
  justify-content: space-between;
  margin-left: 64rpx;
  margin-top: 8rpx;
  font-size: 20rpx;
  color: var(--ink-3);
}

/* 报告入口 */
.report {
  display: flex;
  align-items: center;
  gap: 24rpx;
}

.report-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 88rpx;
  height: 88rpx;
  border-radius: 28rpx;
  background: var(--brand-grad);
}

.report-info {
  flex: 1;
}

.report-title {
  display: block;
  font-size: 30rpx;
  font-weight: 700;
}

.report-desc {
  display: block;
  margin-top: 2rpx;
  font-size: 23rpx;
  color: var(--ink-3);
}

/* 代谢基线 */
.tiles {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20rpx;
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

.tile-v {
  margin-top: 6rpx;
  font-size: 44rpx;
  color: var(--ink-1);
}

.tile-v.warn {
  color: var(--amber);
}

.tile-s {
  margin-top: 4rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 21rpx;
  color: var(--ink-3);
}

/* 最近记录 */
.logs {
  padding: 8rpx 32rpx;
}

.log {
  display: flex;
  align-items: center;
  height: 88rpx;
  border-bottom: 1px solid var(--line);
}

.log:last-child {
  border-bottom: none;
}

.log-date {
  width: 120rpx;
  font-size: 26rpx;
  color: var(--ink-2);
}

.log-extra {
  flex: 1;
  font-size: 22rpx;
  color: var(--ink-3);
}

.log-weight {
  font-size: 22rpx;
  color: var(--ink-3);
}

.log-weight .num {
  font-size: 32rpx;
  color: var(--ink-1);
}

/* 档案表单 */
.form {
  padding: 4rpx 32rpx;
}

.form-head {
  margin-top: 40rpx;
}

.seg-mini {
  width: 200rpx;
  padding: 4rpx;
}

.seg-mini .seg-item {
  height: 56rpx;
  font-size: 25rpx;
}

.list-value {
  max-width: 400rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.list-unit {
  width: 48rpx;
}

.injury-note {
  margin-top: 24rpx;
}

.submit {
  margin-top: 40rpx;
}

.center-hint {
  text-align: center;
}

/* 记录体重弹层 */
.weigh {
  display: flex;
  align-items: baseline;
  justify-content: center;
  padding: 24rpx 0 32rpx;
}

.weigh-input {
  width: 240rpx;
  height: 120rpx;
  background: transparent;
  text-align: center;
  font-size: 96rpx;
  color: var(--ink-1);
}

.weigh-unit {
  font-size: 32rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.card-flat {
  padding: 0 28rpx;
  border-radius: var(--r-lg);
  background: var(--bg-subtle);
}

.optional {
  margin-left: 8rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.weigh-btn {
  margin-top: 32rpx;
}

/* 加载骨架 */
.sk-hero {
  height: 300rpx;
  margin-bottom: 24rpx;
}

.sk-chart {
  height: 360rpx;
}
</style>
