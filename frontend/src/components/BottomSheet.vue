<script setup lang="ts">
import AppIcon from '@/components/AppIcon.vue'
import { PALETTE } from '@/constants/palette'

/**
 * 底部弹层：页面的细节、表单和二级操作都收在这里，主界面只留关键信息。
 * 内容超出时在弹层内滚动；需要固定在底部的按钮放在 footer 插槽。
 */

withDefaults(
  defineProps<{
    title?: string
    /** 显示左上角返回，用于弹层内的二级步骤. */
    back?: boolean
    /** 内容区可滚动；内含横向滑动组件（如刻度尺）时关闭. */
    scroll?: boolean
    /** 有 footer 插槽内容时置为 true. */
    footer?: boolean
  }>(),
  { title: '', back: false, scroll: true, footer: false },
)

const emit = defineEmits<{ close: []; back: [] }>()
</script>

<template>
  <view class="sheet-mask" @tap="emit('close')">
    <view class="sheet" @tap.stop>
      <view class="sheet-grip" />
      <view class="sheet-head">
        <view v-if="back" class="sheet-icon" @tap="emit('back')">
          <AppIcon name="chevron-left" :size="36" :color="PALETTE.ink1" />
        </view>
        <text class="sheet-title">{{ title }}</text>
        <view class="sheet-icon" @tap="emit('close')">
          <AppIcon name="close" :size="30" :color="PALETTE.ink2" />
        </view>
      </view>
      <scroll-view v-if="scroll" scroll-y class="sheet-body">
        <slot />
      </scroll-view>
      <view v-else class="sheet-static">
        <slot />
      </view>
      <view v-if="footer" class="sheet-foot">
        <slot name="footer" />
      </view>
    </view>
  </view>
</template>

<style scoped>
.sheet-mask {
  position: fixed;
  left: 0;
  right: 0;
  top: var(--window-top, 0px);
  bottom: var(--window-bottom, 0px);
  z-index: 100;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  background: rgba(15, 23, 42, 0.42);
  animation: mask-in 0.2s ease;
}

.sheet {
  display: flex;
  flex-direction: column;
  max-height: 86vh;
  padding: 0 32rpx 40rpx;
  border-radius: var(--r-2xl) var(--r-2xl) 0 0;
  background: var(--bg-card);
  animation: sheet-up 0.26s cubic-bezier(0.2, 0.8, 0.2, 1);
}

.sheet-grip {
  align-self: center;
  width: 72rpx;
  height: 8rpx;
  margin: 16rpx 0 8rpx;
  border-radius: 8rpx;
  background: var(--bg-muted);
}

.sheet-head {
  display: flex;
  align-items: center;
  gap: 12rpx;
  min-height: 88rpx;
}

.sheet-title {
  flex: 1;
  font-size: 32rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.sheet-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60rpx;
  height: 60rpx;
  border-radius: 50%;
  background: var(--bg-subtle);
}

.sheet-body {
  max-height: 64vh;
}

.sheet-static {
  padding-top: 8rpx;
}

.sheet-foot {
  padding-top: 24rpx;
}

@keyframes mask-in {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

@keyframes sheet-up {
  from {
    transform: translateY(100%);
  }
  to {
    transform: translateY(0);
  }
}
</style>
