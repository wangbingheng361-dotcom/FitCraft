import { request } from './http'
import type { BodyMetricsVo, BodyProfileVo, SaveBodyProfileCmd } from './types'

/** 身体档案相关的业务结果码，与后端 BodyErrorCode 保持一致. */
export const BodyErrorCode = {
  PROFILE_NOT_FOUND: 3001,
  MEASUREMENT_OUT_OF_RANGE: 3002,
  AGE_OUT_OF_RANGE: 3003,
} as const

export function getBodyProfile(): Promise<BodyProfileVo> {
  return request<BodyProfileVo>({ url: '/api/v1/body/profile' })
}

export function saveBodyProfile(cmd: SaveBodyProfileCmd): Promise<BodyProfileVo> {
  return request<BodyProfileVo>({ url: '/api/v1/body/profile', method: 'PUT', data: cmd })
}

export function getBodyMetrics(): Promise<BodyMetricsVo> {
  return request<BodyMetricsVo>({ url: '/api/v1/body/metrics' })
}
