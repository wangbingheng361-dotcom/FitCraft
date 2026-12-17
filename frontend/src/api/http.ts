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
export const NETWORK_ERROR = -1

/** uni.request 的超时（毫秒）. */
const REQUEST_TIMEOUT_MS = 10000

/** wx.cloud.callContainer 的超时（毫秒），平台上限 15 秒；云托管冷启动较慢，取上限. */
const CLOUD_TIMEOUT_MS = 15000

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

/** 传输层的原始响应：HTTP 状态码与未拆开的响应体. */
interface RawResponse {
  statusCode: number
  data: unknown
}

/** 一次 HTTP 调用的入参，与具体传输方式无关. */
interface Transport {
  path: string
  method: HttpMethod
  data?: object
  header: Record<string, string>
}

function networkError(): ApiError {
  return new ApiError(NETWORK_ERROR, '网络异常，请稍后重试')
}

function viaUniRequest(call: Transport): Promise<RawResponse> {
  return new Promise((resolve, reject) => {
    uni.request({
      url: resolveBaseUrl() + call.path,
      method: call.method,
      data: call.data,
      header: call.header,
      timeout: REQUEST_TIMEOUT_MS,
      success: (res) => resolve({ statusCode: res.statusCode, data: res.data }),
      fail: () => reject(networkError()),
    })
  })
}

// #ifdef MP-WEIXIN
/** wx.cloud.init 只需全局执行一次. */
let cloudInitialized = false

/**
 * 经微信云托管的 callContainer 访问后端：走微信内网链路，无需配置服务器域名，
 * 只有本小程序能调用。环境 ID 与服务名来自 VITE_CLOUDRUN_ENV / VITE_CLOUDRUN_SERVICE。
 */
function viaCallContainer(call: Transport): Promise<RawResponse> {
  if (!cloudInitialized) {
    wx.cloud.init()
    cloudInitialized = true
  }
  return wx.cloud
    .callContainer({
      config: { env: import.meta.env.VITE_CLOUDRUN_ENV },
      path: call.path,
      method: call.method,
      data: call.data,
      header: { ...call.header, 'X-WX-SERVICE': import.meta.env.VITE_CLOUDRUN_SERVICE },
      timeout: CLOUD_TIMEOUT_MS,
    })
    .then((res) => ({ statusCode: res.statusCode, data: res.data }))
    .catch(() => {
      throw networkError()
    })
}
// #endif

/** 按平台与配置选择传输方式：小程序端配置了云托管时用 callContainer，其余用 uni.request. */
function transport(call: Transport): Promise<RawResponse> {
  // #ifdef MP-WEIXIN
  if (import.meta.env.VITE_CLOUDRUN_ENV && import.meta.env.VITE_CLOUDRUN_SERVICE) {
    return viaCallContainer(call)
  }
  // #endif
  return viaUniRequest(call)
}

async function send<T>(options: RequestOptions): Promise<Result<T>> {
  const header: Record<string, string> = { 'Content-Type': 'application/json' }
  const token = getToken()
  if (options.auth !== false && token) {
    header.Authorization = `Bearer ${token}`
  }
  const res = await transport({
    path: options.url,
    method: options.method ?? 'GET',
    data: options.data,
    header,
  })
  if (res.statusCode !== 200) {
    throw new ApiError(res.statusCode === 404 ? ResultCode.DATA_NOT_FOUND : NETWORK_ERROR,
      `服务暂不可用（HTTP ${res.statusCode}）`)
  }
  return res.data as Result<T>
}

/**
 * 发送请求；GET 在网络失败时重试一次，覆盖云托管实例从 0 扩容时首个请求超时的情况。
 * 写请求不重试，避免请求其实已到达后端时重复提交。
 */
async function sendWithRetry<T>(options: RequestOptions): Promise<Result<T>> {
  try {
    return await send<T>(options)
  } catch (e) {
    const isGet = (options.method ?? 'GET') === 'GET'
    if (isGet && e instanceof ApiError && e.code === NETWORK_ERROR) {
      return send<T>(options)
    }
    throw e
  }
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
  let result = await sendWithRetry<T>(options)
  if (result.code === ResultCode.UNAUTHORIZED && options.auth !== false) {
    clearToken()
    await relogin()
    result = await sendWithRetry<T>(options)
  }
  if (result.code !== ResultCode.SUCCESS) {
    throw new ApiError(result.code, result.msg)
  }
  return result.data
}
