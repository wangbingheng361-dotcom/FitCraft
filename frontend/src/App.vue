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
/* 设计令牌：取自交互原型 styles.css，页面样式只引用变量，不写裸色值 */
page {
  --bg-app: #f6f7f9;
  --bg-card: #ffffff;
  --bg-subtle: #f3f4f6;
  --ink-1: #111827;
  --ink-2: #4b5563;
  --ink-3: #9ca3af;
  --line: #eceef2;
  --line-strong: #dce0e6;
  --brand: #0d9488;
  --brand-dark: #0f766e;
  --brand-soft: #f0fdfa;
  --brand-border: #ccfbf1;
  --blue: #2563eb;
  --blue-soft: #eff6ff;
  --amber: #d97706;
  --amber-soft: #fffbeb;
  --red: #dc2626;
  --red-soft: #fef2f2;
  --r-xl: 36rpx;
  --r-lg: 28rpx;
  --r-md: 20rpx;
  --r-sm: 16rpx;

  background: var(--bg-app);
  color: var(--ink-1);
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Hiragino Sans GB',
    'Microsoft YaHei', sans-serif;
  font-size: 28rpx;
  font-variant-numeric: tabular-nums;
}

.page {
  padding: 24rpx 32rpx 48rpx;
}

.card {
  background: var(--bg-card);
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
  padding: 30rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 6rpx rgba(15, 23, 42, 0.03);
}

.card-title {
  font-size: 29rpx;
  font-weight: 700;
  color: var(--ink-1);
}

.card-desc {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  line-height: 1.6;
  color: var(--ink-2);
}

.sec-bar {
  margin: 24rpx 4rpx 14rpx;
  font-size: 24rpx;
  font-weight: 700;
  color: var(--ink-2);
}

/* 小程序 button 自带边框与行高，统一重置后再套设计样式 */
button::after {
  border: none;
}

.btn {
  margin: 0;
  padding: 18rpx 28rpx;
  border-radius: var(--r-md);
  font-size: 26rpx;
  font-weight: 600;
  line-height: 1.4;
}

.btn-primary {
  background: var(--brand);
  color: #ffffff;
}

.btn-soft {
  background: var(--brand-soft);
  color: var(--brand-dark);
  border: 1px solid var(--brand-border);
}

.btn-block {
  width: 100%;
}

.btn[disabled] {
  opacity: 0.6;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.chip {
  padding: 12rpx 20rpx;
  border-radius: var(--r-sm);
  border: 1px solid var(--line-strong);
  background: #ffffff;
  font-size: 24rpx;
  font-weight: 600;
  color: var(--ink-2);
}

.chip.on {
  background: var(--brand-soft);
  border-color: var(--brand);
  color: var(--brand-dark);
}

.tag {
  display: inline-block;
  padding: 2rpx 12rpx;
  border-radius: 8rpx;
  font-size: 20rpx;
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

.alert {
  padding: 22rpx 26rpx;
  border-radius: var(--r-lg);
  font-size: 24rpx;
  line-height: 1.6;
  margin-bottom: 20rpx;
}

.alert-amber {
  background: var(--amber-soft);
  color: var(--amber);
}

.empty {
  padding: 60rpx 0;
  text-align: center;
  font-size: 24rpx;
  color: var(--ink-3);
}
</style>
