<script setup lang="ts">
import { onLaunch } from '@dcloudio/uni-app'
import { setUnauthorizedHandler } from '@/api/http'
import { useSessionStore } from '@/stores/session'

onLaunch(() => {
  const session = useSessionStore()
  // 请求层在没有令牌或令牌失效时回调这里登录，页面无需关心登录时机
  setUnauthorizedHandler(() => session.login())
})
</script>

<style>
/*
 * 设计令牌：页面样式只引用变量，不写裸色值。
 * 图标与画布不能读 CSS 变量，它们用的十六进制色值在 constants/palette.ts，改色时两处同步。
 */
page {
  --bg-app: #f4f5f7;
  --bg-card: #ffffff;
  --bg-subtle: #f3f5f7;
  --bg-muted: #e9edf1;
  --ink-1: #0f172a;
  --ink-2: #475569;
  --ink-3: #94a3b8;
  --ink-4: #cbd5e1;
  --line: #eef1f4;
  --line-strong: #dfe4ea;
  --brand: #0d9488;
  --plan-accent: #b9f9c8;
  --plan-shade: rgba(4, 24, 31, 0.62);
  --plan-glass: rgba(255, 255, 255, 0.28);
  --brand-dark: #0f766e;
  --brand-soft: #e7f6f4;
  --brand-border: #c3ece6;
  --brand-grad: linear-gradient(135deg, #2dd4bf 0%, #0d9488 52%, #0f766e 100%);
  --blue: #3b82f6;
  --blue-soft: #ebf2ff;
  --amber: #d97706;
  --amber-soft: #fff6e5;
  --red: #e5484d;
  --red-soft: #fdeeee;
  --sky: #0ea5e9;
  --sky-soft: #e6f6fd;
  --violet: #7c5cf6;
  --violet-soft: #f0ebff;
  /* 营养素配色：全应用统一，热量用品牌色 */
  --c-protein: #f97316;
  --c-carbs: #3b82f6;
  --c-fat: #eab308;
  --c-fiber: #22c55e;
  --shadow-card: 0 12rpx 40rpx rgba(15, 23, 42, 0.05);
  --shadow-float: 0 16rpx 48rpx rgba(13, 148, 136, 0.28);
  --r-2xl: 44rpx;
  --r-xl: 32rpx;
  --r-lg: 24rpx;
  --r-md: 20rpx;
  --r-sm: 14rpx;
  --font-num: 'DIN Alternate', 'DIN', 'Helvetica Neue', Arial, sans-serif;

  background: var(--bg-app);
  color: var(--ink-1);
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Hiragino Sans GB',
    'Microsoft YaHei', sans-serif;
  font-size: 28rpx;
  line-height: 1.5;
  font-variant-numeric: tabular-nums;
}

.page {
  padding: 24rpx 32rpx 64rpx;
}

/* ---------- 卡片与分区 ---------- */

.card {
  background: var(--bg-card);
  border-radius: var(--r-xl);
  padding: 32rpx;
  margin-bottom: 24rpx;
  box-shadow: var(--shadow-card);
}

.section {
  margin-top: 40rpx;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 0 4rpx 20rpx;
}

.section-title {
  font-size: 32rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.section-link {
  font-size: 25rpx;
  font-weight: 600;
  color: var(--ink-3);
}

.card-title {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.card-desc {
  display: block;
  margin-top: 8rpx;
  font-size: 25rpx;
  line-height: 1.6;
  color: var(--ink-2);
}

.num {
  font-family: var(--font-num);
  font-weight: 700;
  letter-spacing: -0.5rpx;
}

.muted {
  color: var(--ink-3);
}

/* ---------- 按钮 ---------- */

/* 小程序 button 自带边框与行高，统一重置后再套设计样式 */
button::after {
  border: none;
}

.btn {
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0;
  height: 88rpx;
  padding: 0 36rpx;
  border-radius: 999rpx;
  font-size: 29rpx;
  font-weight: 600;
  line-height: 1;
}

.btn-primary {
  background: var(--brand);
  color: #ffffff;
}

.btn-soft {
  background: var(--brand-soft);
  color: var(--brand-dark);
}

.btn-ghost {
  background: var(--bg-subtle);
  color: var(--ink-2);
}

.btn-danger {
  background: var(--red-soft);
  color: var(--red);
}

.btn-white {
  background: #ffffff;
  color: var(--brand-dark);
}

.btn-sm {
  height: 64rpx;
  padding: 0 28rpx;
  font-size: 25rpx;
}

.btn-block {
  width: 100%;
}

.btn[disabled] {
  opacity: 0.5;
}

.btn-row {
  display: flex;
  gap: 20rpx;
}

.btn-row .btn {
  flex: 1;
}

/* 圆形图标按钮 */
.icon-btn {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  background: var(--bg-subtle);
}

.icon-btn-brand {
  background: var(--brand);
}

/* ---------- 分段控件与选项 ---------- */

.seg {
  display: flex;
  padding: 6rpx;
  border-radius: 999rpx;
  background: var(--bg-muted);
}

.seg-item {
  flex: 1;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 999rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.seg-item.on {
  background: var(--bg-card);
  color: var(--ink-1);
  box-shadow: 0 4rpx 12rpx rgba(15, 23, 42, 0.08);
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.chip {
  height: 64rpx;
  display: flex;
  align-items: center;
  padding: 0 28rpx;
  border-radius: 999rpx;
  background: var(--bg-subtle);
  font-size: 26rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.chip.on {
  background: var(--ink-1);
  color: #ffffff;
}

.tag {
  display: inline-flex;
  align-items: center;
  height: 40rpx;
  padding: 0 14rpx;
  border-radius: 10rpx;
  font-size: 21rpx;
  font-weight: 600;
  background: var(--bg-subtle);
  color: var(--ink-2);
}

.tag-brand {
  background: var(--brand-soft);
  color: var(--brand-dark);
}

.tag-red {
  background: var(--red-soft);
  color: var(--red);
}

.tag-amber {
  background: var(--amber-soft);
  color: var(--amber);
}

/* ---------- 进度条 ---------- */

.bar {
  height: 12rpx;
  border-radius: 12rpx;
  background: var(--bg-muted);
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 12rpx;
  background: var(--brand);
  transition: width 0.4s ease;
}

/* ---------- 列表行与表单 ---------- */

.list-row {
  display: flex;
  align-items: center;
  min-height: 96rpx;
  padding: 0 4rpx;
  border-bottom: 1px solid var(--line);
}

.list-row:last-child {
  border-bottom: none;
}

.list-label {
  flex: 1;
  font-size: 28rpx;
  color: var(--ink-1);
}

.list-value {
  font-size: 28rpx;
  color: var(--ink-2);
  text-align: right;
}

.list-input {
  width: 260rpx;
  height: 96rpx;
  background: transparent;
  font-size: 30rpx;
  font-weight: 600;
  text-align: right;
  color: var(--ink-1);
}

/* 输入框占位文字：比真实数值浅，避免误以为已填写（小程序的 placeholder-class 只认全局类） */
.input-ph {
  color: var(--ink-4);
  font-weight: 400;
}

.list-unit {
  margin-left: 8rpx;
  font-size: 24rpx;
  color: var(--ink-3);
}

.list-arrow {
  margin-left: 12rpx;
  font-size: 30rpx;
  color: var(--ink-4);
}

.hint {
  display: block;
  margin: 16rpx 8rpx 0;
  font-size: 23rpx;
  line-height: 1.6;
  color: var(--ink-3);
}

/* ---------- 空状态与提示 ---------- */

.empty {
  padding: 64rpx 0;
  text-align: center;
  font-size: 25rpx;
  color: var(--ink-3);
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 72rpx 48rpx 56rpx;
  text-align: center;
}

.empty-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 128rpx;
  height: 128rpx;
  border-radius: 50%;
  background: var(--brand-soft);
}

.empty-title {
  margin-top: 28rpx;
  font-size: 34rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.empty-desc {
  margin-top: 12rpx;
  font-size: 25rpx;
  line-height: 1.6;
  color: var(--ink-3);
}

.empty-state .btn {
  margin-top: 40rpx;
  width: 360rpx;
}

.note {
  display: flex;
  align-items: flex-start;
  gap: 12rpx;
  padding: 20rpx 24rpx;
  border-radius: var(--r-lg);
  font-size: 24rpx;
  line-height: 1.6;
}

.note-amber {
  background: var(--amber-soft);
  color: var(--amber);
}

.note-brand {
  background: var(--brand-soft);
  color: var(--brand-dark);
}

.skeleton {
  border-radius: var(--r-xl);
  background: linear-gradient(90deg, #eceff2 25%, #f5f6f8 50%, #eceff2 75%);
  background-size: 400% 100%;
  animation: skeleton 1.4s ease infinite;
}

@keyframes skeleton {
  0% {
    background-position: 100% 0;
  }
  100% {
    background-position: 0 0;
  }
}
</style>
