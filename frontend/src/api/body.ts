import { request } from './http'
import type {
  BodyMetricsVo,
  BodyProfileVo,
  BodyReportVo,
  RecordWeightCmd,
  SaveBodyProfileCmd,
  WeightTrendVo,
} from './types'

/** 身体档案相关的业务结果码，与后端 BodyErrorCode 保持一致. */
export const BodyErrorCode = {
  PROFILE_NOT_FOUND: 3001,
  MEASUREMENT_OUT_OF_RANGE: 3002,
  AGE_OUT_OF_RANGE: 3003,
  RECORD_DATE_OUT_OF_RANGE: 3004,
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

export function getWeightTrend(): Promise<WeightTrendVo> {
  return request<WeightTrendVo>({ url: '/api/v1/body/weight-trend' })
}

export function recordWeight(cmd: RecordWeightCmd): Promise<WeightTrendVo> {
  return request<WeightTrendVo>({ url: '/api/v1/body/weight-records', method: 'POST', data: cmd })
}

/** 阶段身体报告；没有执行中的方案时返回 6003（PlanErrorCode.NO_ACTIVE_PLAN）. */
export function getBodyReport(): Promise<BodyReportVo> {
  return request<BodyReportVo>({ url: '/api/v1/report/body' })
}
