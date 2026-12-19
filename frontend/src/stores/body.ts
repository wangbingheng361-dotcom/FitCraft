import { defineStore } from 'pinia'
import {
  BodyErrorCode,
  getBodyMetrics,
  getBodyProfile,
  getWeightTrend,
  recordWeight,
  saveBodyProfile,
} from '@/api/body'
import { ApiError } from '@/api/http'
import type {
  BodyMetricsVo,
  BodyProfileVo,
  RecordWeightCmd,
  SaveBodyProfileCmd,
  WeightTrendVo,
} from '@/api/types'

/** 身体档案、代谢指标与体重趋势。指标与变化量全部由后端领域层计算，前端只展示. */
export const useBodyStore = defineStore('body', {
  state: () => ({
    profile: null as BodyProfileVo | null,
    metrics: null as BodyMetricsVo | null,
    trend: null as WeightTrendVo | null,
    /** 已确认用户还没有建档（后端返回 3001）. */
    missingProfile: false,
    loading: false,
    /** 其它页面请求打开记录体重弹层（如今日页的体重格子），身体页显示时消费. */
    weightSheetRequested: false,
  }),
  getters: {
    /** 今天是否已经记录过体重：只比较后端给出的日期. */
    weighedToday: (state): boolean => {
      const records = state.trend?.records ?? []
      return records.length > 0 && records[records.length - 1].date === state.trend?.today
    },
  },
  actions: {
    async refresh(): Promise<void> {
      this.loading = true
      try {
        const [profile, metrics, trend] = await Promise.all([
          getBodyProfile(),
          getBodyMetrics(),
          getWeightTrend(),
        ])
        this.profile = profile
        this.metrics = metrics
        this.trend = trend
        this.missingProfile = false
      } catch (error) {
        if (error instanceof ApiError && error.code === BodyErrorCode.PROFILE_NOT_FOUND) {
          this.profile = null
          this.metrics = null
          this.trend = null
          this.missingProfile = true
          return
        }
        throw error
      } finally {
        this.loading = false
      }
    },

    /** 保存档案；建档或改了体重等测量时后端会同步今天的体重记录，所以一并刷新趋势. */
    async save(cmd: SaveBodyProfileCmd): Promise<void> {
      this.profile = await saveBodyProfile(cmd)
      const [metrics, trend] = await Promise.all([getBodyMetrics(), getWeightTrend()])
      this.metrics = metrics
      this.trend = trend
      this.missingProfile = false
    },

    /** 记录体重；最新一次记录会同步到档案，所以一并刷新档案与指标. */
    async recordWeight(cmd: RecordWeightCmd): Promise<void> {
      this.trend = await recordWeight(cmd)
      const [profile, metrics] = await Promise.all([getBodyProfile(), getBodyMetrics()])
      this.profile = profile
      this.metrics = metrics
    },
  },
})
