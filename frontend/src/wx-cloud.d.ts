/**
 * 小程序基础库 wx.cloud 中本项目用到的最小类型声明（项目未引入 miniprogram-api-typings）。
 * 只在 `#ifdef MP-WEIXIN` 的代码里使用；字段含义见微信云托管文档「微信小程序-访问云托管服务」。
 */
interface WxCloudCallContainerOptions {
  config: { env: string }
  path: string
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  header?: Record<string, string>
  data?: object
  /** 毫秒，上限 15000，超过无效. */
  timeout?: number
}

interface WxCloudCallContainerResult {
  data: unknown
  statusCode: number
  header: Record<string, string>
  callID: string
  errMsg: string
}

interface WxCloud {
  init(options?: { env?: string; traceUser?: boolean }): void
  /** 不传 success/fail/complete 时返回 Promise. */
  callContainer(options: WxCloudCallContainerOptions): Promise<WxCloudCallContainerResult>
}

declare const wx: { cloud: WxCloud }
