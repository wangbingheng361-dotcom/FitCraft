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
import { ACTIVITY_OPTIONS, GENDER_OPTIONS, INJURY_OPTIONS } from '@/constants/labels'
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
  { value: 'trend', label: '趋势与报告' },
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

const genderIndex = computed(() => GENDER_OPTIONS.findIndex((o) => o.value === form.gender))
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

function onGenderChange(e: PickerChange): void {
  form.gender = GENDER_OPTIONS[Number(e.detail.value)].value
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

const recentLogs = computed<WeightRecordVo[]>(() =>
  [...(body.trend?.records ?? [])].reverse().slice(0, RECENT_LOGS),
)

function goReport(): void {
  uni.navigateTo({ url: ROUTES.bodyReport })
}

onShow(async () => {
  try {
    await body.refresh()
    if (body.profile) {
      fillForm(body.profile)
    } else if (body.missingProfile) {
      tab.value = 'profile'
    }
  } catch (error) {
    showError(error)
  }
})
</script>

<template>
  <view class="page">
    <view class="seg">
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

    <template v-if="tab === 'trend'">
      <view v-if="body.missingProfile" class="card">
        <text class="card-title">先完善身体档案</text>
        <text class="card-desc">建档后可以记录体重、查看趋势与阶段身体报告。</text>
        <button class="btn btn-primary btn-block gap-top" @tap="tab = 'profile'">去建档</button>
      </view>

      <template v-else-if="body.trend && body.profile">
        <view class="card report-entry" @tap="goReport">
          <view>
            <text class="card-title">阶段身体报告</text>
            <text class="card-desc">本周饮食、蛋白、训练、睡眠饮水与体态趋势五维评分，附调整建议</text>
          </view>
          <text class="entry-arrow">›</text>
        </view>

        <view class="card">
          <view class="card-head">
            <text class="card-title">体重趋势</text>
            <button class="btn btn-soft btn-mini" @tap="openWeightSheet">记录</button>
          </view>
          <view class="summary">
            <view class="summary-item">
              <text class="summary-label">建档</text>
              <text class="summary-value">{{ body.trend.startWeightKg }} kg</text>
            </view>
            <view class="summary-item">
              <text class="summary-label">当前</text>
              <text class="summary-value">{{ body.trend.currentWeightKg }} kg</text>
              <text class="summary-sub" :class="body.trend.changeKg <= 0 ? 'down' : 'up'">
                {{ signed(body.trend.changeKg) }} kg
              </text>
            </view>
            <view class="summary-item">
              <text class="summary-label">目标</text>
              <text class="summary-value">{{ body.trend.targetWeightKg }} kg</text>
              <text class="summary-sub">还差 {{ body.trend.remainingKg }} kg</text>
            </view>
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
          <text class="chart-hint">最近 90 天 · 同一天再次记录会覆盖当天的数据</text>
        </view>

        <view v-if="body.metrics" class="card">
          <text class="card-title">体成分与代谢基线</text>
          <view class="tiles">
            <view class="tile">
              <text class="tile-k">BMI</text>
              <text class="tile-v">{{ body.metrics.bmi }}</text>
              <text class="tile-s">{{ body.metrics.bmiLevelLabel }}</text>
            </view>
            <view class="tile">
              <text class="tile-k">BMR / TDEE</text>
              <text class="tile-v">{{ body.metrics.bmrKcal }} / {{ body.metrics.tdeeKcal }}</text>
              <text class="tile-s">安全下限 {{ body.metrics.safeMinKcal }} kcal</text>
            </view>
            <view class="tile">
              <text class="tile-k">体脂率</text>
              <text class="tile-v">{{ body.profile.bodyFatPct ?? '—' }}{{ body.profile.bodyFatPct === null ? '' : '%' }}</text>
              <text class="tile-s">理想体重 {{ body.metrics.idealWeightMinKg }}~{{ body.metrics.idealWeightMaxKg }} kg</text>
            </view>
            <view class="tile">
              <text class="tile-k">腰臀比</text>
              <text class="tile-v">{{ body.metrics.waistHipRatio ?? '—' }}</text>
              <text class="tile-s">
                {{ body.metrics.waistHipRatio === null ? '填写腰围、臀围后计算' : body.metrics.waistHipRiskHigh ? '内脏脂肪风险偏高' : '内脏脂肪风险较低' }}
              </text>
            </view>
          </view>
        </view>

        <view class="card">
          <text class="card-title">近期测量日志</text>
          <view v-for="log in recentLogs" :key="log.date" class="log-row">
            <text class="log-date">{{ log.date }}</text>
            <text class="log-weight">{{ log.weightKg }} kg</text>
            <text class="log-extra">
              {{ log.bodyFatPct === null ? '' : `体脂 ${log.bodyFatPct}%` }}
              {{ log.waistCm === null ? '' : ` 腰围 ${log.waistCm}cm` }}
            </text>
          </view>
          <view v-if="!recentLogs.length" class="empty">还没有记录</view>
        </view>
      </template>

      <view v-else-if="body.loading" class="empty">加载中…</view>
    </template>

    <template v-else>
      <view class="sec-bar">基础信息</view>
      <view class="card form">
        <picker :range="GENDER_OPTIONS" range-key="label" :value="genderIndex" @change="onGenderChange">
          <view class="row">
            <text class="row-label">性别</text>
            <text class="row-value">{{ GENDER_OPTIONS[genderIndex].label }}</text>
          </view>
        </picker>
        <picker :range="birthYears" :value="birthYearIndex" @change="onBirthYearChange">
          <view class="row">
            <text class="row-label">出生年份</text>
            <text class="row-value">{{ form.birthYear }}</text>
          </view>
        </picker>
        <view class="row">
          <text class="row-label">身高 (cm)</text>
          <input v-model="form.heightCm" class="row-input" type="digit" placeholder="如 164" />
        </view>
        <view class="row">
          <text class="row-label">当前体重 (kg)</text>
          <input v-model="form.weightKg" class="row-input" type="digit" placeholder="如 61.2" />
        </view>
        <view class="row">
          <text class="row-label">目标体重 (kg)</text>
          <input v-model="form.targetWeightKg" class="row-input" type="digit" placeholder="如 55" />
        </view>
        <picker
          :range="ACTIVITY_OPTIONS"
          range-key="label"
          :value="activityIndex"
          @change="onActivityChange"
        >
          <view class="row">
            <text class="row-label">活动水平</text>
            <text class="row-value">{{ ACTIVITY_OPTIONS[activityIndex].label }}</text>
          </view>
        </picker>
      </view>
      <text class="form-hint">改了当前体重、体脂率或腰围，保存时会同时记为今天的体重记录；补记往日请到「趋势与报告」。</text>

      <view class="sec-bar">选填：体脂与围度</view>
      <view class="card form">
        <view class="row">
          <text class="row-label">体脂率 (%)</text>
          <input v-model="form.bodyFatPct" class="row-input" type="digit" placeholder="选填" />
        </view>
        <view class="row">
          <text class="row-label">腰围 (cm)</text>
          <input v-model="form.waistCm" class="row-input" type="digit" placeholder="选填" />
        </view>
        <view class="row">
          <text class="row-label">臀围 (cm)</text>
          <input v-model="form.hipCm" class="row-input" type="digit" placeholder="选填" />
        </view>
      </view>

      <view class="sec-bar">身体限制（影响动作推荐）</view>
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
        <view v-if="form.injuries.length" class="injury-notice">
          <template v-if="injuriesChanged">保存后，系统会按通用健身安全做法替换相关训练动作，并给出安全提示。</template>
          <template v-else>{{ body.profile?.injuryNotice }}</template>
        </view>
      </view>

      <button class="btn btn-primary btn-block submit" :disabled="saving" @tap="submit">
        {{ saving ? '保存中…' : '保存档案' }}
      </button>
    </template>

    <view v-if="weightSheet && body.trend" class="mask" @tap="weightSheet = false">
      <view class="sheet" @tap.stop>
        <view class="sheet-head">
          <text class="card-title">记录身体数据</text>
          <text class="sheet-close" @tap="weightSheet = false">关闭</text>
        </view>
        <view class="form">
          <picker
            mode="date"
            :value="weightForm.date"
            :start="body.trend.earliestRecordDate"
            :end="body.trend.today"
            @change="onWeightDateChange"
          >
            <view class="row">
              <text class="row-label">日期</text>
              <text class="row-value">{{ weightForm.date === body.trend.today ? '今天' : weightForm.date }}</text>
            </view>
          </picker>
          <view class="row">
            <text class="row-label">体重 (kg)</text>
            <input v-model="weightForm.weightKg" class="row-input" type="digit" placeholder="必填" />
          </view>
          <view class="row">
            <text class="row-label">体脂率 (%)</text>
            <input v-model="weightForm.bodyFatPct" class="row-input" type="digit" placeholder="选填" />
          </view>
          <view class="row">
            <text class="row-label">腰围 (cm)</text>
            <input v-model="weightForm.waistCm" class="row-input" type="digit" placeholder="选填" />
          </view>
        </view>
        <text class="sheet-hint">可补记最近 60 天；记录今天或最新一天时会同步更新档案的当前体重。</text>
        <button class="btn btn-primary btn-block gap-top" :disabled="saving" @tap="submitWeight">
          {{ saving ? '保存中…' : '保存记录' }}
        </button>
      </view>
    </view>
  </view>
</template>

<style scoped>
.seg {
  display: flex;
  padding: 6rpx;
  margin-bottom: 24rpx;
  border-radius: var(--r-lg);
  background: var(--bg-subtle);
}

.seg-item {
  flex: 1;
  padding: 16rpx 0;
  text-align: center;
  border-radius: var(--r-md);
  font-size: 26rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.seg-item.on {
  background: var(--bg-card);
  color: var(--brand-dark);
}

.gap-top {
  margin-top: 24rpx;
}

.report-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--brand-soft);
  border-color: var(--brand-border);
}

.report-entry .card-desc {
  display: block;
  margin-top: 6rpx;
}

.entry-arrow {
  margin-left: 16rpx;
  font-size: 40rpx;
  color: var(--brand-dark);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.btn-mini {
  margin: 0;
  padding: 0 28rpx;
  height: 56rpx;
  line-height: 56rpx;
  font-size: 24rpx;
}

.summary {
  display: flex;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.summary-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
}

.summary-label {
  font-size: 22rpx;
  color: var(--ink-3);
}

.summary-value {
  margin-top: 6rpx;
  font-size: 30rpx;
  font-weight: 700;
}

.summary-sub {
  margin-top: 4rpx;
  font-size: 21rpx;
  color: var(--ink-3);
}

.summary-sub.down {
  color: var(--brand-dark);
}

.summary-sub.up {
  color: var(--blue);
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
  border-left: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.chart-target {
  position: absolute;
  left: 0;
  right: 0;
  border-top: 1px dashed var(--amber);
}

.chart-target-label {
  position: absolute;
  right: 0;
  top: -30rpx;
  font-size: 19rpx;
  color: var(--amber);
}

.chart-line {
  position: absolute;
  height: 4rpx;
  margin-top: -2rpx;
  background: var(--brand);
  transform-origin: 0 50%;
}

.chart-dot {
  position: absolute;
  width: 14rpx;
  height: 14rpx;
  margin-left: -7rpx;
  margin-top: -7rpx;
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

.chart-hint {
  display: block;
  margin-top: 12rpx;
  font-size: 21rpx;
  color: var(--ink-3);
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

.tile-s {
  margin-top: 4rpx;
  font-size: 20rpx;
  color: var(--ink-2);
}

.log-row {
  display: flex;
  align-items: center;
  padding: 18rpx 0;
  border-top: 1px solid var(--line);
  font-size: 24rpx;
}

.log-row:first-of-type {
  margin-top: 12rpx;
}

.log-date {
  width: 190rpx;
  color: var(--ink-2);
}

.log-weight {
  width: 140rpx;
  font-weight: 700;
}

.log-extra {
  flex: 1;
  text-align: right;
  font-size: 22rpx;
  color: var(--ink-3);
}

.form-hint {
  display: block;
  margin: -8rpx 8rpx 8rpx;
  font-size: 21rpx;
  line-height: 1.5;
  color: var(--ink-3);
}

.injury-notice {
  margin-top: 20rpx;
  padding: 18rpx 20rpx;
  border-radius: var(--r-md);
  background: var(--amber-soft);
  font-size: 23rpx;
  line-height: 1.6;
  color: var(--amber);
}

.form {
  padding-top: 6rpx;
  padding-bottom: 6rpx;
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 92rpx;
  border-top: 1px solid var(--line);
}

.form > .row:first-child,
.form > picker:first-child .row {
  border-top: none;
}

.row-label {
  font-size: 27rpx;
  color: var(--ink-2);
}

.row-value {
  font-size: 27rpx;
  font-weight: 600;
}

.row-input {
  flex: 1;
  margin-left: 24rpx;
  text-align: right;
  font-size: 27rpx;
  font-weight: 600;
}

.submit {
  margin-top: 32rpx;
}

.mask {
  position: fixed;
  left: 0;
  right: 0;
  top: var(--window-top, 0px);
  bottom: var(--window-bottom, 0px);
  z-index: 100;
  background: rgba(15, 23, 42, 0.45);
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
}

.sheet {
  background: var(--bg-card);
  border-radius: var(--r-xl) var(--r-xl) 0 0;
  padding: 28rpx 32rpx 40rpx;
}

.sheet-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8rpx;
}

.sheet-close {
  font-size: 24rpx;
  color: var(--ink-3);
}

.sheet-hint {
  display: block;
  margin-top: 12rpx;
  font-size: 22rpx;
  line-height: 1.5;
  color: var(--ink-3);
}
</style>
