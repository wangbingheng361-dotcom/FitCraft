<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { createCustomFood, deleteCustomFood, listFoods, reviseCustomFood } from '@/api/food'
import type { EnergyUnit, FoodVo, GlycemicIndex, SaveCustomFoodCmd, SwapGroup } from '@/api/types'
import { CUSTOM_SWAP_GROUP_OPTIONS, GLYCEMIC_OPTIONS } from '@/constants/labels'
import { showError } from '@/utils/feedback'

/**
 * 新建或修改自定义食材：按包装营养成分表填写每 100g 的数值，只有自己可见。
 * 页面只做必填与数字格式检查，取值范围、千焦换算都以后端领域层为准。
 * 修改会保存为新版本（新编码），已记录的餐单保持原来的数据。
 */

interface PickerChange {
  detail: { value: number | string }
}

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
  { value: 'KCAL', label: '千卡' },
  { value: 'KJ', label: '千焦' },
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

const groupIndex = computed(() =>
  CUSTOM_SWAP_GROUP_OPTIONS.findIndex((option) => option.value === form.swapGroup),
)
const glycemicIndex = computed(() =>
  GLYCEMIC_OPTIONS.findIndex((option) => option.value === form.glycemicIndex),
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

function onGroupChange(e: PickerChange): void {
  form.swapGroup = CUSTOM_SWAP_GROUP_OPTIONS[Number(e.detail.value)].value
}

function onGlycemicChange(e: PickerChange): void {
  form.glycemicIndex = GLYCEMIC_OPTIONS[Number(e.detail.value)].value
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
    <view class="alert alert-amber notice">
      按包装上的营养成分表填写每 100g（饮品按 100ml）的数值；包装只标“每份”时，先换算成每 100g。自定义食材只有你自己能看到。
    </view>

    <view class="sec-bar">基本信息</view>
    <view class="card form">
      <view class="row">
        <text class="row-label">名称</text>
        <input v-model="form.name" class="row-input" maxlength="16" placeholder="如 某品牌燕麦能量棒" />
      </view>
      <picker
        :range="CUSTOM_SWAP_GROUP_OPTIONS"
        range-key="label"
        :value="groupIndex"
        @change="onGroupChange"
      >
        <view class="row">
          <text class="row-label">分组</text>
          <text class="row-value">{{ CUSTOM_SWAP_GROUP_OPTIONS[groupIndex].label }}</text>
        </view>
      </picker>
      <view class="row">
        <text class="row-label">推荐单份 (g)</text>
        <input v-model="form.defaultGrams" class="row-input" type="number" placeholder="如 40" />
      </view>
      <view class="row">
        <text class="row-label">份量单位</text>
        <input
          v-model="form.portionUnit"
          class="row-input"
          maxlength="4"
          placeholder="选填，如 根、包、个"
        />
      </view>
      <view class="row">
        <text class="row-label">每{{ form.portionUnit.trim() || '份' }}克重 (g)</text>
        <input
          v-model="form.portionUnitGrams"
          class="row-input"
          type="digit"
          placeholder="选填，默认同推荐单份"
        />
      </view>
    </view>

    <view class="sec-bar">每 100g 营养成分</view>
    <view class="card form">
      <view class="row">
        <text class="row-label">热量</text>
        <input v-model="form.energy" class="row-input" type="digit" placeholder="如 370" />
        <view class="unit">
          <text
            v-for="unit in ENERGY_UNITS"
            :key="unit.value"
            class="unit-item"
            :class="{ on: form.energyUnit === unit.value }"
            @tap="form.energyUnit = unit.value"
          >
            {{ unit.label }}
          </text>
        </view>
      </view>
      <view class="row">
        <text class="row-label">蛋白质 (g)</text>
        <input v-model="form.proteinG" class="row-input" type="digit" placeholder="如 10" />
      </view>
      <view class="row">
        <text class="row-label">碳水 (g)</text>
        <input v-model="form.carbsG" class="row-input" type="digit" placeholder="如 60" />
      </view>
      <view class="row">
        <text class="row-label">脂肪 (g)</text>
        <input v-model="form.fatG" class="row-input" type="digit" placeholder="如 12.5" />
      </view>
      <view class="row">
        <text class="row-label">膳食纤维 (g)</text>
        <input v-model="form.fiberG" class="row-input" type="digit" placeholder="选填" />
      </view>
      <view class="row">
        <text class="row-label">钠 (mg)</text>
        <input v-model="form.sodiumMg" class="row-input" type="number" placeholder="如 120" />
      </view>
      <picker :range="GLYCEMIC_OPTIONS" range-key="label" :value="glycemicIndex" @change="onGlycemicChange">
        <view class="row">
          <text class="row-label">升糖速度</text>
          <text class="row-value">{{ GLYCEMIC_OPTIONS[glycemicIndex].label }}</text>
        </view>
      </picker>
    </view>
    <text class="hint">包装标的是千焦（kJ）时切换到“千焦”，系统会换算成千卡。</text>

    <button class="btn btn-primary btn-block submit" :disabled="saving" @tap="submit">
      {{ editingCode ? '保存修改' : '添加到我的食材' }}
    </button>
    <text v-if="editingCode" class="hint">修改后，之前记录过这份食材的餐单保持原来的数据。</text>
    <button v-if="editingCode" class="btn btn-soft btn-block danger" :disabled="saving" @tap="confirmDelete">
      删除这份食材
    </button>
  </view>
</template>

<style scoped>
.notice {
  font-size: 23rpx;
  line-height: 1.6;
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
  flex-shrink: 0;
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

.unit {
  display: flex;
  margin-left: 16rpx;
  padding: 4rpx;
  border-radius: var(--r-md);
  background: var(--bg-subtle);
}

.unit-item {
  padding: 6rpx 14rpx;
  border-radius: var(--r-sm);
  font-size: 22rpx;
  color: var(--ink-3);
}

.unit-item.on {
  background: var(--bg-card);
  color: var(--brand-dark);
  font-weight: 700;
}

.hint {
  display: block;
  margin-top: 16rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.submit {
  margin-top: 32rpx;
}

.danger {
  margin-top: 24rpx;
  color: var(--red);
}
</style>
