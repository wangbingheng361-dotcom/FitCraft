import { request } from './http'
import type {
  ActivePlanVo,
  ActivateTemplatePlanCmd,
  CustomPlanCmd,
  DayMenuVo,
  PlanCheckVo,
  PlanTemplateVo,
  PrepGroupVo,
  TodayVo,
  UpdateSleepCmd,
  UpdateTodayStatusCmd,
  UpdateWaterCmd,
} from './types'

/** 减脂方案相关的业务结果码，与后端 PlanErrorCode 保持一致. */
export const PlanErrorCode = {
  TEMPLATE_NOT_FOUND: 6001,
  PLAN_BLOCKED: 6002,
  NO_ACTIVE_PLAN: 6003,
  SETTINGS_OUT_OF_RANGE: 6004,
  CHECK_IN_OUT_OF_RANGE: 6005,
} as const

export function listPlanTemplates(): Promise<PlanTemplateVo[]> {
  return request<PlanTemplateVo[]>({ url: '/api/v1/plan/templates' })
}

export function getActivePlan(): Promise<ActivePlanVo> {
  return request<ActivePlanVo>({ url: '/api/v1/plan/active' })
}

export function getWeekMenu(): Promise<DayMenuVo[]> {
  return request<DayMenuVo[]>({ url: '/api/v1/plan/active/week-menu' })
}

export function getPrepList(): Promise<PrepGroupVo[]> {
  return request<PrepGroupVo[]>({ url: '/api/v1/plan/active/prep-list' })
}

export function checkCustomPlan(cmd: CustomPlanCmd): Promise<PlanCheckVo> {
  return request<PlanCheckVo>({ url: '/api/v1/plan/custom/check', method: 'POST', data: cmd })
}

export function activateTemplatePlan(cmd: ActivateTemplatePlanCmd): Promise<ActivePlanVo> {
  return request<ActivePlanVo>({ url: '/api/v1/plan/active/template', method: 'POST', data: cmd })
}

export function activateCustomPlan(cmd: CustomPlanCmd): Promise<ActivePlanVo> {
  return request<ActivePlanVo>({ url: '/api/v1/plan/active/custom', method: 'POST', data: cmd })
}

export function endPlan(): Promise<void> {
  return request<void>({ url: '/api/v1/plan/active/end', method: 'POST' })
}

export function getToday(): Promise<TodayVo> {
  return request<TodayVo>({ url: '/api/v1/plan/today' })
}

export function updateTodayStatus(cmd: UpdateTodayStatusCmd): Promise<TodayVo> {
  return request<TodayVo>({ url: '/api/v1/plan/today/status', method: 'PUT', data: cmd })
}

export function updateTodayWater(cmd: UpdateWaterCmd): Promise<TodayVo> {
  return request<TodayVo>({ url: '/api/v1/plan/today/water', method: 'PUT', data: cmd })
}

export function updateTodaySleep(cmd: UpdateSleepCmd): Promise<TodayVo> {
  return request<TodayVo>({ url: '/api/v1/plan/today/sleep', method: 'PUT', data: cmd })
}
