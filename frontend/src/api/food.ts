import { request } from './http'
import type { FoodCategory, FoodVo, SaveCustomFoodCmd } from './types'

/** 查询启用的食材（系统食材加上本人的自定义食材），按分类过滤；不传分类返回全部. */
export function listFoods(category?: FoodCategory): Promise<FoodVo[]> {
  const query = category ? `?category=${category}` : ''
  return request<FoodVo[]>({ url: `/api/v1/foods${query}` })
}

/** 添加只有自己可见的自定义食材. */
export function createCustomFood(cmd: SaveCustomFoodCmd): Promise<FoodVo> {
  return request<FoodVo>({ url: '/api/v1/foods/custom', method: 'POST', data: cmd })
}

/** 修改自定义食材：后端保存为新版本，返回的编码与原来不同；已记录的餐单保持原来的数据. */
export function reviseCustomFood(code: string, cmd: SaveCustomFoodCmd): Promise<FoodVo> {
  return request<FoodVo>({ url: `/api/v1/foods/custom/${code}/revise`, method: 'POST', data: cmd })
}

/** 删除自定义食材：从食材列表移除，已记录的餐单不受影响. */
export function deleteCustomFood(code: string): Promise<void> {
  return request<void>({ url: `/api/v1/foods/custom/${code}`, method: 'DELETE' })
}
