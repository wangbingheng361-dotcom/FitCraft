import { request } from './http'
import type { FoodCategory, FoodVo } from './types'

/** 查询启用的食材，按分类过滤；不传分类返回全部. */
export function listFoods(category?: FoodCategory): Promise<FoodVo[]> {
  const query = category ? `?category=${category}` : ''
  return request<FoodVo[]>({ url: `/api/v1/foods${query}` })
}
