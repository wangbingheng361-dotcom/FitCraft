<script setup lang="ts">
import { computed } from 'vue'

/** 一张图集供封面和缩略图复用。自定义、历史方案和未配图的模板使用器材图。 */
const props = defineProps<{ code?: string | null; compact?: boolean }>()
const frames: Record<string, number> = {
  plan_foundation: 0,
  plan_short_cut: 1,
  plan_balanced_cut: 2,
  plan_home_strength: 3,
  plan_split_gain: 4,
}
const frame = computed(() => frames[props.code ?? ''] ?? 5)
</script>

<template>
  <view class="cover-art" :class="{ compact }">
    <view class="crop">
      <image
        src="/static/plan/covers.jpg"
        mode="scaleToFill"
        class="photo"
        :class="{ right: frame % 2, middle: frame === 2 || frame === 3, bottom: frame >= 4 }"
      />
    </view>
    <view v-if="!compact" class="shade" />
  </view>
</template>

<style scoped>
.cover-art, .crop, .shade, .photo {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}
.cover-art {
  overflow: hidden;
  background: var(--ink-1);
  pointer-events: none;
}
/* 2 列 3 行，向内留出拼接边缘。窄缩略图以人物为中心。 */
.compact .crop {
  width: 138%;
  left: -34%;
}
.photo {
  width: 202%;
  height: 304%;
  left: -0.5%;
  top: -0.6%;
}
.photo.right { left: -101.5%; }
.photo.middle { top: -102%; }
.photo.bottom { top: -203.4%; }
.shade {
  background: linear-gradient(90deg, var(--plan-shade), transparent 85%),
    linear-gradient(0deg, var(--plan-shade), transparent 55%);
}
</style>
