<script setup lang="ts">
import { computed } from 'vue'

/**
 * 环形进度：用锥形渐变画环，中间放插槽内容。比例由调用方按后端给出的数值传入，组件只负责画。
 */

const props = withDefaults(
  defineProps<{
    /** 0~100，超出按 100 画. */
    percent: number
    /** 直径 rpx. */
    size?: number
    /** 环宽 rpx. */
    thickness?: number
    color?: string
    track?: string
    /** 环内底色，需与所在卡片一致. */
    inner?: string
  }>(),
  {
    size: 200,
    thickness: 20,
    color: 'var(--brand)',
    track: 'var(--bg-muted)',
    inner: 'var(--bg-card)',
  },
)

const ringStyle = computed(() => {
  const p = Math.max(0, Math.min(100, props.percent))
  return (
    `width:${props.size}rpx;height:${props.size}rpx;` +
    `background:conic-gradient(${props.color} 0 ${p}%, ${props.track} ${p}% 100%);`
  )
})

const innerStyle = computed(
  () =>
    `top:${props.thickness}rpx;left:${props.thickness}rpx;` +
    `right:${props.thickness}rpx;bottom:${props.thickness}rpx;background:${props.inner};`,
)
</script>

<template>
  <view class="ring" :style="ringStyle">
    <view class="ring-inner" :style="innerStyle">
      <slot />
    </view>
  </view>
</template>

<style scoped>
.ring {
  position: relative;
  flex: none;
  border-radius: 50%;
}

.ring-inner {
  position: absolute;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}
</style>
