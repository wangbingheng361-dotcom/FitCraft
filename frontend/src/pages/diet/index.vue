<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { BodyErrorCode } from '@/api/body'
import {
  applyDietFix,
  applyDietInspiration,
  copyDietDay,
  findSwaps,
  getCheatMealRescue,
  getDietDay,
  getDietWeek,
  listEatingOutGuides,
  listMealInspirations,
  resetDietDay,
  saveDietDay,
} from '@/api/diet'
import { listFoods, previewPortion, type PortionAmount } from '@/api/food'
import { ApiError } from '@/api/http'
import { PlanErrorCode } from '@/api/plan'
import type {
  CheatMealRescueVo,
  DietAlertLevel,
  DietAlertVo,
  DietDaySummaryVo,
  DietDayVo,
  DietItemVo,
  DietMealCmd,
  DietWeekVo,
  EatingOutGuideVo,
  FoodCategory,
  FoodVo,
  MealInspirationVo,
  MealSlot,
  PortionPreviewVo,
  PortionUnitVo,
  SwapOptionVo,
} from '@/api/types'
import ScaleRuler from '@/components/ScaleRuler.vue'
import {
  DIET_GRADE_TONES,
  DIET_STATUS_TONES,
  FOOD_CATEGORY_OPTIONS,
  WEEKDAY_LABELS,
} from '@/constants/labels'
import { FOOD_IMAGE_CODES } from '@/constants/foods'
import { ROUTES, TAB_ROUTES } from '@/constants/routes'
import { showError } from '@/utils/feedback'
import { macroCells } from '@/utils/nutrition'

/**
 * 饮食：本周每天的餐单与评分。没有调整过的日子是方案推荐餐单，任何调整都会把当天整体保存。
 * 评分、把关提醒、换菜克重、对冲建议都由后端领域层算好下发，页面只负责展示和交互。
 */

type SheetKind = 'add' | 'swap' | 'inspiration' | 'copy' | 'guide' | 'rescue' | 'portion'

/** 调整份量的方式：按克重（精确到 1g）或按份量单位（半份为步长）. */
type PortionTab = 'grams' | 'units'

/** 正在调整份量的食材：从餐单里点开是修改，从食材库点开是添加. */
interface PortionTarget {
  mode: 'add' | 'edit'
  slot: MealSlot
  /** 修改时为餐次里的序号，添加时为 -1. */
  index: number
  foodCode: string
  foodName: string
  unit: PortionUnitVo
  /** 打开时的克重；修改时没有变化就不保存. */
  originalGrams: number
}

/** 单份克重的刻度范围，与后端 MealItem 一致；越界时以后端提示为准. */
const GRAMS_MIN = 10
const GRAMS_MAX = 1000
/** 克重刻度每 10g 标一个数字；份量刻度以半份为步长，每 1 份标一个数字. */
const GRAMS_LABEL_EVERY = 10
const UNIT_STEP = 0.5
const UNITS_LABEL_EVERY = 2
const UNIT_TICK_PX = 24
/** 停止滑动后多久请求份量预览 ms. */
const PREVIEW_DELAY_MS = 250
/** 大餐对冲滑块，与原型一致. */
const RESCUE_MIN = 200
const RESCUE_MAX = 1500
const RESCUE_STEP = 50

const week = ref<DietWeekVo | null>(null)
const day = ref<DietDayVo | null>(null)
const selectedDate = ref('')
const loading = ref(false)
const saving = ref(false)
const blocker = ref<'profile' | 'plan' | null>(null)
const portionMode = ref<'grams' | 'hand'>('grams')

const sheet = ref<SheetKind | null>(null)
const addSlot = ref<MealSlot>('BREAKFAST')
const foods = ref<FoodVo[]>([])
const foodCategory = ref<FoodCategory | undefined>(undefined)
/** 只看本人的自定义食材. */
const mineOnly = ref(false)
const foodKeyword = ref('')
const swapTarget = ref<{ slot: MealSlot; index: number; item: DietItemVo } | null>(null)
const swapOptions = ref<SwapOptionVo[]>([])
const inspirations = ref<MealInspirationVo[]>([])
const guides = ref<EatingOutGuideVo[]>([])
const rescueKcal = ref(500)
const rescue = ref<CheatMealRescueVo | null>(null)
const portion = ref<PortionTarget | null>(null)
const portionTab = ref<PortionTab>('grams')
const portionGrams = ref(0)
const portionUnits = ref(0)
const preview = ref<PortionPreviewVo | null>(null)
let previewSeq = 0
let previewTimer: ReturnType<typeof setTimeout> | undefined
let pendingAmount: PortionAmount | null = null
let previewInFlight: Promise<void> = Promise.resolve()

const evaluation = computed(() => day.value?.evaluation ?? null)
const targets = computed(() => day.value?.targets ?? null)

const dayTitle = computed(() => {
  if (!day.value) {
    return ''
  }
  return `${shortDate(day.value.date)} ${WEEKDAY_LABELS[day.value.dayOfWeek]}${day.value.today ? ' · 今天' : ''}`
})

/** 总量对目标：只做展示用的进度条比例. */
const totalRows = computed(() => {
  const e = evaluation.value
  const t = targets.value
  if (!e || !t) {
    return []
  }
  return [
    { label: '热量', value: e.totals.energyKcal, target: t.targetKcal, unit: 'kcal' },
    { label: '蛋白', value: e.totals.proteinG, target: t.proteinG, unit: 'g' },
    { label: '碳水', value: e.totals.carbsG, target: t.carbsG, unit: 'g' },
    { label: '脂肪', value: e.totals.fatG, target: t.fatG, unit: 'g' },
    { label: '纤维', value: e.totals.fiberG, target: t.fiberG, unit: 'g' },
  ]
})

const filteredFoods = computed(() => {
  const keyword = foodKeyword.value.trim()
  return foods.value.filter(
    (food) =>
      (!mineOnly.value || food.custom) &&
      (!foodCategory.value || food.category === foodCategory.value) &&
      (!keyword || food.name.includes(keyword)),
  )
})

const copyTargets = computed(
  () => week.value?.days.filter((item) => item.date !== selectedDate.value) ?? [],
)

const addSlotLabel = computed(
  () => day.value?.meals.find((meal) => meal.slot === addSlot.value)?.slotLabel ?? '',
)

const sheetTitle = computed(() => {
  switch (sheet.value) {
    case 'add':
      return `添加到${addSlotLabel.value}`
    case 'swap':
      return `等值换菜 · ${swapTarget.value?.item.foodName ?? ''} ${swapTarget.value?.item.grams ?? ''}g`
    case 'inspiration':
      return '场景餐食灵感'
    case 'copy':
      return '复制当天餐单到'
    case 'guide':
      return '外食点单红绿灯'
    case 'rescue':
      return '大餐 48 小时温和对冲'
    case 'portion':
      return portion.value?.mode === 'add'
        ? `${portion.value.foodName} · 添加到${addSlotLabel.value}`
        : `调整 ${portion.value?.foodName ?? ''}`
    default:
      return ''
  }
})

onShow(() => {
  load()
  // 从新建/修改食材页返回时刷新食材列表，自定义食材修改后编码会变
  if (sheet.value === 'add') {
    refreshFoods()
  }
})

async function load(): Promise<void> {
  loading.value = true
  try {
    const loaded = await getDietWeek()
    week.value = loaded
    blocker.value = null
    if (!loaded.days.some((item) => item.date === selectedDate.value)) {
      selectedDate.value = loaded.today
    }
    day.value = await getDietDay(selectedDate.value)
  } catch (error) {
    week.value = null
    day.value = null
    if (error instanceof ApiError && error.code === BodyErrorCode.PROFILE_NOT_FOUND) {
      blocker.value = 'profile'
      return
    }
    if (error instanceof ApiError && error.code === PlanErrorCode.NO_ACTIVE_PLAN) {
      blocker.value = 'plan'
      return
    }
    showError(error)
  } finally {
    loading.value = false
  }
}

async function selectDay(date: string): Promise<void> {
  if (date === selectedDate.value || saving.value) {
    return
  }
  selectedDate.value = date
  try {
    day.value = await getDietDay(date)
  } catch (error) {
    showError(error)
  }
}

/** 写接口返回后更新当天视图，并把评分同步到周历（只搬运后端结果）. */
function applyDay(vo: DietDayVo): void {
  day.value = vo
  selectedDate.value = vo.date
  if (!week.value) {
    return
  }
  week.value.days = week.value.days.map(
    (item): DietDaySummaryVo =>
      item.date === vo.date
        ? {
            ...item,
            customized: vo.customized,
            targetKcal: vo.targets.targetKcal,
            energyKcal: vo.evaluation.totals.energyKcal,
            score: vo.evaluation.score,
            grade: vo.evaluation.grade,
            status: vo.evaluation.status,
          }
        : item,
  )
}

async function run(action: () => Promise<DietDayVo>, toast?: string): Promise<boolean> {
  if (saving.value) {
    return false
  }
  saving.value = true
  try {
    applyDay(await action())
    if (toast) {
      uni.showToast({ title: toast, icon: 'none' })
    }
    return true
  } catch (error) {
    showError(error)
    return false
  } finally {
    saving.value = false
  }
}

/** 以当前四餐为底稿修改后整体保存. */
function saveMeals(change: (meals: DietMealCmd[]) => void, toast?: string): Promise<boolean> {
  const current = day.value
  if (!current) {
    return Promise.resolve(false)
  }
  const meals: DietMealCmd[] = current.meals.map((meal) => ({
    slot: meal.slot,
    items: meal.items.map((item) => ({ foodCode: item.foodCode, grams: item.grams })),
  }))
  change(meals)
  return run(() => saveDietDay(current.date, { meals }), toast)
}

function mealOf(meals: DietMealCmd[], slot: MealSlot): DietMealCmd {
  const found = meals.find((meal) => meal.slot === slot)
  if (found) {
    return found
  }
  const created: DietMealCmd = { slot, items: [] }
  meals.push(created)
  return created
}

/** 打开份量面板：切到手掌估算时默认按份量调整，否则按克重. */
function openPortion(target: PortionTarget): void {
  portion.value = target
  portionGrams.value = Math.min(GRAMS_MAX, Math.max(GRAMS_MIN, target.originalGrams))
  portionUnits.value = target.unit.minUnits
  portionTab.value = portionMode.value === 'hand' ? 'units' : 'grams'
  preview.value = null
  sheet.value = 'portion'
  previewInFlight = fetchPreview({ grams: portionGrams.value }, true)
}

function openItemPortion(slot: MealSlot, index: number, item: DietItemVo): void {
  openPortion({
    mode: 'edit',
    slot,
    index,
    foodCode: item.foodCode,
    foodName: item.foodName,
    unit: item.portionUnit,
    originalGrams: item.grams,
  })
}

function openFoodPortion(food: FoodVo): void {
  openPortion({
    mode: 'add',
    slot: addSlot.value,
    index: -1,
    foodCode: food.code,
    foodName: food.name,
    unit: food.portionUnit,
    originalGrams: food.defaultGrams,
  })
}

/**
 * 请求份量预览；按份数预览时用后端换算的克重作为要保存的克重。
 * 只采用最后一次请求的结果，避免慢的旧请求覆盖新值。
 */
async function fetchPreview(amount: PortionAmount, syncUnits = false): Promise<void> {
  const target = portion.value
  if (!target) {
    return
  }
  const seq = ++previewSeq
  try {
    const vo = await previewPortion(target.foodCode, amount)
    if (seq !== previewSeq || portion.value !== target) {
      return
    }
    preview.value = vo
    if ('units' in amount) {
      portionGrams.value = vo.grams
    }
    if (syncUnits) {
      portionUnits.value = clampUnits(target.unit, vo.units)
    }
  } catch (error) {
    if (seq === previewSeq) {
      showError(error)
    }
  }
}

function schedulePreview(amount: PortionAmount): void {
  clearTimeout(previewTimer)
  pendingAmount = amount
  previewTimer = setTimeout(() => {
    pendingAmount = null
    previewInFlight = fetchPreview(amount)
  }, PREVIEW_DELAY_MS)
}

/** 确认前把还没发出的预览立即发出并等它返回，保证按份数保存的克重是最新的. */
async function flushPreview(): Promise<void> {
  if (pendingAmount) {
    clearTimeout(previewTimer)
    const amount = pendingAmount
    pendingAmount = null
    previewInFlight = fetchPreview(amount)
  }
  await previewInFlight
}

function clampUnits(unit: PortionUnitVo, units: number): number {
  return Math.min(unit.maxUnits, Math.max(unit.minUnits, units))
}

function onGramsChange(grams: number): void {
  const next = Math.min(GRAMS_MAX, Math.max(GRAMS_MIN, grams))
  if (next === portionGrams.value) {
    return
  }
  portionGrams.value = next
  schedulePreview({ grams: next })
}

function onUnitsChange(units: number): void {
  const target = portion.value
  if (!target) {
    return
  }
  const next = clampUnits(target.unit, units)
  if (next === portionUnits.value) {
    return
  }
  portionUnits.value = next
  schedulePreview({ units: next })
}

/** 切换方式不改变要保存的克重：切到份量时从最接近的半份开始. */
function switchPortionTab(tab: PortionTab): void {
  const target = portion.value
  if (!target || tab === portionTab.value) {
    return
  }
  if (tab === 'units' && preview.value) {
    portionUnits.value = clampUnits(target.unit, preview.value.units)
  }
  portionTab.value = tab
}

async function confirmPortion(): Promise<void> {
  const target = portion.value
  if (!target) {
    return
  }
  await flushPreview()
  const grams = portionGrams.value
  if (target.mode === 'edit' && grams === target.originalGrams) {
    closeSheet()
    return
  }
  const saved = await saveMeals(
    (meals) => {
      const items = mealOf(meals, target.slot).items
      if (target.mode === 'edit') {
        items[target.index].grams = grams
      } else {
        items.push({ foodCode: target.foodCode, grams })
      }
    },
    target.mode === 'add' ? `已添加 ${target.foodName} ${grams}g` : undefined,
  )
  if (saved) {
    closeSheet()
  }
}

/** 添加时返回食材列表重新挑选. */
function backToFoods(): void {
  resetPortion()
  sheet.value = 'add'
}

function resetPortion(): void {
  clearTimeout(previewTimer)
  pendingAmount = null
  previewSeq++
  portion.value = null
  preview.value = null
}

function unitsText(units: number): string {
  return units === UNIT_STEP ? '半' : String(units)
}

function removeItem(slot: MealSlot, index: number): void {
  saveMeals((meals) => {
    mealOf(meals, slot).items.splice(index, 1)
  })
}

async function openAdd(slot: MealSlot): Promise<void> {
  addSlot.value = slot
  foodKeyword.value = ''
  sheet.value = 'add'
  if (foods.value.length === 0) {
    await refreshFoods()
  }
}

async function refreshFoods(): Promise<void> {
  try {
    foods.value = await listFoods()
  } catch (error) {
    showError(error)
  }
}

function filterFoods(category: FoodCategory | undefined, mine = false): void {
  foodCategory.value = category
  mineOnly.value = mine
}

/** 新建或修改自定义食材；返回后在 onShow 里刷新列表. */
function openFoodEditor(code?: string): void {
  uni.navigateTo({ url: code ? `${ROUTES.foodEdit}?code=${code}` : ROUTES.foodEdit })
}

async function addFood(food: FoodVo): Promise<void> {
  const added = await saveMeals((meals) => {
    mealOf(meals, addSlot.value).items.push({ foodCode: food.code, grams: food.defaultGrams })
  }, `已添加 ${food.name}`)
  if (added) {
    closeSheet()
  }
}

async function openSwap(slot: MealSlot, index: number, item: DietItemVo): Promise<void> {
  swapTarget.value = { slot, index, item }
  swapOptions.value = []
  sheet.value = 'swap'
  try {
    swapOptions.value = await findSwaps(item.foodCode, item.grams)
  } catch (error) {
    showError(error)
  }
}

async function chooseSwap(option: SwapOptionVo): Promise<void> {
  const target = swapTarget.value
  if (!target) {
    return
  }
  const swapped = await saveMeals((meals) => {
    mealOf(meals, target.slot).items[target.index] = {
      foodCode: option.foodCode,
      grams: option.grams,
    }
  }, `已替换为 ${option.foodName} ${option.grams}g`)
  if (swapped) {
    closeSheet()
  }
}

function applyAlert(alert: DietAlertVo): void {
  if (!day.value) {
    return
  }
  if (alert.fixAction === 'OPEN_RESCUE') {
    openRescue(alert.excessKcal ?? 500)
    return
  }
  if (alert.fixAction === 'ADD_FOODS') {
    const date = day.value.date
    run(() => applyDietFix(date, alert.code), `已补足：${alert.fixLabel}`)
  }
}

async function openInspiration(): Promise<void> {
  sheet.value = 'inspiration'
  if (inspirations.value.length === 0) {
    try {
      inspirations.value = await listMealInspirations()
    } catch (error) {
      showError(error)
    }
  }
}

async function chooseInspiration(inspiration: MealInspirationVo): Promise<void> {
  if (!day.value) {
    return
  }
  const date = day.value.date
  const applied = await run(
    () => applyDietInspiration(date, inspiration.code),
    `已填入${inspiration.slotLabel}：${inspiration.title}`,
  )
  if (applied) {
    closeSheet()
  }
}

async function copyTo(target: DietDaySummaryVo): Promise<void> {
  if (!day.value) {
    return
  }
  const date = day.value.date
  const copied = await run(
    () => copyDietDay(date, { targetDate: target.date }),
    `已复制到${WEEKDAY_LABELS[target.dayOfWeek]}`,
  )
  if (copied) {
    closeSheet()
  }
}

function confirmReset(): void {
  if (!day.value) {
    return
  }
  const date = day.value.date
  uni.showModal({
    title: '恢复方案推荐',
    content: '将丢弃这一天的调整，恢复为方案推荐的餐单。',
    success: (result) => {
      if (result.confirm) {
        run(() => resetDietDay(date), '已恢复方案推荐餐单')
      }
    },
  })
}

async function openGuide(): Promise<void> {
  sheet.value = 'guide'
  if (guides.value.length === 0) {
    try {
      guides.value = await listEatingOutGuides()
    } catch (error) {
      showError(error)
    }
  }
}

/** 从超预算提醒打开时带入准确的超出热量，与原型一致；取值范围由后端统一. */
function openRescue(excessKcal = 500): void {
  rescueKcal.value = excessKcal
  rescue.value = null
  sheet.value = 'rescue'
  loadRescue()
}

function onRescueChange(event: { detail: { value: number } }): void {
  rescueKcal.value = event.detail.value
  loadRescue()
}

async function loadRescue(): Promise<void> {
  try {
    rescue.value = await getCheatMealRescue(rescueKcal.value)
  } catch (error) {
    showError(error)
  }
}

function closeSheet(): void {
  resetPortion()
  sheet.value = null
}

function togglePortion(): void {
  portionMode.value = portionMode.value === 'grams' ? 'hand' : 'grams'
}

function itemsText(inspiration: MealInspirationVo): string {
  return inspiration.items.map((item) => `${item.foodName}${item.grams}g`).join(' · ')
}

function shortDate(date: string): string {
  const [, month, dayOfMonth] = date.split('-').map(Number)
  return `${month}/${dayOfMonth}`
}

function percent(value: number, max: number): string {
  return `${max > 0 ? Math.min(100, Math.round((value / max) * 100)) : 0}%`
}

function statusTone(status: DietAlertLevel): string {
  return DIET_STATUS_TONES[status]
}

function signed(value: number): string {
  return value > 0 ? `+${value}` : String(value)
}

function imageOf(code: string): string {
  return `/static/foods/${code}.jpg`
}

/** 已配置静态配图的系统食材编码集合见 constants/foods.ts. */
function hasImage(code: string): boolean {
  return FOOD_IMAGE_CODES.has(code)
}

/** 没有配图的食材（新增的系统食材、自定义食材）用名称首字作缩略图. */
function initialOf(name: string): string {
  return Array.from(name)[0] ?? ''
}

function goBody(): void {
  uni.switchTab({ url: TAB_ROUTES.body })
}

function goPlan(): void {
  uni.switchTab({ url: TAB_ROUTES.plan })
}
</script>

<template>
  <view class="page">
    <view v-if="blocker === 'profile'" class="card guide-card">
      <text class="card-title">先完善身体档案</text>
      <text class="card-desc">饮食评分需要按你的代谢与目标计算，建档后即可查看每天的餐单。</text>
      <button class="btn btn-primary guide-btn" @tap="goBody">去建档</button>
    </view>
    <view v-else-if="blocker === 'plan'" class="card guide-card">
      <text class="card-title">还没有启用减脂方案</text>
      <text class="card-desc">启用方案后会生成一周推荐餐单，你可以在这里逐餐调整并查看评分。</text>
      <button class="btn btn-primary guide-btn" @tap="goPlan">去选方案</button>
    </view>
    <view v-else-if="loading && !week" class="empty">加载中…</view>

    <template v-if="week && day && evaluation && targets">
      <scroll-view scroll-x class="week-scroll" :show-scrollbar="false">
        <view class="week-strip">
          <view
            v-for="item in week.days"
            :key="item.date"
            class="week-day"
            :class="{ on: item.date === selectedDate }"
            @tap="selectDay(item.date)"
          >
            <text class="week-name">{{ item.today ? '今天' : WEEKDAY_LABELS[item.dayOfWeek] }}</text>
            <text class="week-date">{{ shortDate(item.date) }}</text>
            <text class="week-score">{{ item.score > 0 ? `${item.score}分` : '-' }}</text>
            <view class="dot" :style="{ background: statusTone(item.status) }" />
          </view>
        </view>
      </scroll-view>

      <view class="card">
        <view class="day-head">
          <view class="day-head-main">
            <text class="card-title">{{ dayTitle }}</text>
            <text class="day-tag">{{ targets.dietTag }}</text>
          </view>
          <text class="tag" :class="day.customized ? 'tag-amber' : 'tag-brand'">
            {{ day.customized ? '已调整' : '方案推荐' }}
          </text>
        </view>
        <view class="score-row">
          <view class="score-box">
            <text class="score-num" :style="{ color: DIET_GRADE_TONES[evaluation.grade] }">
              {{ evaluation.score > 0 ? evaluation.score : '-' }}
            </text>
            <text class="score-grade" :style="{ color: DIET_GRADE_TONES[evaluation.grade] }">
              {{ evaluation.grade }} · {{ evaluation.gradeLabel }}
            </text>
          </view>
          <view class="totals">
            <view v-for="row in totalRows" :key="row.label" class="total-row">
              <text class="total-label">{{ row.label }}</text>
              <view class="bar">
                <view class="bar-fill" :style="{ width: percent(row.value, row.target) }" />
              </view>
              <text class="total-value">{{ row.value }}/{{ row.target }}{{ row.unit }}</text>
            </view>
          </view>
        </view>
        <view class="dims">
          <view v-for="dim in evaluation.dimensions" :key="dim.dimension" class="dim">
            <text class="dim-label">{{ dim.label }}</text>
            <view class="bar">
              <view class="bar-fill" :style="{ width: percent(dim.score, dim.maxScore) }" />
            </view>
            <text class="dim-value">{{ dim.score }}/{{ dim.maxScore }}</text>
          </view>
        </view>
        <text v-if="targets.adjustmentNote" class="note">{{ targets.adjustmentNote }}</text>
      </view>

      <view
        v-for="alert in evaluation.alerts"
        :key="alert.code"
        class="diet-alert"
        :class="`level-${alert.level.toLowerCase()}`"
      >
        <view class="diet-alert-body">
          <text class="diet-alert-title">{{ alert.title }}</text>
          <text class="diet-alert-detail">{{ alert.detail }}</text>
        </view>
        <button
          v-if="alert.fixLabel"
          class="btn fix-btn"
          :disabled="saving"
          @tap="applyAlert(alert)"
        >
          {{ alert.fixLabel }}
        </button>
      </view>

      <scroll-view scroll-x class="action-scroll" :show-scrollbar="false">
        <view class="action-row">
          <view class="chip" @tap="openInspiration">灵感换餐</view>
          <view class="chip" @tap="sheet = 'copy'">复制至他日</view>
          <view v-if="day.customized" class="chip" @tap="confirmReset">恢复方案推荐</view>
          <view class="chip" @tap="togglePortion">
            {{ portionMode === 'grams' ? '切手掌估算' : '切精确克重' }}
          </view>
          <view class="chip" @tap="openGuide">外食红绿灯</view>
          <view class="chip" @tap="openRescue()">大餐对冲</view>
        </view>
      </scroll-view>

      <view v-for="meal in day.meals" :key="meal.slot" class="card meal-card">
        <view class="meal-head">
          <text class="card-title">{{ meal.slotLabel }}</text>
          <text class="meal-kcal">
            <text class="meal-kcal-num">{{ meal.energyKcal }}</text> kcal · 建议 {{ meal.budgetKcal }}
          </text>
        </view>
        <view v-for="(item, index) in meal.items" :key="`${item.foodCode}-${index}`" class="item">
          <view class="item-main">
            <view class="item-info">
              <view class="item-name">
                <text>{{ item.foodName }}</text>
                <text v-if="item.warningLabel" class="tag tag-red">{{ item.warningLabel }}</text>
                <text v-else-if="item.highGi" class="tag tag-amber">高GI</text>
              </view>
              <text class="item-sub">
                {{ portionMode === 'grams' ? item.handPortion : `${item.grams}g` }} ·
                <text class="kcal">{{ item.nutrition.energyKcal }}</text> kcal
              </text>
            </view>
            <view class="amount" @tap="openItemPortion(meal.slot, index, item)">
              <text class="amount-value">
                {{ portionMode === 'grams' ? `${item.grams}g` : item.handPortion }}
              </text>
              <text class="amount-edit">调整</text>
            </view>
            <view class="item-op" @tap="openSwap(meal.slot, index, item)">换</view>
            <view class="item-op item-del" @tap="removeItem(meal.slot, index)">×</view>
          </view>
          <view class="macros">
            <text v-for="cell in macroCells(item.nutrition)" :key="cell.label" class="macro">
              {{ cell.label }} <text class="macro-value">{{ cell.value }}</text>
            </text>
          </view>
        </view>
        <view v-if="meal.items.length === 0" class="meal-empty">这一餐还没有食材</view>
        <view class="add-row" @tap="openAdd(meal.slot)">+ 添加食材</view>
      </view>
    </template>

    <view v-if="sheet" class="mask" @tap="closeSheet">
      <view class="sheet" @tap.stop>
        <view class="sheet-head">
          <view class="sheet-title">
            <text v-if="sheet === 'portion' && portion?.mode === 'add'" class="sheet-back" @tap="backToFoods">
              ‹ 返回
            </text>
            <text class="card-title">{{ sheetTitle }}</text>
          </view>
          <text class="sheet-close" @tap="closeSheet">关闭</text>
        </view>

        <view v-if="sheet === 'portion' && portion" class="portion">
          <view class="portion-tabs">
            <text
              class="portion-tab"
              :class="{ on: portionTab === 'grams' }"
              @tap="switchPortionTab('grams')"
            >
              按克重
            </text>
            <text
              class="portion-tab"
              :class="{ on: portionTab === 'units' }"
              @tap="switchPortionTab('units')"
            >
              按{{ portion.unit.name }}
            </text>
          </view>

          <view class="portion-value">
            <view
              class="portion-btn"
              @tap="
                portionTab === 'grams' ? onGramsChange(portionGrams - 1) : onUnitsChange(portionUnits - UNIT_STEP)
              "
            >
              −
            </view>
            <view class="portion-amount">
              <text v-if="portionTab === 'grams'" class="portion-num">{{ portionGrams }}</text>
              <text v-else class="portion-num">{{ unitsText(portionUnits) }}</text>
              <text class="portion-unit">{{ portionTab === 'grams' ? 'g' : portion.unit.name }}</text>
            </view>
            <view
              class="portion-btn"
              @tap="
                portionTab === 'grams' ? onGramsChange(portionGrams + 1) : onUnitsChange(portionUnits + UNIT_STEP)
              "
            >
              +
            </view>
          </view>
          <text class="portion-sub">
            <template v-if="preview">
              {{ portionTab === 'grams' ? preview.handPortion : `共 ${preview.grams}g` }}
            </template>
            <template v-else>正在换算…</template>
          </text>

          <ScaleRuler
            v-if="portionTab === 'grams'"
            key="grams"
            :model-value="portionGrams"
            :min="GRAMS_MIN"
            :max="GRAMS_MAX"
            :step="1"
            :label-every="GRAMS_LABEL_EVERY"
            @update:model-value="onGramsChange"
          />
          <ScaleRuler
            v-else
            key="units"
            :model-value="portionUnits"
            :min="portion.unit.minUnits"
            :max="portion.unit.maxUnits"
            :step="UNIT_STEP"
            :label-every="UNITS_LABEL_EVERY"
            :tick-px="UNIT_TICK_PX"
            @update:model-value="onUnitsChange"
          />

          <view v-if="preview" class="portion-nutrition">
            <text class="portion-kcal">
              <text class="kcal">{{ preview.nutrition.energyKcal }}</text> kcal
            </text>
            <view class="macros">
              <text v-for="cell in macroCells(preview.nutrition)" :key="cell.label" class="macro">
                {{ cell.label }} <text class="macro-value">{{ cell.value }}</text>
              </text>
            </view>
          </view>
          <text class="sheet-hint">
            1{{ portion.unit.name }}约 {{ portion.unit.grams }}g，不方便称重时按{{ portion.unit.name }}估算即可。
          </text>
          <button class="btn btn-primary btn-block portion-confirm" :disabled="saving" @tap="confirmPortion">
            {{ portion.mode === 'add' ? '添加' : '保存' }}
          </button>
        </view>

        <scroll-view v-else scroll-y class="sheet-body">
          <template v-if="sheet === 'add'">
            <view class="search-row">
              <input v-model="foodKeyword" class="search" placeholder="搜索食材" confirm-type="search" />
              <view class="search-new" @tap="openFoodEditor()">+ 新建</view>
            </view>
            <scroll-view scroll-x class="filter" :show-scrollbar="false">
              <view class="filter-row">
                <view class="chip" :class="{ on: !foodCategory && !mineOnly }" @tap="filterFoods(undefined)">
                  全部
                </view>
                <view class="chip" :class="{ on: mineOnly }" @tap="filterFoods(undefined, true)">
                  我的
                </view>
                <view
                  v-for="option in FOOD_CATEGORY_OPTIONS"
                  :key="option.value"
                  class="chip"
                  :class="{ on: foodCategory === option.value && !mineOnly }"
                  @tap="filterFoods(option.value)"
                >
                  {{ option.label }}
                </view>
              </view>
            </scroll-view>
            <view v-for="food in filteredFoods" :key="food.code" class="pick" @tap="openFoodPortion(food)">
              <view v-if="!hasImage(food.code)" class="pick-thumb pick-initial">{{ initialOf(food.name) }}</view>
              <image v-else class="pick-thumb" :src="imageOf(food.code)" mode="aspectFill" lazy-load />
              <view class="pick-info">
                <view class="pick-title">
                  <text class="pick-name">{{ food.name }}</text>
                  <text v-if="food.custom" class="tag tag-brand pick-mine">我的</text>
                </view>
                <text class="pick-sub">
                  每份 {{ food.defaultGrams }}g · {{ food.handPortion }} ·
                  <text class="kcal">{{ food.defaultPortion.energyKcal }}</text> kcal
                </text>
                <view class="macros">
                  <text v-for="cell in macroCells(food.defaultPortion)" :key="cell.label" class="macro">
                    {{ cell.label }} <text class="macro-value">{{ cell.value }}</text>
                  </text>
                </view>
              </view>
              <text v-if="food.custom" class="pick-edit" @tap.stop="openFoodEditor(food.code)">编辑</text>
              <text class="pick-add" @tap.stop="addFood(food)">+</text>
            </view>
            <view v-if="filteredFoods.length === 0" class="empty">
              {{ mineOnly && !foodKeyword ? '还没有自定义食材，点“+ 新建”按包装营养成分表添加' : '没有匹配的食材' }}
            </view>
          </template>

          <template v-else-if="sheet === 'swap'">
            <view v-for="option in swapOptions" :key="option.foodCode" class="pick" @tap="chooseSwap(option)">
              <view v-if="!hasImage(option.foodCode)" class="pick-thumb pick-initial">
                {{ initialOf(option.foodName) }}
              </view>
              <image v-else class="pick-thumb" :src="imageOf(option.foodCode)" mode="aspectFill" lazy-load />
              <view class="pick-info">
                <text class="pick-name">{{ option.foodName }} {{ option.grams }}g</text>
                <text class="pick-sub">
                  {{ option.handPortion }} · <text class="kcal">{{ option.nutrition.energyKcal }}</text> kcal
                </text>
                <view class="macros">
                  <text v-for="cell in macroCells(option.nutrition)" :key="cell.label" class="macro">
                    {{ cell.label }} <text class="macro-value">{{ cell.value }}</text>
                  </text>
                </view>
              </view>
              <text class="pick-diff" :class="{ up: option.kcalDiff > 0 }">
                {{ signed(option.kcalDiff) }} kcal
              </text>
            </view>
            <view v-if="swapOptions.length === 0" class="empty">正在查找等值替换…</view>
          </template>

          <template v-else-if="sheet === 'inspiration'">
            <view
              v-for="inspiration in inspirations"
              :key="inspiration.code"
              class="insp"
              @tap="chooseInspiration(inspiration)"
            >
              <view class="insp-head">
                <text class="tag tag-brand">{{ inspiration.slotLabel }} · {{ inspiration.scene }}</text>
                <text class="insp-kcal">{{ inspiration.energyKcal }} kcal</text>
              </view>
              <text class="insp-title">{{ inspiration.title }}</text>
              <text class="pick-sub">{{ itemsText(inspiration) }}</text>
            </view>
            <text class="sheet-hint">点击后替换当天对应餐次的全部食材。</text>
          </template>

          <template v-else-if="sheet === 'copy'">
            <view v-for="target in copyTargets" :key="target.date" class="pick" @tap="copyTo(target)">
              <view class="pick-info">
                <text class="pick-name">
                  {{ WEEKDAY_LABELS[target.dayOfWeek] }} {{ shortDate(target.date) }}
                  {{ target.today ? '（今天）' : '' }}
                </text>
                <text class="pick-sub">
                  目标 {{ target.targetKcal }} kcal · 当前 {{ target.energyKcal }} kcal ·
                  {{ target.customized ? '已调整' : '方案推荐' }}
                </text>
              </view>
              <text class="pick-add">→</text>
            </view>
            <text class="sheet-hint">目标日期原有的餐单会被覆盖，可随时“恢复方案推荐”。</text>
          </template>

          <template v-else-if="sheet === 'guide'">
            <view v-for="guide in guides" :key="guide.scene" class="guide">
              <text class="guide-scene">{{ guide.scene }}</text>
              <view class="light light-green">
                <text class="light-tag">优选</text><text>{{ guide.recommended }}</text>
              </view>
              <view class="light light-amber">
                <text class="light-tag">控量</text><text>{{ guide.moderate }}</text>
              </view>
              <view class="light light-red">
                <text class="light-tag">避坑</text><text>{{ guide.avoid }}</text>
              </view>
            </view>
          </template>

          <template v-else-if="sheet === 'rescue'">
            <view class="rescue-field">
              <text>估算本次超出热量</text>
              <text class="rescue-kcal">+{{ rescue?.excessKcal ?? rescueKcal }} kcal</text>
            </view>
            <slider
              :min="RESCUE_MIN"
              :max="RESCUE_MAX"
              :step="RESCUE_STEP"
              :value="rescueKcal"
              active-color="#0d9488"
              @change="onRescueChange"
            />
            <template v-if="rescue">
              <view class="diet-alert level-green">
                <view class="diet-alert-body">
                  <text class="diet-alert-title">无需焦虑或次日绝食</text>
                  <text class="diet-alert-detail">{{ rescue.reassurance }}</text>
                </view>
              </view>
              <view class="steps">
                <text class="steps-title">48 小时无痛对冲步骤</text>
                <view v-for="(step, index) in rescue.steps" :key="index" class="step">
                  <text class="step-no">0{{ index + 1 }}</text>
                  <text>{{ step }}</text>
                </view>
              </view>
            </template>
          </template>
        </scroll-view>
      </view>
    </view>
  </view>
</template>

<style scoped>
.guide-card {
  padding: 40rpx 30rpx;
}

.guide-btn {
  margin-top: 24rpx;
}

.week-scroll,
.action-scroll,
.filter {
  white-space: nowrap;
  margin-bottom: 20rpx;
}

.week-strip,
.action-row,
.filter-row {
  display: inline-flex;
  gap: 12rpx;
}

.week-day {
  width: 118rpx;
  padding: 16rpx 0 14rpx;
  border-radius: var(--r-md);
  border: 1px solid var(--line);
  background: var(--bg-card);
  display: flex;
  flex-direction: column;
  align-items: center;
}

.week-day.on {
  border-color: var(--brand);
  background: var(--brand-soft);
}

.week-name {
  font-size: 22rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.week-date {
  margin-top: 2rpx;
  font-size: 20rpx;
  color: var(--ink-3);
}

.week-score {
  margin-top: 8rpx;
  font-size: 26rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.dot {
  margin-top: 8rpx;
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
}

.day-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.day-head-main {
  display: flex;
  flex-direction: column;
}

.day-tag {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.score-row {
  display: flex;
  align-items: center;
  margin-top: 24rpx;
}

.score-box {
  width: 170rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
}

.score-num {
  font-size: 72rpx;
  font-weight: 800;
  line-height: 1.1;
}

.score-grade {
  margin-top: 4rpx;
  font-size: 22rpx;
  font-weight: 700;
}

.totals {
  flex: 1;
  margin-left: 20rpx;
}

.total-row,
.dim {
  display: flex;
  align-items: center;
  margin-bottom: 10rpx;
}

.total-label,
.dim-label {
  width: 64rpx;
  font-size: 22rpx;
  color: var(--ink-2);
  flex-shrink: 0;
}

.bar {
  flex: 1;
  height: 10rpx;
  border-radius: 10rpx;
  background: var(--bg-subtle);
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 10rpx;
  background: var(--brand);
}

.total-value,
.dim-value {
  width: 170rpx;
  text-align: right;
  font-size: 22rpx;
  color: var(--ink-2);
  flex-shrink: 0;
}

.dim-value {
  width: 80rpx;
}

.dims {
  margin-top: 16rpx;
  padding-top: 20rpx;
  border-top: 1px solid var(--line);
}

.note {
  display: block;
  margin-top: 12rpx;
  font-size: 22rpx;
  line-height: 1.6;
  color: var(--amber);
}

.diet-alert {
  display: flex;
  align-items: center;
  padding: 20rpx 24rpx;
  border-radius: var(--r-lg);
  margin-bottom: 16rpx;
}

.diet-alert-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.diet-alert-title {
  font-size: 25rpx;
  font-weight: 700;
}

.diet-alert-detail {
  margin-top: 4rpx;
  font-size: 22rpx;
  line-height: 1.5;
}

.level-red {
  background: var(--red-soft);
  color: var(--red);
}

.level-amber {
  background: var(--amber-soft);
  color: var(--amber);
}

.level-green {
  background: var(--brand-soft);
  color: var(--brand-dark);
}

.level-info {
  background: var(--bg-subtle);
  color: var(--ink-2);
}

.fix-btn {
  margin-left: 16rpx;
  padding: 10rpx 20rpx;
  font-size: 22rpx;
  background: var(--bg-card);
  color: inherit;
  flex-shrink: 0;
}

.meal-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 6rpx;
}

.meal-kcal {
  font-size: 22rpx;
  color: var(--ink-3);
}

.meal-kcal-num {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.item {
  display: flex;
  flex-direction: column;
  padding: 18rpx 0;
  border-top: 1px solid var(--line);
}

.item-main {
  display: flex;
  align-items: center;
}

.item-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.item-name {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 26rpx;
  font-weight: 600;
}

.item-sub,
.pick-sub {
  margin-top: 4rpx;
  font-size: 21rpx;
  color: var(--ink-3);
}

.kcal {
  font-weight: 700;
  color: var(--ink-1);
}

/* 一份食材的蛋白、碳水、脂肪、纤维. */
.macros {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 10rpx;
}

.macro {
  padding: 2rpx 10rpx;
  border-radius: 8rpx;
  background: var(--bg-subtle);
  font-size: 20rpx;
  color: var(--ink-3);
}

.macro-value {
  font-weight: 600;
  color: var(--ink-2);
}

/* 份量：点开份量面板，用刻度尺或份量单位调整 */
.amount {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-left: 12rpx;
  padding: 6rpx 14rpx;
  min-width: 96rpx;
  border: 1px solid var(--line-strong);
  border-radius: var(--r-sm);
  flex-shrink: 0;
}

.amount-value {
  font-size: 24rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.amount-edit {
  font-size: 18rpx;
  color: var(--brand-dark);
}

.item-op {
  margin-left: 10rpx;
  width: 48rpx;
  height: 48rpx;
  line-height: 48rpx;
  text-align: center;
  border-radius: var(--r-sm);
  background: var(--brand-soft);
  color: var(--brand-dark);
  font-size: 22rpx;
  font-weight: 700;
  flex-shrink: 0;
}

.item-del {
  background: var(--bg-subtle);
  color: var(--ink-3);
  font-size: 28rpx;
}

.meal-empty {
  padding: 18rpx 0;
  border-top: 1px solid var(--line);
  font-size: 22rpx;
  color: var(--ink-3);
}

.add-row {
  padding: 18rpx 0 4rpx;
  border-top: 1px dashed var(--line-strong);
  text-align: center;
  font-size: 24rpx;
  font-weight: 600;
  color: var(--brand-dark);
}

/* H5 的导航栏与 tabBar 在页面之内，用 uni-app 的窗口变量让出位置；小程序端两者为 0 */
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
  margin-bottom: 16rpx;
}

.sheet-close {
  font-size: 24rpx;
  color: var(--ink-3);
}

.sheet-title {
  display: flex;
  align-items: center;
  gap: 12rpx;
  min-width: 0;
}

.sheet-back {
  font-size: 24rpx;
  color: var(--brand-dark);
  flex-shrink: 0;
}

.portion-tabs {
  display: flex;
  padding: 6rpx;
  border-radius: var(--r-sm);
  background: var(--bg-subtle);
}

.portion-tab {
  flex: 1;
  padding: 12rpx 0;
  border-radius: 12rpx;
  text-align: center;
  font-size: 24rpx;
  color: var(--ink-2);
}

.portion-tab.on {
  background: var(--bg-card);
  font-weight: 700;
  color: var(--brand-dark);
}

.portion-value {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 40rpx;
  margin-top: 28rpx;
}

.portion-btn {
  width: 64rpx;
  height: 64rpx;
  line-height: 64rpx;
  border-radius: 50%;
  border: 1px solid var(--line-strong);
  text-align: center;
  font-size: 32rpx;
  color: var(--ink-2);
}

.portion-amount {
  min-width: 200rpx;
  text-align: center;
}

.portion-num {
  font-size: 64rpx;
  font-weight: 800;
  color: var(--ink-1);
}

.portion-unit {
  margin-left: 6rpx;
  font-size: 26rpx;
  color: var(--ink-2);
}

.portion-sub {
  display: block;
  margin: 4rpx 0 16rpx;
  text-align: center;
  font-size: 22rpx;
  color: var(--ink-3);
}

.portion-nutrition {
  margin-top: 12rpx;
  padding: 16rpx 20rpx;
  border-radius: var(--r-sm);
  background: var(--brand-soft);
}

.portion-kcal {
  font-size: 22rpx;
  color: var(--ink-2);
}

.portion-confirm {
  margin-top: 20rpx;
}

.sheet-body {
  max-height: 900rpx;
}

.sheet-hint {
  display: block;
  margin-top: 16rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.search-row {
  display: flex;
  align-items: center;
  margin-bottom: 16rpx;
}

.search {
  flex: 1;
  height: 72rpx;
  padding: 0 24rpx;
  border-radius: var(--r-md);
  background: var(--bg-subtle);
  font-size: 26rpx;
}

.search-new {
  margin-left: 16rpx;
  padding: 0 22rpx;
  height: 72rpx;
  line-height: 72rpx;
  border-radius: var(--r-md);
  background: var(--brand-soft);
  color: var(--brand-dark);
  font-size: 25rpx;
  font-weight: 700;
}

.pick {
  display: flex;
  align-items: center;
  padding: 18rpx 0;
  border-top: 1px solid var(--line);
}

.pick-thumb {
  width: 80rpx;
  height: 80rpx;
  border-radius: 18rpx;
  background: var(--bg-subtle);
  margin-right: 18rpx;
  flex-shrink: 0;
}

.pick-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.pick-name {
  font-size: 26rpx;
  font-weight: 600;
}

.pick-title {
  display: flex;
  align-items: center;
}

.pick-mine {
  margin-left: 10rpx;
}

.pick-initial {
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--brand-soft);
  color: var(--brand-dark);
  font-size: 32rpx;
  font-weight: 700;
}

.pick-edit {
  margin-left: 16rpx;
  font-size: 23rpx;
  color: var(--ink-3);
}

.pick-add {
  margin-left: 16rpx;
  font-size: 36rpx;
  font-weight: 700;
  color: var(--brand);
}

.pick-diff {
  margin-left: 16rpx;
  font-size: 22rpx;
  font-weight: 700;
  color: var(--brand-dark);
}

.pick-diff.up {
  color: var(--amber);
}

.insp {
  padding: 20rpx 0;
  border-top: 1px solid var(--line);
  display: flex;
  flex-direction: column;
}

.insp-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.insp-kcal {
  font-size: 22rpx;
  font-weight: 700;
  color: var(--ink-2);
}

.insp-title {
  margin-top: 8rpx;
  font-size: 26rpx;
  font-weight: 700;
}

.guide {
  padding: 20rpx 0;
  border-top: 1px solid var(--line);
}

.guide-scene {
  display: block;
  margin-bottom: 10rpx;
  font-size: 26rpx;
  font-weight: 700;
}

.light {
  display: flex;
  gap: 12rpx;
  padding: 12rpx 16rpx;
  margin-bottom: 8rpx;
  border-radius: var(--r-sm);
  font-size: 22rpx;
  line-height: 1.5;
}

.light-tag {
  font-weight: 700;
  flex-shrink: 0;
}

.light-green {
  background: var(--brand-soft);
  color: var(--brand-dark);
}

.light-amber {
  background: var(--amber-soft);
  color: var(--amber);
}

.light-red {
  background: var(--red-soft);
  color: var(--red);
}

.rescue-field {
  display: flex;
  justify-content: space-between;
  font-size: 24rpx;
  color: var(--ink-2);
}

.rescue-kcal {
  font-weight: 700;
  color: var(--ink-1);
}

.steps {
  padding: 20rpx 24rpx;
  border-radius: var(--r-lg);
  background: var(--bg-subtle);
}

.steps-title {
  display: block;
  margin-bottom: 12rpx;
  font-size: 25rpx;
  font-weight: 700;
}

.step {
  display: flex;
  gap: 12rpx;
  margin-bottom: 10rpx;
  font-size: 23rpx;
  line-height: 1.5;
  color: var(--ink-2);
}

.step-no {
  font-weight: 700;
  color: var(--brand-dark);
}
</style>
