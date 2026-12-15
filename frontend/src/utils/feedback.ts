import { ApiError } from '@/api/http'

/** 把异常转换成用户可读的提示；非业务异常不暴露细节. */
export function showError(error: unknown): void {
  const message = error instanceof ApiError ? error.message : '操作失败，请稍后重试'
  uni.showToast({ title: message, icon: 'none', duration: 2500 })
}
