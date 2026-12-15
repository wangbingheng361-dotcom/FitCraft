import { defineStore } from 'pinia'
import { BodyErrorCode, getBodyMetrics, getBodyProfile, saveBodyProfile } from '@/api/body'
import { ApiError } from '@/api/http'
import type { BodyMetricsVo, BodyProfileVo, SaveBodyProfileCmd } from '@/api/types'

/** 身体档案与代谢指标。指标全部由后端领域层计算，前端只展示. */
export const useBodyStore = defineStore('body', {
  state: () => ({
    profile: null as BodyProfileVo | null,
    metrics: null as BodyMetricsVo | null,
    /** 已确认用户还没有建档（后端返回 3001）. */
    missingProfile: false,
    loading: false,
  }),
  actions: {
    async refresh(): Promise<void> {
      this.loading = true
      try {
        const [profile, metrics] = await Promise.all([getBodyProfile(), getBodyMetrics()])
        this.profile = profile
        this.metrics = metrics
        this.missingProfile = false
      } catch (error) {
        if (error instanceof ApiError && error.code === BodyErrorCode.PROFILE_NOT_FOUND) {
          this.profile = null
          this.metrics = null
          this.missingProfile = true
          return
        }
        throw error
      } finally {
        this.loading = false
      }
    },

    async save(cmd: SaveBodyProfileCmd): Promise<void> {
      this.profile = await saveBodyProfile(cmd)
      this.metrics = await getBodyMetrics()
      this.missingProfile = false
    },
  },
})
