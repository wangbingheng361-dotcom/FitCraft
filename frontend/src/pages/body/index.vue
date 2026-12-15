<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import type { ActivityLevel, BodyProfileVo, Gender, Injury, SaveBodyProfileCmd } from '@/api/types'
import { ACTIVITY_OPTIONS, GENDER_OPTIONS, INJURY_OPTIONS } from '@/constants/labels'
import { useBodyStore } from '@/stores/body'
import { showError } from '@/utils/feedback'

/** 出生年份可选范围与后端年龄校验（14–80 岁）一致；越界由后端兜底校验. */
const MIN_AGE = 14
const MAX_AGE = 80
const DEFAULT_BIRTH_YEAR = 1995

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

const body = useBodyStore()
const saving = ref(false)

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

const genderIndex = computed(() => GENDER_OPTIONS.findIndex((o) => o.value === form.gender))
const activityIndex = computed(() =>
  ACTIVITY_OPTIONS.findIndex((o) => o.value === form.activityLevel),
)
const birthYearIndex = computed(() => birthYears.indexOf(form.birthYear))

function text(value: number | null): string {
  return value === null ? '' : String(value)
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

function optionalNumber(value: string): number | null {
  return value.trim() === '' ? null : Number(value)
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
  if (numbers.some((value) => value.trim() !== '' && Number.isNaN(Number(value)))) {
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
    await body.save(cmd)
    uni.showToast({ title: '已保存', icon: 'success' })
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

onShow(async () => {
  try {
    await body.refresh()
    if (body.profile) {
      fillForm(body.profile)
    }
  } catch (error) {
    showError(error)
  }
})
</script>

<template>
  <view class="page">
    <view v-if="body.profile" class="card summary">
      <view class="summary-item">
        <text class="summary-label">建档体重</text>
        <text class="summary-value">{{ body.profile.startWeightKg }} kg</text>
      </view>
      <view class="summary-item">
        <text class="summary-label">当前体重</text>
        <text class="summary-value">{{ body.profile.weightKg }} kg</text>
      </view>
      <view class="summary-item">
        <text class="summary-label">目标体重</text>
        <text class="summary-value">{{ body.profile.targetWeightKg }} kg</text>
      </view>
    </view>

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
    </view>

    <button class="btn btn-primary btn-block submit" :disabled="saving" @tap="submit">
      {{ saving ? '保存中…' : '保存档案' }}
    </button>
  </view>
</template>

<style scoped>
.summary {
  display: flex;
  justify-content: space-between;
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
</style>
