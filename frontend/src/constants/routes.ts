/**
 * 页面路由：与 pages.json 一一对应，页面跳转一律引用这里的常量，不手写路径。
 * Tab 页必须在主包（pages/）；其余页面按业务上下文放在分包（subpackages/<上下文>/）。
 */

/** Tab 页（主包），用 uni.switchTab 跳转. */
export const TAB_ROUTES = {
  today: '/pages/today/index',
  diet: '/pages/diet/index',
  plan: '/pages/plan/index',
  body: '/pages/body/index',
} as const

/** 分包页面，用 uni.navigateTo 跳转. */
export const ROUTES = {
  /** 训练跟练（training 分包）. */
  workout: '/subpackages/training/workout/index',
  /** 新建 / 编辑自定义食材（nutrition 分包）. */
  foodEdit: '/subpackages/nutrition/food-edit/index',
  /** 阶段身体报告（report 分包）. */
  bodyReport: '/subpackages/report/body-report/index',
} as const
