<script setup lang="ts">
import { computed, ref } from 'vue'
import type { PlanGoal, PlanTemplateVo, WorkoutRoutineVo } from '@/api/types'
import AppIcon from '@/components/AppIcon.vue'
import BottomSheet from '@/components/BottomSheet.vue'
import CoverArt from './CoverArt.vue'
import WeekStrip from './WeekStrip.vue'
import RoutinePanel from './RoutinePanel.vue'
import PhaseList from './PhaseList.vue'
import { PALETTE } from '@/constants/palette'

/** 方案筛选和预览。推荐、拦截、课时和每日预算均使用服务端结果。 */
const props = defineProps<{
  templates: PlanTemplateVo[]
  routines: WorkoutRoutineVo[]
  activeCode?: string | null
  busy: boolean
}>()
const emit = defineEmits<{ activate: [plan: PlanTemplateVo]; profile: []; current: [] }>()

const GOALS: Record<PlanGoal, string> = {
  MAINTAIN: '维持',
  FAT_LOSS: '减脂',
  RECOMP: '塑形',
  MUSCLE_GAIN: '增肌',
}
const TABS = ['训练', '饮食', '阶段']
const NUTRIENTS = [
  { key: 'proteinG', label: '蛋白质', color: PALETTE.protein },
  { key: 'carbsG', label: '碳水', color: PALETTE.carbs },
  { key: 'fatG', label: '脂肪', color: PALETTE.fat },
  { key: 'fiberG', label: '纤维', color: PALETTE.fiber },
] as const
const section = ref(0)
const more = ref(false)
const goal = ref<PlanGoal | null>(null)
const selectedCode = ref('')
const dayIndex = ref(0)

const unassessed = computed(() => !props.templates[0]?.assessment)
const featured = computed(() =>
  goal.value ? undefined : props.templates.find((item) => item.assessment?.recommendation),
)
const others = computed(() =>
  props.templates.filter((item) =>
    goal.value ? item.settings.goal === goal.value : item.code !== featured.value?.code,
  ),
)
// 筛选结果为奇数时，第一张横跨两列，避免最后一行只剩半张。
const wideFirst = computed(() => others.value.length % 2 === 1)
// 只保留编码，从身体页回来时使用刷新后的评估结果。
const plan = computed(() => props.templates.find((item) => item.code === selectedCode.value))
const isCurrent = computed(() => props.activeCode === selectedCode.value)
const preview = computed(() => plan.value?.preview?.[dayIndex.value])
const routine = computed(() => {
  const type = preview.value?.recommendedWorkout ?? plan.value?.settings.schedule[dayIndex.value]
  return props.routines.find((item) => item.workout.type === type)
})

const previewDays = computed(() =>
  plan.value?.settings.schedule.map((type, index) =>
    plan.value?.preview?.[index]?.recommendedWorkout ?? type,
  ) ?? [],
)

function open(plan: PlanTemplateVo): void {
  section.value = 0
  dayIndex.value = 0
  more.value = false
  selectedCode.value = plan.code
}

function goProfile(): void {
  selectedCode.value = ''
  emit('profile')
}
</script>

<template>
  <view class="library">
    <view class="filters">
      <view class="filter" :class="{ chosen: goal === null }" @tap="goal = null">全部</view>
      <view v-for="(item, value) in GOALS" :key="value" class="filter"
        :class="{ chosen: goal === value }" @tap="goal = value">
        {{ item }}
      </view>
    </view>

    <view v-if="unassessed" class="invite" @tap="goProfile">
      <AppIcon name="user" :size="32" :color="PALETTE.brandDark" />
      <text class="grow">建档后可看适配建议和营养目标</text>
      <AppIcon name="chevron-right" :size="30" :color="PALETTE.brandDark" />
    </view>

    <view v-if="featured" class="featured" @tap="open(featured)">
      <CoverArt :code="featured.code" />
      <view class="headline">
        <view class="kicker">
          <AppIcon name="sparkle" :size="32" :color="PALETTE.planAccent" />
          <text>为你推荐</text>
          <text v-if="activeCode === featured.code">· 执行中</text>
          <text v-if="featured.assessment?.cautions.length">· 有提醒</text>
        </view>
        <text class="feature-name">{{ featured.name }}</text>
        <text class="feature-meta">{{ featured.durationWeeks }} 周 · 每周 {{ featured.settings.trainingDays }} 练 · {{ featured.settings.durationLabel }}</text>
        <view class="discover">
          <text>查看方案</text>
          <AppIcon name="chevron-right" :size="26" :color="PALETTE.ink1" />
        </view>
      </view>
    </view>

    <view class="section-head">
      <text class="section-title">{{ goal ? GOALS[goal] + '方案' : featured ? '更多方案' : '全部方案' }}</text>
      <view v-if="!unassessed" class="link" @tap="goProfile">
        <text>身体档案</text>
        <AppIcon name="chevron-right" :size="26" :color="PALETTE.ink2" />
      </view>
    </view>
    <view class="grid">
      <view
        v-for="(item, index) in others"
        :key="item.code"
        class="choice"
        :class="{ wide: index === 0 && wideFirst }"
        @tap="open(item)"
      >
        <view class="thumbnail">
          <CoverArt :code="item.code" :compact="index !== 0 || !wideFirst" />
          <view class="badges">
            <text v-if="item.code === activeCode" class="tag tag-brand">执行中</text>
            <text v-if="item.assessment?.blockers.length" class="tag tag-red">暂不适用</text>
            <text v-else-if="item.assessment?.cautions.length" class="tag tag-amber">有提醒</text>
            <text v-else-if="item.assessment?.recommendation && item.code !== activeCode" class="tag tag-brand">为你推荐</text>
          </view>
          <view class="intensity" :class="item.intensity">
            <view class="bars"><view /><view /><view /></view>
            <text>{{ item.intensityLabel }}强度</text>
          </view>
        </view>
        <view class="choice-info">
          <view class="choice-title">
            <text class="card-title">{{ item.name }}</text>
            <text v-if="wideFirst && index === 0" class="sub-duration">{{ item.durationWeeks }} 周</text>
          </view>
          <view class="metrics">
            <AppIcon name="calendar" :size="25" :color="PALETTE.ink2" />
            <text>每周 {{ item.settings.trainingDays }} 练</text>
            <AppIcon name="clock" :size="25" :color="PALETTE.ink2" />
            <text>{{ item.settings.durationLabel }}</text>
          </view>
        </view>
      </view>
    </view>
    <view v-if="!others.length && !featured" class="card empty-state">
      <text class="empty-title">这个目标暂无方案</text>
      <button class="btn btn-soft" @tap="goal = null">查看全部</button>
    </view>

    <BottomSheet v-if="plan" :title="plan.name" :scroll="false" footer @close="selectedCode = ''">
      <view class="detail-meta">
        <text class="tag tag-brand">{{ plan.settings.goalLabel }}</text>
        <text>{{ plan.durationWeeks }} 周 · 每周 {{ plan.settings.trainingDays }} 练 · {{ plan.intensityLabel }}强度</text>
      </view>
      <view class="seg tabs">
        <view v-for="(tab, i) in TABS" :key="tab" class="seg-item" :class="{ on: section === i }"
          @tap="section = i">{{ tab }}</view>
      </view>
      <scroll-view :key="section" scroll-y class="detail">
        <view v-if="plan.assessment?.blockers.length" class="warning blocked">
          <text v-for="note in plan.assessment.blockers" :key="note">{{ note }}</text>
        </view>
        <view v-if="plan.assessment?.cautions.length" class="warning">
          <text v-for="note in plan.assessment.cautions" :key="note">{{ note }}</text>
        </view>
        <WeekStrip v-if="section !== 2" :days="previewDays" :selected="dayIndex" @pick="dayIndex = $event" />

        <template v-if="section === 0">
          <view v-if="routine" class="routine">
            <RoutinePanel :routine="routine" :day="dayIndex" :rest-label="plan.settings.dietStrategyLabel" />
          </view>
          <view v-if="plan.equipment" class="info">
            <AppIcon name="dumbbell" :size="32" :color="PALETTE.ink2" />
            <text class="grow">{{ plan.equipment }}</text>
          </view>
          <view class="info recommendation">
            <AppIcon :name="plan.assessment?.recommendation ? 'sparkle' : 'user'" :size="32" :color="PALETTE.brandDark" />
            <text class="grow">{{ plan.assessment?.recommendation || plan.suitableFor }}</text>
          </view>
          <view class="more" @tap="more = !more">
            <text>训练说明</text>
            <AppIcon :name="more ? 'chevron-down' : 'chevron-right'" :size="28" :color="PALETTE.ink2" />
          </view>
          <view v-if="more" class="copy">
            <text v-if="plan.assessment?.recommendation">{{ plan.suitableFor }}。 </text>
            <text>{{ plan.tag }} · {{ plan.summary }}</text>
          </view>
        </template>
        <template v-else-if="section === 1">
          <view v-if="preview" class="budget">
            <view class="kcal">
              <text class="num value">{{ preview.targetKcal }}</text>
              <text>kcal</text>
              <text class="strategy">{{ plan.settings.dietStrategyLabel }}</text>
            </view>
            <view class="nutrients">
              <view v-for="nutrient in NUTRIENTS" :key="nutrient.key" class="nutrient">
                <view class="label">
                  <view class="dot" :style="{ background: nutrient.color }" />
                  <text>{{ nutrient.label }}</text>
                </view>
                <text><text class="num grams">{{ preview[nutrient.key] }}</text> g</text>
              </view>
            </view>
          </view>
          <text v-if="preview" class="sub">按标准状态估算，未计入训练打卡。</text>
          <text v-else-if="!plan.assessment" class="copy">建档后可查看每日营养目标。</text>
          <view v-if="plan.nutritionTip" class="info">
            <AppIcon name="utensils" :size="32" :color="PALETTE.brandDark" />
            <text class="grow">{{ plan.nutritionTip }}</text>
          </view>
        </template>
        <template v-else>
          <text class="copy">每周重复课表，根据恢复情况调整节奏。</text>
          <PhaseList :phases="plan.phases" />
        </template>
      </scroll-view>
      <template #footer>
        <text class="safety">仅供成人参考。孕哺期、有慢性病或进食障碍史请先咨询医生或营养师。训练中疼痛或不适请立即停止并就医。</text>
        <button v-if="isCurrent" class="btn btn-soft btn-block" @tap="emit('current')">查看执行中的方案</button>
        <button v-else-if="!plan.assessment" class="btn btn-primary btn-block" @tap="goProfile">去建档</button>
        <button v-else-if="plan.assessment.blockers.length" class="btn btn-soft btn-block" @tap="selectedCode = ''">返回选择其他方案</button>
        <button v-else class="btn btn-primary btn-block" :disabled="busy" @tap="emit('activate', plan)">
          {{ busy ? '请稍候…' : '启用这套方案' }}
        </button>
      </template>
    </BottomSheet>
  </view>
</template>

<style scoped>
.filters, .kicker, .discover, .metrics, .link, .intensity, .invite, .detail-meta, .info, .more, .kcal, .nutrients, .label {
  display: flex;
  align-items: center;
  gap: 10rpx;
}
.filters {
  margin: -4rpx 0 26rpx;
  justify-content: space-between;
}
.filter {
  position: relative;
  flex: 1;
  line-height: 70rpx;
  text-align: center;
  color: var(--ink-2);
  font-size: 27rpx;
}
.chosen { color: var(--brand-dark); font-weight: 750; }
.chosen::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 0;
  width: 36rpx;
  height: 7rpx;
  border-radius: 8rpx;
  background: var(--brand);
  transform: translateX(-50%);
}
.grow { flex: 1; }
.invite {
  padding: 22rpx;
  background: var(--brand-soft);
  border-radius: var(--r-lg);
  color: var(--brand-dark);
  font-size: 25rpx;
  margin-bottom: 24rpx;
}
.featured, .choice {
  border-radius: var(--r-xl);
  overflow: hidden;
  box-shadow: var(--shadow-card);
  transition: transform 0.15s;
}
.featured:active, .choice:active { transform: scale(0.98); }
.featured {
  position: relative;
  margin-bottom: 32rpx;
  color: var(--bg-card);
}
.headline {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  height: 246rpx;
  padding: 30rpx 32rpx;
}
.kicker {
  font-size: 24rpx;
  font-weight: 650;
  color: var(--plan-accent);
}
.feature-name {
  font-size: 46rpx;
  line-height: 1.24;
  font-weight: 800;
  margin: 16rpx 0 8rpx;
}
.feature-meta { font-size: 25rpx; text-shadow: 0 1rpx 6rpx var(--plan-shade); }
.discover {
  margin-top: auto;
  padding: 0 18rpx 0 26rpx;
  border-radius: 40rpx;
  background: var(--plan-accent);
  font-size: 24rpx;
  font-weight: 700;
  height: 62rpx;
  color: var(--ink-1);
}
.link { color: var(--ink-2); font-size: 24rpx; gap: 4rpx; }
.grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 22rpx 20rpx;
}
.wide { grid-column: 1 / -1; }
.choice { background: var(--bg-card); border-radius: var(--r-lg); }
.thumbnail { position: relative; height: 208rpx; }
.wide .thumbnail { height: 304rpx; }
.badges {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6rpx;
  position: absolute;
  top: 14rpx;
  left: 14rpx;
}
.intensity {
  position: absolute;
  bottom: 12rpx;
  left: 14rpx;
  padding: 4rpx 12rpx;
  background: var(--plan-shade);
  color: var(--bg-card);
  border-radius: var(--r-sm);
  font-size: 21rpx;
}
.bars {
  display: flex;
  gap: 4rpx;
  align-items: flex-end;
}
.bars view {
  width: 5rpx;
  height: 10rpx;
  border-radius: 2rpx;
  background: var(--plan-accent);
}
.bars view:nth-child(2) { height: 16rpx; }
.bars view:last-child { height: 22rpx; }
.LOW .bars view:nth-child(2), .LOW .bars view:last-child, .MEDIUM .bars view:last-child {
  background: var(--plan-glass);
}
.choice-info { padding: 16rpx 18rpx 20rpx; }
.choice-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.sub-duration { font-size: 24rpx; color: var(--ink-2); }
.metrics {
  gap: 6rpx;
  font-size: 22rpx;
  white-space: nowrap;
  color: var(--ink-2);
  margin-top: 8rpx;
}
.metrics text:first-of-type { margin-right: 6rpx; }
.detail-meta { color: var(--ink-2); font-size: 24rpx; gap: 16rpx; }
.tabs { margin: 22rpx 0; }
.tabs .on { color: var(--brand-dark); }
.detail { height: 42vh; }
.warning {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  font-size: 24rpx;
  color: var(--ink-1);
  background: var(--amber-soft);
  padding: 18rpx 20rpx;
  border-radius: var(--r-md);
  margin-bottom: 20rpx;
}
.blocked { color: var(--red); background: var(--red-soft); }
.routine { margin: 28rpx 0; }
.info, .copy {
  color: var(--ink-2);
  font-size: 25rpx;
  line-height: 1.6;
}
.info { align-items: flex-start; gap: 16rpx; padding: 18rpx 0; border-top: 1rpx solid var(--line); }
.recommendation { color: var(--brand-dark); }
.more {
  height: 70rpx;
  justify-content: space-between;
  font-size: 26rpx;
  font-weight: 600;
}
.copy { display: block; margin: 8rpx 0 20rpx; }
.safety, .sub {
  font-size: 22rpx;
  color: var(--ink-2);
  display: block;
  margin-bottom: 18rpx;
}
.safety {
  padding-top: 14rpx;
  border-top: 1rpx solid var(--line);
}
.budget {
  margin: 24rpx 0 16rpx;
  background: var(--bg-subtle);
  border-radius: var(--r-lg);
  padding: 22rpx 24rpx;
}
.kcal { font-size: 25rpx; color: var(--brand-dark); align-items: baseline; }
.value { line-height: 1.1; font-size: 52rpx; }
.strategy { margin-left: auto; font-weight: 600; }
.nutrients { margin-top: 26rpx; }
.nutrient { flex: 1; font-size: 23rpx; }
.label { gap: 8rpx; font-size: 23rpx; color: var(--ink-2); }
.dot { width: 12rpx; height: 12rpx; border-radius: 50%; }
.grams { font-size: 32rpx; }
</style>
