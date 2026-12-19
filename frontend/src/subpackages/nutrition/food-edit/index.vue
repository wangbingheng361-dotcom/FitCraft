<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { createCustomFood, deleteCustomFood, listFoods, reviseCustomFood } from '@/api/food'
import type { EnergyUnit, FoodVo, GlycemicIndex, SaveCustomFoodCmd, SwapGroup } from '@/api/types'
import AppIcon from '@/components/AppIcon.vue'
import { CUSTOM_SWAP_GROUP_OPTIONS, GLYCEMIC_OPTIONS } from '@/constants/labels'
import { PALETTE } from '@/constants/palette'
import { showError } from '@/utils/feedback'

/**
 * 新建或修改自定义食材：按包装营养成分表填写每 100g 的数值，只有自己可见。
 * 页面只做必填与数字格式检查，取值范围、千焦换算都以后端领域层为准。
 * 修改会保存为新版本（新编码），已记录的餐单保持原来的数据。
 * 选项用标签平铺，热量与四项营养做成大号输入，说明文字只保留一行。
 */

interface FoodForm {
  name: string
  swapGroup: SwapGroup
  energy: string
  energyUnit: EnergyUnit
  proteinG: string
  carbsG: string
  fatG: string
  fiberG: string
  sodiumMg: string
  glycemicIndex: GlycemicIndex
  defaultGrams: string
  portionUnit: string
  portionUnitGrams: string
}

const ENERGY_UNITS: { value: EnergyUnit; label: string }[] = [
  { value: 'KCAL', label: 'kcal' },
  { value: 'KJ', label: 'kJ' },
]

interface ShortOption<T> {
  value: T
  label: string
  hint: string
}

/** 选项文案“名称（举例）”拆成标签名和举例，标签只显示名称. */
function splitLabel<T>(options: { value: T; label: string }[]): ShortOption<T>[] {
  return options.map((option) => {
    const [label, rest] = option.label.split('（')
    return { value: option.value, label, hint: rest ? rest.replace('）', '') : '' }
  })
}

const GROUP_CHIPS = splitLabel(CUSTOM_SWAP_GROUP_OPTIONS)
const GLYCEMIC_SEGS = splitLabel(GLYCEMIC_OPTIONS)

type MacroField = 'proteinG' | 'carbsG' | 'fatG' | 'fiberG'

const MACRO_FIELDS: { field: MacroField; label: string; color: string; placeholder: string }[] = [
  { field: 'proteinG', label: '蛋白质', color: PALETTE.protein, placeholder: '0' },
  { field: 'carbsG', label: '碳水', color: PALETTE.carbs, placeholder: '0' },
  { field: 'fatG', label: '脂肪', color: PALETTE.fat, placeholder: '0' },
  { field: 'fiberG', label: '膳食纤维', color: PALETTE.fiber, placeholder: '选填' },
]

const editingCode = ref<string | null>(null)
const saving = ref(false)

const form = reactive<FoodForm>({
  name: '',
  swapGroup: 'STAPLE',
  energy: '',
  energyUnit: 'KCAL',
  proteinG: '',
  carbsG: '',
  fatG: '',
  fiberG: '',
  sodiumMg: '',
  glycemicIndex: 'MID',
  defaultGrams: '100',
  portionUnit: '',
  portionUnitGrams: '',
})

const groupHint = computed(() => GROUP_CHIPS.find((chip) => chip.value === form.swapGroup)?.hint ?? '')
const glycemicHint = computed(
  () => GLYCEMIC_SEGS.find((seg) => seg.value === form.glycemicIndex)?.hint ?? '',
)

onLoad(async (query) => {
  const code = typeof query?.code === 'string' ? query.code : ''
  if (!code) {
    return
  }
  editingCode.value = code
  uni.setNavigationBarTitle({ title: '修改食材' })
  try {
    const food = (await listFoods()).find((item) => item.code === code && item.custom)
    if (!food) {
      uni.showToast({ title: '食材不存在或已删除', icon: 'none' })
      setTimeout(() => uni.navigateBack(), 800)
      return
    }
    fillForm(food)
  } catch (error) {
    showError(error)
  }
})

function fillForm(food: FoodVo): void {
  form.name = food.name
  form.swapGroup = food.swapGroup
  form.energy = String(food.per100g.energyKcal)
  form.energyUnit = 'KCAL'
  form.proteinG = String(food.per100g.proteinG)
  form.carbsG = String(food.per100g.carbsG)
  form.fatG = String(food.per100g.fatG)
  form.fiberG = String(food.per100g.fiberG)
  form.sodiumMg = String(food.per100g.sodiumMg)
  form.glycemicIndex = food.glycemicIndex ?? 'MID'
  form.defaultGrams = String(food.defaultGrams)
  form.portionUnit = food.portionUnit.name
  form.portionUnitGrams = String(food.portionUnit.grams)
}

function selectGroup(group: SwapGroup): void {
  form.swapGroup = group
}

function selectGlycemic(level: GlycemicIndex): void {
  form.glycemicIndex = level
}

function selectEnergyUnit(unit: EnergyUnit): void {
  form.energyUnit = unit
}

/** 只做必填与数字格式检查；取值范围以后端领域校验为准，避免两端规则漂移. */
function buildCmd(): SaveCustomFoodCmd | null {
  const required: [string, string][] = [
    [form.name, '名称'],
    [form.energy, '热量'],
    [form.proteinG, '蛋白质'],
    [form.carbsG, '碳水'],
    [form.fatG, '脂肪'],
    [form.sodiumMg, '钠'],
    [form.defaultGrams, '推荐单份'],
  ]
  const missing = required.find(([value]) => value.trim() === '')
  if (missing) {
    uni.showToast({ title: `请填写${missing[1]}`, icon: 'none' })
    return null
  }
  const decimals = [
    form.energy,
    form.proteinG,
    form.carbsG,
    form.fatG,
    form.fiberG,
    form.portionUnitGrams,
  ]
  if (decimals.some((value) => value.trim() !== '' && Number.isNaN(Number(value)))) {
    uni.showToast({ title: '请输入有效数字', icon: 'none' })
    return null
  }
  if (![form.sodiumMg, form.defaultGrams].every((value) => Number.isInteger(Number(value)))) {
    uni.showToast({ title: '钠和推荐单份请填整数', icon: 'none' })
    return null
  }
  return {
    name: form.name.trim(),
    swapGroup: form.swapGroup,
    energy: Number(form.energy),
    energyUnit: form.energyUnit,
    proteinG: Number(form.proteinG),
    carbsG: Number(form.carbsG),
    fatG: Number(form.fatG),
    fiberG: form.fiberG.trim() === '' ? null : Number(form.fiberG),
    sodiumMg: Number(form.sodiumMg),
    glycemicIndex: form.glycemicIndex,
    defaultGrams: Number(form.defaultGrams),
    portionUnit: form.portionUnit.trim() === '' ? null : form.portionUnit.trim(),
    portionUnitGrams: form.portionUnitGrams.trim() === '' ? null : Number(form.portionUnitGrams),
  }
}

async function submit(): Promise<void> {
  const cmd = buildCmd()
  if (!cmd || saving.value) {
    return
  }
  saving.value = true
  try {
    const code = editingCode.value
    const saved = code ? await reviseCustomFood(code, cmd) : await createCustomFood(cmd)
    uni.showToast({ title: `已保存 ${saved.name}`, icon: 'none' })
    setTimeout(() => uni.navigateBack(), 600)
  } catch (error) {
    showError(error)
    saving.value = false
  }
}

function confirmDelete(): void {
  const code = editingCode.value
  if (!code || saving.value) {
    return
  }
  uni.showModal({
    title: `删除「${form.name}」？`,
    content: '删除后不再出现在食材列表里，已记录的餐单不受影响。',
    confirmText: '删除',
    confirmColor: '#DC2626',
    success: async (res) => {
      if (!res.confirm) {
        return
      }
      saving.value = true
      try {
        await deleteCustomFood(code)
        uni.showToast({ title: '已删除', icon: 'none' })
        setTimeout(() => uni.navigateBack(), 600)
      } catch (error) {
        showError(error)
        saving.value = false
      }
    },
  })
}
</script>

<template>
  <view class="page">
    <!-- 名称与分组 -->
    <view class="card">
      <input placeholder-class="input-ph" v-model="form.name" class="name-input" maxlength="16" placeholder="食材名称，如 燕麦能量棒" />
      <text class="field-label">分组</text>
      <view class="chips">
        <view
          v-for="chip in GROUP_CHIPS"
          :key="chip.value"
          class="chip"
          :class="{ on: form.swapGroup === chip.value }"
          @tap="selectGroup(chip.value)"
        >
          {{ chip.label }}
        </view>
      </view>
      <text v-if="groupHint" class="hint">如 {{ groupHint }}</text>
    </view>

    <!-- 每 100g 营养 -->
    <view class="section-head">
      <text class="section-title">每 100g 营养</text>
      <text class="section-link">照包装营养成分表填</text>
    </view>
    <view class="card energy">
      <text class="energy-k">热量</text>
      <view class="energy-row">
        <input placeholder-class="input-ph" v-model="form.energy" class="energy-input num" type="digit" placeholder="0" />
        <view class="seg seg-mini">
          <view
            v-for="unit in ENERGY_UNITS"
            :key="unit.value"
            class="seg-item"
            :class="{ on: form.energyUnit === unit.value }"
            @tap="selectEnergyUnit(unit.value)"
          >
            {{ unit.label }}
          </view>
        </view>
      </view>
    </view>

    <view class="macros">
      <view v-for="macro in MACRO_FIELDS" :key="macro.field" class="macro">
        <view class="macro-head">
          <view class="macro-dot" :style="{ background: macro.color }" />
          <text class="macro-k">{{ macro.label }}</text>
        </view>
        <view class="macro-row">
          <input placeholder-class="input-ph" v-model="form[macro.field]" class="macro-input num" type="digit" :placeholder="macro.placeholder" />
          <text class="macro-u">g</text>
        </view>
      </view>
    </view>

    <view class="card form">
      <view class="list-row">
        <text class="list-label">钠</text>
        <input placeholder-class="input-ph" v-model="form.sodiumMg" class="list-input" type="number" placeholder="0" />
        <text class="list-unit">mg</text>
      </view>
      <view class="gi">
        <view class="gi-head">
          <text class="list-label">升糖速度</text>
          <view class="seg seg-gi">
            <view
              v-for="seg in GLYCEMIC_SEGS"
              :key="seg.value"
              class="seg-item"
              :class="{ on: form.glycemicIndex === seg.value }"
              @tap="selectGlycemic(seg.value)"
            >
              {{ seg.label }}
            </view>
          </view>
        </view>
        <text class="hint gi-hint">{{ glycemicHint }}</text>
      </view>
    </view>

    <!-- 份量 -->
    <view class="section-head">
      <text class="section-title">份量</text>
      <text class="section-link">选填单位，记录时可按个数算</text>
    </view>
    <view class="card form">
      <view class="list-row">
        <text class="list-label">推荐单份</text>
        <input placeholder-class="input-ph" v-model="form.defaultGrams" class="list-input" type="number" placeholder="100" />
        <text class="list-unit">g</text>
      </view>
      <view class="list-row">
        <text class="list-label">份量单位</text>
        <input placeholder-class="input-ph" v-model="form.portionUnit" class="list-input" maxlength="4" placeholder="如 根、包" />
        <text class="list-unit" />
      </view>
      <view class="list-row">
        <text class="list-label">每{{ form.portionUnit.trim() || '份' }}重</text>
        <input placeholder-class="input-ph" v-model="form.portionUnitGrams" class="list-input" type="digit" placeholder="同推荐单份" />
        <text class="list-unit">g</text>
      </view>
    </view>

    <button class="btn btn-primary btn-block submit" :disabled="saving" @tap="submit">
      {{ editingCode ? '保存修改' : '添加到我的食材' }}
    </button>
    <view class="foot">
      <AppIcon name="shield" :size="26" :color="PALETTE.ink3" />
      <text class="foot-text">{{ editingCode ? '修改不影响已记录的餐单' : '只有你自己能看到' }}</text>
    </view>
    <text v-if="editingCode" class="delete" @tap="confirmDelete">删除这份食材</text>
  </view>
</template>

<style scoped>
.name-input {
  height: 88rpx;
  margin-bottom: 24rpx;
  padding-bottom: 12rpx;
  border-bottom: 1px solid var(--line);
  background: transparent;
  font-size: 36rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.field-label {
  display: block;
  margin-bottom: 16rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: var(--ink-3);
}

.hint {
  margin-top: 16rpx;
}

/* 热量 */
.energy-k {
  font-size: 24rpx;
  color: var(--ink-3);
}

.energy-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 4rpx;
}

.energy-input {
  flex: 1;
  height: 96rpx;
  background: transparent;
  font-size: 72rpx;
  color: var(--ink-1);
}

.seg-mini {
  width: 200rpx;
  padding: 4rpx;
}

.seg-mini .seg-item {
  height: 56rpx;
  font-size: 25rpx;
}

/* 四项营养 */
.macros {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20rpx;
  margin-bottom: 24rpx;
}

.macro {
  padding: 24rpx 28rpx;
  border-radius: var(--r-xl);
  background: var(--bg-card);
  box-shadow: var(--shadow-card);
}

.macro-head {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.macro-dot {
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
}

.macro-k {
  font-size: 24rpx;
  color: var(--ink-3);
}

.macro-row {
  display: flex;
  align-items: baseline;
  margin-top: 4rpx;
}

.macro-input {
  flex: 1;
  height: 72rpx;
  background: transparent;
  font-size: 44rpx;
  color: var(--ink-1);
}

.macro-u {
  font-size: 24rpx;
  color: var(--ink-3);
}

/* 列表表单 */
.form {
  padding: 4rpx 32rpx;
}

.list-unit {
  width: 48rpx;
}

.gi {
  padding: 24rpx 0;
  border-top: 1px solid var(--line);
}

.gi-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.seg-gi {
  width: 300rpx;
  padding: 4rpx;
}

.seg-gi .seg-item {
  height: 56rpx;
  font-size: 25rpx;
}

.gi-hint {
  text-align: right;
}

.submit {
  margin-top: 40rpx;
}

.foot {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  margin-top: 20rpx;
}

.foot-text {
  font-size: 22rpx;
  color: var(--ink-3);
}

.delete {
  display: block;
  margin-top: 40rpx;
  text-align: center;
  font-size: 26rpx;
  color: var(--red);
}
</style>
