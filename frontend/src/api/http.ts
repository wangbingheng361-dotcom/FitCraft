import type { Result } from './types'
import { clearToken, getToken } from '@/utils/token'

/** 后端通用结果码，与 CommonErrorCode 保持一致. */
export const ResultCode = {
  SUCCESS: 200,
  PARAM_INVALID: 400,
  UNAUTHORIZED: 401,
  DATA_NOT_FOUND: 404,
  SYSTEM_ERROR: 500,
} as const

/** 网络层失败（断网、超时、非 200 的 HTTP 状态）使用的本地结果码. */
const NETWORK_ERROR = -1

/** 业务失败：code 为后端结果码，message 可直接展示给用户. */
export class ApiError extends Error {
  readonly code: number

  constructor(code: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'DELETE'

export interface RequestOptions {
  url: string
  method?: HttpMethod
  data?: object
  /** 是否需要登录态，默认 true；登录接口自身传 false. */
  auth?: boolean
}

/**
 * 取得登录态的逻辑，由会话 store 在启动时注册，避免 http 与 store 循环依赖。
 * 实现方需保证并发调用只发起一次登录。
 */
let unauthorizedHandler: (() => Promise<void>) | null = null

export function setUnauthorizedHandler(handler: () => Promise<void>): void {
  unauthorizedHandler = handler
}

function resolveBaseUrl(): string {
  let baseUrl = import.meta.env.VITE_API_BASE_URL
  // #ifdef H5
  // H5 开发经 vite 代理转发，生产同域部署，均使用相对路径
  baseUrl = ''
  // #endif
  return baseUrl
}

function send<T>(options: RequestOptions): Promise<Result<T>> {
  const header: Record<string, string> = { 'Content-Type': 'application/json' }
  const token = getToken()
  if (options.auth !== false && token) {
    header.Authorization = `Bearer ${token}`
  }
  return new Promise((resolve, reject) => {
    uni.request({
      url: resolveBaseUrl() + options.url,
      method: options.method ?? 'GET',
      data: options.data,
      header,
      timeout: 10000,
      success: (res) => {
        if (res.statusCode !== 200) {
          reject(new ApiError(res.statusCode === 404 ? ResultCode.DATA_NOT_FOUND : NETWORK_ERROR,
            `服务暂不可用（HTTP ${res.statusCode}）`))
          return
        }
        resolve(res.data as Result<T>)
      },
      fail: () => reject(new ApiError(NETWORK_ERROR, '网络异常，请稍后重试')),
    })
  })
}

async function relogin(): Promise<void> {
  if (!unauthorizedHandler) {
    throw new ApiError(ResultCode.UNAUTHORIZED, '未登录或会话已失效')
  }
  await unauthorizedHandler()
}

/**
 * 发送请求并拆开 Result：code 为 200 时返回 data，否则抛出 ApiError。
 * 受保护接口没有令牌时先登录；遇到 401 会清掉本地令牌、重新登录并重试一次。
 */
export async function request<T>(options: RequestOptions): Promise<T> {
  if (options.auth !== false && !getToken()) {
    await relogin()
  }
  let result = await send<T>(options)
  if (result.code === ResultCode.UNAUTHORIZED && options.auth !== false) {
    clearToken()
    await relogin()
    result = await send<T>(options)
  }
  if (result.code !== ResultCode.SUCCESS) {
    throw new ApiError(result.code, result.msg)
  }
  return result.data
}
