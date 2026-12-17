import { request } from './http'
import type {
  CheatMealRescueVo,
  CopyDietDayCmd,
  DietAlertCode,
  DietDayVo,
  DietWeekVo,
  EatingOutGuideVo,
  MealInspirationVo,
  SaveDietDayCmd,
  SwapOptionVo,
} from './types'

/** 饮食营养相关的业务结果码，与后端 NutritionErrorCode 保持一致. */
export const NutritionErrorCode = {
  DATE_OUT_OF_WEEK: 4001,
  FOOD_NOT_FOUND: 4002,
  MEAL_OUT_OF_RANGE: 4003,
  FIX_NOT_APPLICABLE: 4004,
  INSPIRATION_NOT_FOUND: 4005,
  FOOD_OUT_OF_RANGE: 4006,
  CUSTOM_FOOD_LIMIT_REACHED: 4007,
  CUSTOM_FOOD_NAME_TAKEN: 4008,
} as const

export function getDietWeek(): Promise<DietWeekVo> {
  return request<DietWeekVo>({ url: '/api/v1/diet/week' })
}

export function getDietDay(date: string): Promise<DietDayVo> {
  return request<DietDayVo>({ url: `/api/v1/diet/days/${date}` })
}

export function saveDietDay(date: string, cmd: SaveDietDayCmd): Promise<DietDayVo> {
  return request<DietDayVo>({ url: `/api/v1/diet/days/${date}`, method: 'PUT', data: cmd })
}

export function applyDietInspiration(date: string, code: string): Promise<DietDayVo> {
  return request<DietDayVo>({
    url: `/api/v1/diet/days/${date}/inspirations/${code}`,
    method: 'POST',
  })
}

export function applyDietFix(date: string, alertCode: DietAlertCode): Promise<DietDayVo> {
  return request<DietDayVo>({ url: `/api/v1/diet/days/${date}/fixes/${alertCode}`, method: 'POST' })
}

export function copyDietDay(date: string, cmd: CopyDietDayCmd): Promise<DietDayVo> {
  return request<DietDayVo>({ url: `/api/v1/diet/days/${date}/copy`, method: 'POST', data: cmd })
}

export function resetDietDay(date: string): Promise<DietDayVo> {
  return request<DietDayVo>({ url: `/api/v1/diet/days/${date}/reset`, method: 'POST' })
}

export function findSwaps(foodCode: string, grams: number): Promise<SwapOptionVo[]> {
  return request<SwapOptionVo[]>({
    url: `/api/v1/diet/swaps?foodCode=${encodeURIComponent(foodCode)}&grams=${grams}`,
  })
}

export function getCheatMealRescue(excessKcal: number): Promise<CheatMealRescueVo> {
  return request<CheatMealRescueVo>({ url: `/api/v1/diet/rescue?excessKcal=${excessKcal}` })
}

export function listMealInspirations(): Promise<MealInspirationVo[]> {
  return request<MealInspirationVo[]>({ url: '/api/v1/diet/inspirations' })
}

export function listEatingOutGuides(): Promise<EatingOutGuideVo[]> {
  return request<EatingOutGuideVo[]>({ url: '/api/v1/diet/eating-out-guides' })
}
