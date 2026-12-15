import { request } from './http'
import type { LoginVo } from './types'

/** 用 wx.login 的临时 code 换取会话令牌. */
export function wechatLogin(code: string): Promise<LoginVo> {
  return request<LoginVo>({
    url: '/api/v1/auth/wechat-login',
    method: 'POST',
    data: { code },
    auth: false,
  })
}

/** 注销当前会话. */
export function logout(): Promise<void> {
  return request<void>({ url: '/api/v1/auth/logout', method: 'POST' })
}
