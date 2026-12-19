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
import AppIcon from '@/components/AppIcon.vue'
import BottomSheet from '@/components/BottomSheet.vue'
import ProgressRing from '@/components/ProgressRing.vue'
import ScaleRuler from '@/components/ScaleRuler.vue'
import {
  DIET_GRADE_TONES,
  DIET_STATUS_TONES,
  FOOD_CATEGORY_OPTIONS,
  WEEKDAY_LABELS,
} from '@/constants/labels'
import { FOOD_IMAGE_CODES } from '@/constants/foods'
import type { IconName } from '@/constants/icons'
import { PALETTE } from '@/constants/palette'
import { ROUTES, TAB_ROUTES } from '@/constants/routes'
import { showError } from '@/utils/feedback'
import { macroCells } from '@/utils/nutrition'

/**
 * 饮食：本周每天的餐单与评分。没有调整过的日子是方案推荐餐单，任何调整都会把当天整体保存。
 * 评分、把关提醒、换菜克重、对冲建议都由后端领域层算好下发，页面只负责展示和交互。
 * 主界面只留评分、总量和四餐；评分明细、份量、换菜、删除都在底部弹层里完成。
 */

type SheetKind =
  | 'add'
  | 'swap'
  | 'inspiration'
  | 'copy'
  | 'guide'
  | 'rescue'
  | 'portion'
  | 'score'

/** 蛋白、碳水、脂肪、纤维的配色，顺序与 macroCells 一致. */
const MACRO_COLORS = ['var(--c-protein)', 'var(--c-carbs)', 'var(--c-fat)', 'var(--c-fiber)']

const ALERT_ICONS: Record<DietAlertLevel, IconName> = {
  RED: 'info',
  AMBER: 'info',
  GREEN: 'check',
  INFO: 'info',
}

const ALERT_COLORS: Record<DietAlertLevel, string> = {
  RED: PALETTE.red,
  AMBER: PALETTE.amber,
  GREEN: PALETTE.brand,
  INFO: PALETTE.ink3,
}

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
/** 加载失败（网络或服务冷启动超时）：显示重试，而不是留一片空白. */
const failed = ref(false)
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

/** 营养素总量对目标：按统一配色展示，比例只用于画进度. */
const macroRows = computed(() => {
  const e = evaluation.value
  const t = targets.value
  if (!e || !t) {
    return []
  }
  return [
    { label: '蛋白', value: e.totals.proteinG, target: t.proteinG, color: MACRO_COLORS[0] },
    { label: '碳水', value: e.totals.carbsG, target: t.carbsG, color: MACRO_COLORS[1] },
    { label: '脂肪', value: e.totals.fatG, target: t.fatG, color: MACRO_COLORS[2] },
    { label: '纤维', value: e.totals.fiberG, target: t.fiberG, color: MACRO_COLORS[3] },
  ]
})

const gradeTone = computed(() => DIET_GRADE_TONES[evaluation.value?.grade ?? '-'])

/** 主界面只显示后端排在最前的一条提醒，其余在评分详情里. */
const topAlert = computed(() => evaluation.value?.alerts[0] ?? null)
const moreAlerts = computed(() => Math.max(0, (evaluation.value?.alerts.length ?? 0) - 1))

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
      return `换掉 ${swapTarget.value?.item.foodName ?? ''}`
    case 'inspiration':
      return '灵感换餐'
    case 'copy':
      return '复制这天的餐单到'
    case 'guide':
      return '外食点单指南'
    case 'rescue':
      return '大餐对冲'
    case 'score':
      return '评分详情'
    case 'portion':
      return portion.value?.foodName ?? ''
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
  failed.value = false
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
    failed.value = true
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

/** 加减按钮：克重每次 1g，份量每次半份. */
function stepPortion(direction: 1 | -1): void {
  if (portionTab.value === 'grams') {
    onGramsChange(portionGrams.value + direction)
  } else {
    onUnitsChange(portionUnits.value + direction * UNIT_STEP)
  }
}

/** 从份量弹层换掉当前食材. */
function swapCurrentItem(): void {
  const target = portion.value
  const item = target && day.value?.meals.find((meal) => meal.slot === target.slot)?.items[target.index]
  if (!target || !item) {
    return
  }
  resetPortion()
  openSwap(target.slot, target.index, item)
}

/** 从份量弹层删除当前食材. */
async function removeCurrentItem(): Promise<void> {
  const target = portion.value
  if (!target) {
    return
  }
  const removed = await saveMeals((meals) => {
    mealOf(meals, target.slot).items.splice(target.index, 1)
  }, `已删除 ${target.foodName}`)
  if (removed) {
    closeSheet()
  }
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

function setPortionMode(mode: 'grams' | 'hand'): void {
  portionMode.value = mode
}

function openScore(): void {
  sheet.value = 'score'
}

function alertIcon(level: DietAlertLevel): IconName {
  return ALERT_ICONS[level]
}

function alertColor(level: DietAlertLevel): string {
  return ALERT_COLORS[level]
}

function itemsText(inspiration: MealInspirationVo): string {
  return inspiration.items.map((item) => `${item.foodName}${item.grams}g`).join(' · ')
}

function shortDate(date: string): string {
  const [, month, dayOfMonth] = date.split('-').map(Number)
  return `${month}/${dayOfMonth}`
}

function dayOfMonth(date: string): number {
  return Number(date.slice(8))
}

/** 周历只显示星期的最后一个字（一、二…日）. */
function weekChar(dayOfWeek: DietDaySummaryVo['dayOfWeek']): string {
  return WEEKDAY_LABELS[dayOfWeek].slice(1)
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
    <view v-if="blocker === 'profile'" class="card empty-state">
      <view class="empty-icon">
        <AppIcon name="user" :size="60" :color="PALETTE.brand" />
      </view>
      <text class="empty-title">先建个身体档案</text>
      <text class="empty-desc">按你的代谢和目标给每天的饮食打分</text>
      <button class="btn btn-primary" @tap="goBody">去建档</button>
    </view>
    <view v-else-if="blocker === 'plan'" class="card empty-state">
      <view class="empty-icon">
        <AppIcon name="calendar" :size="60" :color="PALETTE.brand" />
      </view>
      <text class="empty-title">先选一个方案</text>
      <text class="empty-desc">启用后自动生成一周餐单，再按口味调整</text>
      <button class="btn btn-primary" @tap="goPlan">去选方案</button>
    </view>
<view v-else-if="failed" class="card empty-state">
          <view class="empty-icon">
            <AppIcon name="refresh" :size="56" :color="PALETTE.ink3" />
          </view>
          <text class="empty-title">没加载出来</text>
          <text class="empty-desc">网络不太好，点一下再试</text>
          <button class="btn btn-primary" @tap="load">重试</button>
        </view>
    <view v-else-if="loading && !week">
      <view class="skeleton sk-week" />
      <view class="skeleton sk-card" />
      <view class="skeleton sk-meal" />
    </view>

    <template v-if="week && day && evaluation && targets">
      <!-- 周历 -->
      <view class="week">
        <view
          v-for="item in week.days"
          :key="item.date"
          class="week-day"
          :class="{ on: item.date === selectedDate, today: item.today }"
          @tap="selectDay(item.date)"
        >
          <text class="week-name">{{ item.today ? '今' : weekChar(item.dayOfWeek) }}</text>
          <text class="week-date num">{{ dayOfMonth(item.date) }}</text>
          <view
            class="week-dot"
            :style="{ background: item.score > 0 ? statusTone(item.status) : 'transparent' }"
          />
        </view>
      </view>

      <!-- 总览：评分环 + 热量 + 四项营养素 -->
      <view class="card overview">
        <view class="ov-main">
          <ProgressRing :percent="evaluation.score" :size="184" :thickness="16" :color="gradeTone">
            <text class="ov-score num" :style="{ color: gradeTone }">
              {{ evaluation.score > 0 ? evaluation.score : '-' }}
            </text>
            <text class="ov-grade">{{ evaluation.grade === '-' ? '未评分' : evaluation.gradeLabel }}</text>
          </ProgressRing>
          <view class="ov-right">
            <view class="ov-kcal">
              <text class="ov-kcal-num num">{{ evaluation.totals.energyKcal }}</text>
              <text class="ov-kcal-target">/ {{ targets.targetKcal }} kcal</text>
            </view>
            <view class="bar ov-kcal-bar">
              <view
                class="bar-fill"
                :style="{
                  width: percent(evaluation.totals.energyKcal, targets.targetKcal),
                  background: statusTone(evaluation.status),
                }"
              />
            </view>
            <view class="ov-macros">
              <view v-for="row in macroRows" :key="row.label" class="ov-macro">
                <text class="ov-macro-value num">{{ row.value }}</text>
                <view class="ov-macro-bar">
                  <view class="ov-macro-fill" :style="{ width: percent(row.value, row.target), background: row.color }" />
                </view>
                <text class="ov-macro-label">{{ row.label }}</text>
              </view>
            </view>
          </view>
        </view>
        <view class="ov-foot" @tap="openScore">
          <text class="tag tag-brand">{{ targets.dietTag }}</text>
          <text class="tag" :class="{ 'tag-amber': day.customized }">{{ day.customized ? '已调整' : '方案推荐' }}</text>
          <view class="ov-more">
            <text>评分详情</text>
            <AppIcon name="chevron-right" :size="26" :color="PALETTE.ink3" />
          </view>
        </view>
      </view>

      <!-- 最重要的一条提醒 -->
      <view v-if="topAlert" class="alert" :class="`alert-${topAlert.level.toLowerCase()}`">
        <view class="alert-main" @tap="openScore">
          <AppIcon :name="alertIcon(topAlert.level)" :size="34" :color="alertColor(topAlert.level)" />
          <view class="alert-body">
            <text class="alert-title">{{ topAlert.title }}</text>
            <text class="alert-detail">{{ topAlert.detail }}</text>
          </view>
        </view>
        <button
          v-if="topAlert.fixLabel"
          class="btn btn-sm alert-fix"
          :disabled="saving"
          @tap="applyAlert(topAlert)"
        >
          {{ topAlert.fixLabel }}
        </button>
        <text v-else-if="moreAlerts > 0" class="alert-more" @tap="openScore">+{{ moreAlerts }}</text>
      </view>

      <!-- 工具 -->
      <view class="tools">
        <view class="tool" @tap="openInspiration">
          <view class="tool-icon"><AppIcon name="sparkle" :size="40" :color="PALETTE.brand" /></view>
          <text class="tool-label">灵感换餐</text>
        </view>
        <view class="tool" @tap="sheet = 'copy'">
          <view class="tool-icon"><AppIcon name="copy" :size="38" :color="PALETTE.brand" /></view>
          <text class="tool-label">复制到…</text>
        </view>
        <view class="tool" @tap="openGuide">
          <view class="tool-icon"><AppIcon name="utensils" :size="38" :color="PALETTE.brand" /></view>
          <text class="tool-label">外食指南</text>
        </view>
        <view class="tool" @tap="openRescue()">
          <view class="tool-icon"><AppIcon name="shield" :size="38" :color="PALETTE.brand" /></view>
          <text class="tool-label">大餐对冲</text>
        </view>
        <view v-if="day.customized" class="tool" @tap="confirmReset">
          <view class="tool-icon"><AppIcon name="refresh" :size="38" :color="PALETTE.brand" /></view>
          <text class="tool-label">恢复推荐</text>
        </view>
      </view>

      <!-- 四餐 -->
      <view class="section-head meals-head">
        <text class="section-title">餐单</text>
        <view class="seg seg-mini">
          <view class="seg-item" :class="{ on: portionMode === 'grams' }" @tap="setPortionMode('grams')">克重</view>
          <view class="seg-item" :class="{ on: portionMode === 'hand' }" @tap="setPortionMode('hand')">份量</view>
        </view>
      </view>

      <view v-for="meal in day.meals" :key="meal.slot" class="card meal">
        <view class="meal-head">
          <view class="meal-title">
            <text class="meal-name">{{ meal.slotLabel }}</text>
            <text class="meal-kcal">
              <text class="num meal-kcal-num">{{ meal.energyKcal }}</text> / {{ meal.budgetKcal }} kcal
            </text>
          </view>
          <view class="add-btn" @tap="openAdd(meal.slot)">
            <AppIcon name="plus" :size="30" :color="PALETTE.brand" :stroke="2.6" />
          </view>
        </view>
        <view
          v-for="(item, index) in meal.items"
          :key="`${item.foodCode}-${index}`"
          class="item"
          @tap="openItemPortion(meal.slot, index, item)"
        >
          <view v-if="!hasImage(item.foodCode)" class="thumb thumb-initial">{{ initialOf(item.foodName) }}</view>
          <image v-else class="thumb" :src="imageOf(item.foodCode)" mode="aspectFill" lazy-load />
          <view class="item-info">
            <view class="item-name-row">
              <text class="item-name">{{ item.foodName }}</text>
              <text v-if="item.warningLabel" class="item-flag flag-red">{{ item.warningLabel }}</text>
              <text v-else-if="item.highGi" class="item-flag flag-amber">高GI</text>
            </view>
            <text class="item-amount">
              {{ portionMode === 'grams' ? `${item.grams}g` : item.handPortion }}
              <text class="item-amount-sub">{{ portionMode === 'grams' ? item.handPortion : `${item.grams}g` }}</text>
            </text>
          </view>
          <text class="item-kcal">
            <text class="num">{{ item.nutrition.energyKcal }}</text>
            <text class="item-kcal-unit"> kcal</text>
          </text>
        </view>
        <view v-if="meal.items.length === 0" class="meal-empty" @tap="openAdd(meal.slot)">
          <AppIcon name="plus" :size="28" :color="PALETTE.ink3" />
          <text>添加食材</text>
        </view>
      </view>
      <text class="foot-hint">点食材可调份量、换菜或删除</text>
    </template>

    <!-- 份量：刻度尺调整，修改时可换菜或删除 -->
    <BottomSheet
      v-if="sheet === 'portion' && portion"
      :title="sheetTitle"
      :back="portion.mode === 'add'"
      :scroll="false"
      @close="closeSheet"
      @back="backToFoods"
    >
      <view class="seg portion-seg">
        <view class="seg-item" :class="{ on: portionTab === 'grams' }" @tap="switchPortionTab('grams')">按克重</view>
        <view class="seg-item" :class="{ on: portionTab === 'units' }" @tap="switchPortionTab('units')">
          按{{ portion.unit.name }}
        </view>
      </view>
      <view class="portion-value">
        <view class="step-btn" @tap="stepPortion(-1)">
          <AppIcon name="minus" :size="36" :color="PALETTE.ink1" :stroke="2.4" />
        </view>
        <view class="portion-amount">
          <text class="portion-num num">{{ portionTab === 'grams' ? portionGrams : unitsText(portionUnits) }}</text>
          <text class="portion-unit">{{ portionTab === 'grams' ? 'g' : portion.unit.name }}</text>
        </view>
        <view class="step-btn" @tap="stepPortion(1)">
          <AppIcon name="plus" :size="36" :color="PALETTE.ink1" :stroke="2.4" />
        </view>
      </view>
      <text class="portion-sub">
        <template v-if="!preview">换算中…</template>
        <template v-else-if="portionTab === 'grams'">{{ preview.handPortion }}</template>
        <template v-else>1{{ portion.unit.name }}≈{{ portion.unit.grams }}g · 共 {{ preview.grams }}g</template>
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

      <view class="nutri">
        <view class="nutri-cell nutri-kcal">
          <text class="nutri-v num">{{ preview ? preview.nutrition.energyKcal : '-' }}</text>
          <text class="nutri-k">千卡</text>
        </view>
        <view
          v-for="(cell, index) in preview ? macroCells(preview.nutrition) : []"
          :key="cell.label"
          class="nutri-cell"
        >
          <text class="nutri-v num" :style="{ color: MACRO_COLORS[index] }">{{ cell.value }}</text>
          <text class="nutri-k">{{ cell.label }}</text>
        </view>
      </view>

      <view v-if="portion.mode === 'edit'" class="btn-row portion-actions">
        <button class="btn btn-ghost" :disabled="saving" @tap="swapCurrentItem">
          <AppIcon name="swap" :size="32" :color="PALETTE.ink2" />
          <text class="btn-text">换一个</text>
        </button>
        <button class="btn btn-danger" :disabled="saving" @tap="removeCurrentItem">
          <AppIcon name="trash" :size="32" :color="PALETTE.red" />
          <text class="btn-text">删除</text>
        </button>
      </view>
      <button class="btn btn-primary btn-block portion-confirm" :disabled="saving" @tap="confirmPortion">
        {{ portion.mode === 'add' ? `加入${addSlotLabel}` : '保存' }}
      </button>
    </BottomSheet>

    <!-- 添加食材 -->
    <BottomSheet v-else-if="sheet === 'add'" :title="sheetTitle" :scroll="false" @close="closeSheet">
      <view class="search">
        <AppIcon name="search" :size="30" :color="PALETTE.ink3" />
        <input placeholder-class="input-ph" v-model="foodKeyword" class="search-input" placeholder="搜索食材" confirm-type="search" />
        <view class="search-new" @tap="openFoodEditor()">
          <AppIcon name="plus" :size="24" :color="PALETTE.brand" :stroke="2.6" />
          <text>新建</text>
        </view>
      </view>
      <scroll-view scroll-x class="filter" :show-scrollbar="false">
        <view class="filter-row">
          <view class="chip" :class="{ on: !foodCategory && !mineOnly }" @tap="filterFoods(undefined)">全部</view>
          <view class="chip" :class="{ on: mineOnly }" @tap="filterFoods(undefined, true)">我的</view>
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
      <scroll-view scroll-y class="food-list">
        <view v-for="food in filteredFoods" :key="food.code" class="pick" @tap="openFoodPortion(food)">
          <view v-if="!hasImage(food.code)" class="thumb thumb-initial">{{ initialOf(food.name) }}</view>
          <image v-else class="thumb" :src="imageOf(food.code)" mode="aspectFill" lazy-load />
          <view class="pick-info">
            <view class="pick-title">
              <text class="pick-name">{{ food.name }}</text>
              <text v-if="food.custom" class="tag tag-brand">我的</text>
            </view>
            <text class="pick-sub">{{ food.handPortion }} · {{ food.defaultGrams }}g · {{ food.defaultPortion.energyKcal }} kcal</text>
          </view>
          <view v-if="food.custom" class="pick-op" @tap.stop="openFoodEditor(food.code)">
            <AppIcon name="edit" :size="30" :color="PALETTE.ink3" />
          </view>
          <view class="pick-add" @tap.stop="addFood(food)">
            <AppIcon name="plus" :size="28" color="#ffffff" :stroke="2.8" />
          </view>
        </view>
        <view v-if="filteredFoods.length === 0" class="empty">
          {{ mineOnly && !foodKeyword ? '还没有自定义食材，点右上角“新建”' : '没有匹配的食材' }}
        </view>
      </scroll-view>
    </BottomSheet>

    <!-- 其它弹层 -->
    <BottomSheet v-else-if="sheet" :title="sheetTitle" @close="closeSheet">
      <template v-if="sheet === 'score'">
        <view class="dims">
          <view v-for="dim in evaluation?.dimensions ?? []" :key="dim.dimension" class="dim">
            <text class="dim-label">{{ dim.label }}</text>
            <view class="bar dim-bar">
              <view class="bar-fill" :style="{ width: percent(dim.score, dim.maxScore) }" />
            </view>
            <text class="dim-value"><text class="num">{{ dim.score }}</text>/{{ dim.maxScore }}</text>
          </view>
        </view>
        <view v-if="targets?.adjustmentNote" class="note note-amber sheet-note">
          <AppIcon name="info" :size="30" :color="PALETTE.amber" />
          <text>{{ targets.adjustmentNote }}</text>
        </view>
        <view
          v-for="alert in evaluation?.alerts ?? []"
          :key="alert.code"
          class="alert alert-sheet"
          :class="`alert-${alert.level.toLowerCase()}`"
        >
          <view class="alert-main">
            <AppIcon :name="alertIcon(alert.level)" :size="34" :color="alertColor(alert.level)" />
            <view class="alert-body">
              <text class="alert-title">{{ alert.title }}</text>
              <text class="alert-detail alert-detail-full">{{ alert.detail }}</text>
            </view>
          </view>
          <button v-if="alert.fixLabel" class="btn btn-sm alert-fix" :disabled="saving" @tap="applyAlert(alert)">
            {{ alert.fixLabel }}
          </button>
        </view>
      </template>

      <template v-else-if="sheet === 'swap'">
        <view v-for="option in swapOptions" :key="option.foodCode" class="pick" @tap="chooseSwap(option)">
          <view v-if="!hasImage(option.foodCode)" class="thumb thumb-initial">{{ initialOf(option.foodName) }}</view>
          <image v-else class="thumb" :src="imageOf(option.foodCode)" mode="aspectFill" lazy-load />
          <view class="pick-info">
            <text class="pick-name">{{ option.foodName }}</text>
            <text class="pick-sub">{{ option.grams }}g · {{ option.handPortion }} · {{ option.nutrition.energyKcal }} kcal</text>
          </view>
          <text class="diff" :class="{ up: option.kcalDiff > 0 }">{{ signed(option.kcalDiff) }}</text>
        </view>
        <view v-if="swapOptions.length === 0" class="empty">正在找热量相近的替换…</view>
      </template>

      <template v-else-if="sheet === 'inspiration'">
        <view
          v-for="inspiration in inspirations"
          :key="inspiration.code"
          class="insp"
          @tap="chooseInspiration(inspiration)"
        >
          <view class="insp-head">
            <text class="tag tag-brand">{{ inspiration.slotLabel }}</text>
            <text class="insp-scene">{{ inspiration.scene }}</text>
            <text class="insp-kcal"><text class="num">{{ inspiration.energyKcal }}</text> kcal</text>
          </view>
          <text class="insp-title">{{ inspiration.title }}</text>
          <text class="insp-items">{{ itemsText(inspiration) }}</text>
        </view>
        <text class="sheet-hint">选中后替换这天对应餐次的全部食材</text>
      </template>

      <template v-else-if="sheet === 'copy'">
        <view v-for="target in copyTargets" :key="target.date" class="copy-row" @tap="copyTo(target)">
          <view class="copy-day" :class="{ today: target.today }">
            <text class="copy-week">{{ target.today ? '今' : weekChar(target.dayOfWeek) }}</text>
            <text class="copy-date">{{ shortDate(target.date) }}</text>
          </view>
          <view class="pick-info">
            <text class="pick-name">{{ target.energyKcal }} / {{ target.targetKcal }} kcal</text>
            <text class="pick-sub">{{ target.customized ? '已调整' : '方案推荐' }}</text>
          </view>
          <AppIcon name="chevron-right" :size="30" :color="PALETTE.ink4" />
        </view>
        <text class="sheet-hint">目标日原有餐单会被覆盖，可随时恢复方案推荐</text>
      </template>

      <template v-else-if="sheet === 'guide'">
        <view v-for="guide in guides" :key="guide.scene" class="guide">
          <text class="guide-scene">{{ guide.scene }}</text>
          <view class="light">
            <view class="light-dot light-green" />
            <text class="light-text">{{ guide.recommended }}</text>
          </view>
          <view class="light">
            <view class="light-dot light-amber" />
            <text class="light-text">{{ guide.moderate }}</text>
          </view>
          <view class="light">
            <view class="light-dot light-red" />
            <text class="light-text">{{ guide.avoid }}</text>
          </view>
        </view>
      </template>

      <template v-else-if="sheet === 'rescue'">
        <view class="rescue-head">
          <text class="rescue-label">这顿大约多吃了</text>
          <text class="rescue-kcal"><text class="num">+{{ rescue?.excessKcal ?? rescueKcal }}</text> kcal</text>
        </view>
        <slider
          :min="RESCUE_MIN"
          :max="RESCUE_MAX"
          :step="RESCUE_STEP"
          :value="rescueKcal"
          :active-color="PALETTE.brand"
          block-size="24"
          @change="onRescueChange"
        />
        <template v-if="rescue">
          <view class="note note-brand rescue-note">
            <AppIcon name="heart" :size="32" :color="PALETTE.brand" />
            <text>{{ rescue.reassurance }}</text>
          </view>
          <view v-for="(step, index) in rescue.steps" :key="index" class="step">
            <text class="step-no num">{{ index + 1 }}</text>
            <text class="step-text">{{ step }}</text>
          </view>
        </template>
      </template>
    </BottomSheet>
  </view>
</template>

<style scoped>
/* 周历 */
.week {
  display: flex;
  justify-content: space-between;
  margin: 4rpx 0 24rpx;
}

.week-day {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 84rpx;
  padding: 14rpx 0 12rpx;
  border-radius: 28rpx;
}

.week-name {
  font-size: 22rpx;
  color: var(--ink-3);
}

.week-date {
  margin-top: 4rpx;
  font-size: 32rpx;
  color: var(--ink-1);
}

.week-dot {
  width: 10rpx;
  height: 10rpx;
  margin-top: 8rpx;
  border-radius: 50%;
}

.week-day.today .week-name {
  font-weight: 700;
  color: var(--brand);
}

.week-day.on {
  background: var(--ink-1);
}

.week-day.on .week-name,
.week-day.on .week-date {
  color: #ffffff;
}

/* 总览 */
.overview {
  padding: 32rpx 32rpx 24rpx;
}

.ov-main {
  display: flex;
  align-items: center;
  gap: 36rpx;
}

.ov-score {
  font-size: 60rpx;
  line-height: 1.05;
}

.ov-grade {
  margin-top: 2rpx;
  font-size: 21rpx;
  color: var(--ink-3);
}

.ov-right {
  flex: 1;
  min-width: 0;
}

.ov-kcal-num {
  font-size: 44rpx;
  color: var(--ink-1);
}

.ov-kcal-target {
  margin-left: 8rpx;
  font-size: 22rpx;
  color: var(--ink-3);
}

.ov-kcal-bar {
  margin-top: 12rpx;
}

.ov-macros {
  display: flex;
  gap: 16rpx;
  margin-top: 24rpx;
}

.ov-macro {
  flex: 1;
  min-width: 0;
}

.ov-macro-value {
  display: block;
  font-size: 26rpx;
  color: var(--ink-1);
}

.ov-macro-bar {
  height: 8rpx;
  margin: 8rpx 0 6rpx;
  border-radius: 8rpx;
  background: var(--bg-muted);
  overflow: hidden;
}

.ov-macro-fill {
  height: 100%;
  border-radius: 8rpx;
}

.ov-macro-label {
  font-size: 21rpx;
  color: var(--ink-3);
}

.ov-foot {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-top: 24rpx;
  padding-top: 20rpx;
  border-top: 1px solid var(--line);
}

.ov-more {
  display: flex;
  align-items: center;
  margin-left: auto;
  font-size: 24rpx;
  color: var(--ink-3);
}

/* 提醒 */
.alert {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-bottom: 24rpx;
  padding: 22rpx 24rpx;
  border-radius: var(--r-lg);
  background: var(--bg-card);
}

.alert-main {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: flex-start;
  gap: 16rpx;
}

.alert-body {
  flex: 1;
  min-width: 0;
}

.alert-title {
  display: block;
  font-size: 26rpx;
  font-weight: 700;
}

.alert-detail {
  display: block;
  margin-top: 2rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 23rpx;
  opacity: 0.85;
}

.alert-detail-full {
  white-space: normal;
}

.alert-red {
  background: var(--red-soft);
  color: var(--red);
}

.alert-amber {
  background: var(--amber-soft);
  color: var(--amber);
}

.alert-green {
  background: var(--brand-soft);
  color: var(--brand-dark);
}

.alert-info {
  background: var(--bg-subtle);
  color: var(--ink-2);
}

.alert-fix {
  flex: none;
  background: #ffffff;
  color: var(--ink-1);
}

.alert-more {
  flex: none;
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.7);
  font-size: 22rpx;
  font-weight: 700;
}

/* 工具 */
.tools {
  display: flex;
  justify-content: space-between;
  padding: 8rpx 8rpx 0;
}

.tool {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 120rpx;
}

.tool-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 96rpx;
  height: 96rpx;
  border-radius: 32rpx;
  background: var(--bg-card);
  box-shadow: var(--shadow-card);
}

.tool-label {
  margin-top: 12rpx;
  font-size: 22rpx;
  color: var(--ink-2);
}

/* 四餐 */
.meals-head {
  margin-top: 44rpx;
}

.seg-mini {
  width: 240rpx;
  padding: 4rpx;
}

.seg-mini .seg-item {
  height: 52rpx;
  font-size: 23rpx;
}

.meal {
  padding: 28rpx 28rpx 12rpx;
}

.meal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8rpx;
}

.meal-title {
  display: flex;
  align-items: baseline;
  gap: 16rpx;
}

.meal-name {
  font-size: 32rpx;
  font-weight: 700;
}

.meal-kcal {
  font-size: 22rpx;
  color: var(--ink-3);
}

.meal-kcal-num {
  font-size: 28rpx;
  color: var(--ink-1);
}

.add-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60rpx;
  height: 60rpx;
  border-radius: 50%;
  background: var(--brand-soft);
}

.item {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 16rpx 0;
}

.thumb {
  flex: none;
  width: 84rpx;
  height: 84rpx;
  border-radius: 22rpx;
  background: var(--bg-subtle);
}

.thumb-initial {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32rpx;
  font-weight: 700;
  color: var(--brand-dark);
  background: var(--brand-soft);
}

.item-info {
  flex: 1;
  min-width: 0;
}

.item-name-row {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.item-name {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 28rpx;
  font-weight: 600;
}

.item-flag {
  flex: none;
  padding: 0 8rpx;
  border-radius: 6rpx;
  font-size: 19rpx;
  font-weight: 600;
}

.flag-red {
  background: var(--red-soft);
  color: var(--red);
}

.flag-amber {
  background: var(--amber-soft);
  color: var(--amber);
}

.item-amount {
  display: block;
  margin-top: 4rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.item-amount-sub {
  margin-left: 8rpx;
  font-weight: 400;
  color: var(--ink-3);
}

.item-kcal {
  flex: none;
  font-size: 30rpx;
  color: var(--ink-1);
}

.item-kcal-unit {
  font-size: 20rpx;
  color: var(--ink-3);
}

.meal-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  height: 96rpx;
  margin: 8rpx 0 16rpx;
  border: 2rpx dashed var(--line-strong);
  border-radius: var(--r-lg);
  font-size: 25rpx;
  color: var(--ink-3);
}

.foot-hint {
  display: block;
  margin-top: 8rpx;
  text-align: center;
  font-size: 22rpx;
  color: var(--ink-4);
}

/* 份量弹层 */
.portion-seg {
  margin: 8rpx 0 12rpx;
}

.portion-value {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16rpx;
}

.step-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 88rpx;
  height: 88rpx;
  border-radius: 50%;
  background: var(--bg-subtle);
}

.portion-amount {
  display: flex;
  align-items: baseline;
  justify-content: center;
}

.portion-num {
  font-size: 88rpx;
  color: var(--ink-1);
}

.portion-unit {
  margin-left: 8rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.portion-sub {
  display: block;
  text-align: center;
  font-size: 24rpx;
  color: var(--ink-3);
}

.nutri {
  display: flex;
  margin-top: 20rpx;
  padding: 20rpx 0;
  border-radius: var(--r-lg);
  background: var(--bg-subtle);
}

.nutri-cell {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.nutri-kcal {
  border-right: 1px solid var(--line-strong);
}

.nutri-v {
  font-size: 30rpx;
  color: var(--ink-1);
}

.nutri-k {
  margin-top: 2rpx;
  font-size: 21rpx;
  color: var(--ink-3);
}

.portion-actions {
  margin-top: 24rpx;
}

.btn-text {
  margin-left: 10rpx;
}

.portion-confirm {
  margin-top: 20rpx;
}

/* 添加食材 */
.search {
  display: flex;
  align-items: center;
  gap: 16rpx;
  height: 80rpx;
  padding: 0 12rpx 0 28rpx;
  border-radius: 999rpx;
  background: var(--bg-subtle);
}

.search-input {
  flex: 1;
  height: 80rpx;
  background: transparent;
  font-size: 28rpx;
}

.search-new {
  display: flex;
  align-items: center;
  gap: 4rpx;
  height: 60rpx;
  padding: 0 20rpx;
  border-radius: 999rpx;
  background: #ffffff;
  font-size: 24rpx;
  font-weight: 600;
  color: var(--brand-dark);
}

.filter {
  margin: 20rpx 0 8rpx;
  white-space: nowrap;
}

.filter-row {
  display: inline-flex;
  gap: 12rpx;
}

.filter-row .chip {
  flex: none;
  height: 56rpx;
  padding: 0 24rpx;
  font-size: 24rpx;
}

.food-list {
  height: 56vh;
}

.pick {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 18rpx 0;
  border-bottom: 1px solid var(--line);
}

.pick-info {
  flex: 1;
  min-width: 0;
}

.pick-title {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.pick-name {
  font-size: 28rpx;
  font-weight: 600;
  color: var(--ink-1);
}

.pick-sub {
  display: block;
  margin-top: 4rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 23rpx;
  color: var(--ink-3);
}

.pick-op {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60rpx;
  height: 60rpx;
}

.pick-add {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56rpx;
  height: 56rpx;
  border-radius: 50%;
  background: var(--brand);
}

.diff {
  flex: none;
  min-width: 80rpx;
  padding: 6rpx 14rpx;
  border-radius: 999rpx;
  text-align: center;
  font-size: 23rpx;
  font-weight: 700;
  background: var(--brand-soft);
  color: var(--brand-dark);
}

.diff.up {
  background: var(--amber-soft);
  color: var(--amber);
}

/* 评分详情 */
.dims {
  padding: 8rpx 0 16rpx;
}

.dim {
  display: flex;
  align-items: center;
  gap: 20rpx;
  height: 64rpx;
}

.dim-label {
  width: 96rpx;
  font-size: 25rpx;
  color: var(--ink-2);
}

.dim-bar {
  flex: 1;
}

.dim-value {
  width: 80rpx;
  text-align: right;
  font-size: 22rpx;
  color: var(--ink-3);
}

.sheet-note {
  margin-bottom: 20rpx;
}

.alert-sheet {
  margin-bottom: 16rpx;
}

/* 灵感 */
.insp {
  margin-bottom: 20rpx;
  padding: 24rpx;
  border-radius: var(--r-lg);
  background: var(--bg-subtle);
}

.insp-head {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.insp-scene {
  font-size: 23rpx;
  color: var(--ink-3);
}

.insp-kcal {
  margin-left: auto;
  font-size: 22rpx;
  color: var(--ink-3);
}

.insp-title {
  display: block;
  margin-top: 12rpx;
  font-size: 29rpx;
  font-weight: 700;
}

.insp-items {
  display: block;
  margin-top: 6rpx;
  font-size: 23rpx;
  line-height: 1.6;
  color: var(--ink-2);
}

.sheet-hint {
  display: block;
  padding: 12rpx 0 8rpx;
  text-align: center;
  font-size: 22rpx;
  color: var(--ink-3);
}

/* 复制 */
.copy-row {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: 18rpx 0;
  border-bottom: 1px solid var(--line);
}

.copy-day {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 88rpx;
  height: 88rpx;
  border-radius: 24rpx;
  background: var(--bg-subtle);
}

.copy-day.today {
  background: var(--brand-soft);
}

.copy-week {
  font-size: 28rpx;
  font-weight: 700;
}

.copy-date {
  font-size: 19rpx;
  color: var(--ink-3);
}

/* 外食指南 */
.guide {
  margin-bottom: 20rpx;
  padding: 24rpx;
  border-radius: var(--r-lg);
  background: var(--bg-subtle);
}

.guide-scene {
  display: block;
  margin-bottom: 8rpx;
  font-size: 28rpx;
  font-weight: 700;
}

.light {
  display: flex;
  align-items: flex-start;
  gap: 16rpx;
  padding: 8rpx 0;
}

.light-dot {
  flex: none;
  width: 16rpx;
  height: 16rpx;
  margin-top: 12rpx;
  border-radius: 50%;
}

.light-green {
  background: var(--brand);
}

.light-amber {
  background: var(--amber);
}

.light-red {
  background: var(--red);
}

.light-text {
  font-size: 25rpx;
  line-height: 1.6;
  color: var(--ink-2);
}

/* 大餐对冲 */
.rescue-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding: 8rpx 4rpx 0;
}

.rescue-label {
  font-size: 26rpx;
  color: var(--ink-2);
}

.rescue-kcal {
  font-size: 24rpx;
  color: var(--amber);
}

.rescue-kcal .num {
  font-size: 48rpx;
}

.rescue-note {
  margin: 12rpx 0 20rpx;
}

.step {
  display: flex;
  align-items: flex-start;
  gap: 20rpx;
  padding: 14rpx 0;
}

.step-no {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  background: var(--ink-1);
  font-size: 24rpx;
  color: #ffffff;
}

.step-text {
  flex: 1;
  font-size: 26rpx;
  line-height: 1.6;
  color: var(--ink-1);
}

/* 加载骨架 */
.sk-week {
  height: 120rpx;
  margin-bottom: 24rpx;
}

.sk-card {
  height: 300rpx;
  margin-bottom: 24rpx;
}

.sk-meal {
  height: 360rpx;
}
</style>
