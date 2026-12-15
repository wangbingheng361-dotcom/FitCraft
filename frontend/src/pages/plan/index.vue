<script setup lang="ts">
/** 方案中心占位页：列出原型中已设计、后端尚未实现的能力，避免页面出现假数据. */
interface Roadmap {
  title: string
  desc: string
}

const ROADMAP: Roadmap[] = [
  { title: '内置减脂方案', desc: '5 套方案按目标、周期与饮食策略（均衡 / 碳循环 / 16:8 / 精益增肌）匹配。' },
  { title: '自定义方案安全校验', desc: '热量底线、减重速度、休息日、伤病冲突等 9 项检查，有红色项时不允许启用。' },
  { title: '一周备餐清单', desc: '按方案生成三餐模板，汇总一周采购量与备餐步骤。' },
  { title: '外食与放纵餐补救', desc: '外食点餐指南、放纵餐后的热量与训练补救建议。' },
]
</script>

<template>
  <view class="page">
    <view class="card">
      <text class="card-title">方案中心</text>
      <text class="card-desc">训练与饮食一体化的减脂方案正在搭建，完成身体档案后即可匹配。</text>
    </view>

    <view class="sec-bar">即将上线</view>
    <view v-for="item in ROADMAP" :key="item.title" class="card roadmap">
      <view class="roadmap-head">
        <text class="card-title">{{ item.title }}</text>
        <text class="tag">规划中</text>
      </view>
      <text class="card-desc">{{ item.desc }}</text>
    </view>
  </view>
</template>

<style scoped>
.roadmap-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
