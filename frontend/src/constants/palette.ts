/**
 * 图标与画布用的色值：它们不能读取 CSS 变量，取值与 App.vue 的设计令牌一致，改色时两处同步。
 */
export const PALETTE = {
  white: '#ffffff',
  ink1: '#0f172a',
  ink2: '#475569',
  ink3: '#94a3b8',
  ink4: '#cbd5e1',
  line: '#dfe4ea',
  brand: '#0d9488',
  planAccent: '#b9f9c8',
  planShade: 'rgba(4, 24, 31, 0.62)',
  planGlass: 'rgba(255, 255, 255, 0.28)',
  brandDark: '#0f766e',
  brandFill: 'rgba(13, 148, 136, 0.18)',
  blue: '#3b82f6',
  amber: '#d97706',
  red: '#e5484d',
  sky: '#0ea5e9',
  violet: '#7c5cf6',
  protein: '#f97316',
  carbs: '#3b82f6',
  fat: '#eab308',
  fiber: '#22c55e',
} as const
