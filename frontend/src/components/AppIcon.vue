<script setup lang="ts">
import { computed } from 'vue'
import { ICON_PATHS, type IconName } from '@/constants/icons'
import { PALETTE } from '@/constants/palette'

/**
 * 线性图标：24×24 的描边路径拼成 SVG，以 base64 数据地址交给 image 组件，颜色由参数传入。
 * 小程序的 image 不读取 CSS 变量，颜色取 constants/palette.ts 里的色值。
 */

/** 实心绘制的图标. */
const FILLED: ReadonlySet<IconName> = new Set<IconName>(['play'])

const props = withDefaults(
  defineProps<{
    name: IconName
    /** 边长 rpx. */
    size?: number
    color?: string
    /** 描边粗细（24 网格单位）. */
    stroke?: number
  }>(),
  { size: 40, color: PALETTE.ink2, stroke: 2 },
)

const BASE64_CHARS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/'

/** 小程序没有 btoa；SVG 文本只含 ASCII，按字节编码即可. */
function toBase64(text: string): string {
  let out = ''
  for (let i = 0; i < text.length; i += 3) {
    const a = text.charCodeAt(i)
    const b = i + 1 < text.length ? text.charCodeAt(i + 1) : NaN
    const c = i + 2 < text.length ? text.charCodeAt(i + 2) : NaN
    const triple = (a << 16) | ((b || 0) << 8) | (c || 0)
    out += BASE64_CHARS[(triple >> 18) & 63] + BASE64_CHARS[(triple >> 12) & 63]
    out += Number.isNaN(b) ? '=' : BASE64_CHARS[(triple >> 6) & 63]
    out += Number.isNaN(c) ? '=' : BASE64_CHARS[triple & 63]
  }
  return out
}

const src = computed(() => {
  const filled = FILLED.has(props.name)
  const paint = filled
    ? `fill="${props.color}" stroke="${props.color}" stroke-width="1.5"`
    : `fill="none" stroke="${props.color}" stroke-width="${props.stroke}"`
  const svg =
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" ${paint} ` +
    `stroke-linecap="round" stroke-linejoin="round"><path d="${ICON_PATHS[props.name]}"/></svg>`
  return `data:image/svg+xml;base64,${toBase64(svg)}`
})

const style = computed(() => `width:${props.size}rpx;height:${props.size}rpx;`)
</script>

<template>
  <image class="app-icon" :src="src" :style="style" mode="aspectFit" />
</template>

<style scoped>
.app-icon {
  display: block;
  flex: none;
}
</style>
