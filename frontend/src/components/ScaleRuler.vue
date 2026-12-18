<script setup lang="ts">
import { computed, getCurrentInstance, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'

/**
 * 横向刻度尺：左右滑动选数，中间指针对准的刻度即当前值（min + n × step），停手后吸附到最近的刻度。
 * 只把滑动距离换成刻度，不做任何业务换算；上下限、步长由调用方按后端给出的范围传入。
 * 刻度几何用 px 而不是 rpx：滑动位置以 px 计，rpx 换算取整会在上千个刻度上累积成明显误差。
 */

const props = withDefaults(
  defineProps<{
    modelValue: number
    min: number
    max: number
    step: number
    /** 每隔多少个刻度标一个数字. */
    labelEvery: number
    /** 相邻刻度的间距 px. */
    tickPx?: number
  }>(),
  { tickPx: 8 },
)

const emit = defineEmits<{ 'update:modelValue': [value: number] }>()

interface ScrollEvent {
  detail: { scrollLeft: number }
}

/** 一段刻度：起点画长或短刻度，段内的短刻度用背景平铺，减少节点数. */
interface Segment {
  /** 起点的刻度序号. */
  index: number
  value: number
  /** 到下一段起点的刻度间隔数；末端为 0. */
  span: number
  major: boolean
}

/** 停止滑动多久后吸附到最近的刻度 ms. */
const SETTLE_MS = 150

const instance = getCurrentInstance()
const viewWidth = ref(0)
const scrollLeft = ref(0)
const animated = ref(false)
let current = props.modelValue
let settleTimer: ReturnType<typeof setTimeout> | undefined

const tickCount = computed(() => Math.round((props.max - props.min) / props.step))

const segments = computed<Segment[]>(() => {
  const list: Segment[] = []
  for (let index = 0; index <= tickCount.value; index++) {
    const major = isMajor(index)
    if (index === 0 || major || index === tickCount.value) {
      list.push({ index, value: valueAt(index), span: 0, major })
    }
    if (index < tickCount.value) {
      list[list.length - 1].span++
    }
  }
  return list
})

const spacerStyle = computed(() => ({ width: `${viewWidth.value / 2}px` }))

watch(
  () => props.modelValue,
  (value) => {
    if (value !== current) {
      current = value
      scrollTo(indexOf(value))
    }
  },
)

onMounted(() => {
  uni
    .createSelectorQuery()
    .in(instance?.proxy)
    .select('.ruler')
    .boundingClientRect((rect) => {
      viewWidth.value = (rect as UniApp.NodeInfo | null)?.width ?? 0
      nextTick(() => {
        scrollTo(indexOf(props.modelValue))
        setTimeout(() => {
          animated.value = true
        }, 50)
      })
    })
    .exec()
})

onUnmounted(() => clearTimeout(settleTimer))

function valueAt(index: number): number {
  return Math.round((props.min + index * props.step) * 100) / 100
}

function indexOf(value: number): number {
  const index = Math.round((value - props.min) / props.step)
  return Math.min(tickCount.value, Math.max(0, index))
}

function isMajor(index: number): boolean {
  const ratio = valueAt(index) / (props.step * props.labelEvery)
  return Math.abs(ratio - Math.round(ratio)) < 1e-6
}

function label(value: number): string {
  return Number.isInteger(value) ? String(value) : value.toFixed(1)
}

/** scroll-left 只在绑定值变化时生效：与上次相同就错开 0.01px，保证一定会滚动. */
function scrollTo(index: number): void {
  const target = index * props.tickPx
  scrollLeft.value = scrollLeft.value === target ? target + 0.01 : target
}

function onScroll(event: ScrollEvent): void {
  const offset = event.detail.scrollLeft
  const index = Math.min(tickCount.value, Math.max(0, Math.round(offset / props.tickPx)))
  const value = valueAt(index)
  if (value !== current) {
    current = value
    emit('update:modelValue', value)
  }
  clearTimeout(settleTimer)
  settleTimer = setTimeout(() => {
    if (Math.abs(offset - index * props.tickPx) > 0.5) {
      scrollTo(index)
    }
  }, SETTLE_MS)
}
</script>

<template>
  <view class="ruler">
    <scroll-view
      class="ruler-scroll"
      scroll-x
      :scroll-left="scrollLeft"
      :scroll-with-animation="animated"
      :show-scrollbar="false"
      :enhanced="true"
      :bounces="false"
      @scroll="onScroll"
    >
      <view class="track">
        <view class="spacer" :style="spacerStyle" />
        <view
          v-for="segment in segments"
          :key="segment.index"
          class="segment"
          :style="{ width: `${segment.span * tickPx}px`, backgroundSize: `${tickPx}px 14px` }"
        >
          <view class="tick" :class="{ major: segment.major }" />
          <text v-if="segment.major" class="tick-label">{{ label(segment.value) }}</text>
        </view>
        <view class="spacer" :style="spacerStyle" />
      </view>
    </scroll-view>
    <view class="pointer" />
    <view class="fade fade-left" />
    <view class="fade fade-right" />
  </view>
</template>

<style scoped>
.ruler {
  position: relative;
  height: 60px;
}

.ruler-scroll {
  width: 100%;
  height: 60px;
  white-space: nowrap;
}

.track {
  display: inline-flex;
  align-items: flex-start;
  height: 60px;
}

.spacer {
  flex-shrink: 0;
  height: 1px;
}

/* 段内短刻度：每个刻度间距平铺一条 1px 竖线，间距由行内 background-size 与 tickPx 保持一致 */
.segment {
  position: relative;
  flex-shrink: 0;
  height: 60px;
  background-image: linear-gradient(90deg, var(--line-strong) 1px, transparent 1px);
  background-repeat: repeat-x;
  background-position: left top;
}

.tick {
  position: absolute;
  left: 0;
  top: 0;
  width: 1px;
  height: 14px;
  background: var(--line-strong);
}

.tick.major {
  width: 2px;
  height: 26px;
  background: var(--ink-3);
}

.tick-label {
  position: absolute;
  left: 0;
  top: 32px;
  transform: translateX(-50%);
  font-size: 22rpx;
  color: var(--ink-3);
  white-space: nowrap;
}

.pointer {
  position: absolute;
  left: 50%;
  top: 0;
  width: 3px;
  height: 34px;
  margin-left: -1px;
  border-radius: 2px;
  background: var(--brand);
  pointer-events: none;
}

.fade {
  position: absolute;
  top: 0;
  bottom: 0;
  width: 64rpx;
  pointer-events: none;
}

.fade-left {
  left: 0;
  background: linear-gradient(90deg, var(--bg-card), rgba(255, 255, 255, 0));
}

.fade-right {
  right: 0;
  background: linear-gradient(270deg, var(--bg-card), rgba(255, 255, 255, 0));
}
</style>
