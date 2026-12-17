import { defineStore } from 'pinia'
import { wechatLogin, logout as logoutApi } from '@/api/auth'
import { ApiError, NETWORK_ERROR } from '@/api/http'
import type { LoginVo } from '@/api/types'
import { clearToken, getToken, setToken } from '@/utils/token'

/** 进行中的登录，保证并发请求只触发一次 wx.login. */
let pendingLogin: Promise<void> | null = null

/** 取得登录 code：小程序用 wx.login，H5 开发用后端 dev 桩认可的固定 code. */
function obtainLoginCode(): Promise<string> {
  // #ifdef MP-WEIXIN
  return new Promise((resolve, reject) => {
    uni.login({
      provider: 'weixin',
      success: (res) => resolve(res.code),
      fail: () => reject(new ApiError(-1, '微信登录失败，请稍后重试')),
    })
  })
  // #endif
  // #ifndef MP-WEIXIN
  const devCode = import.meta.env.VITE_DEV_LOGIN_CODE
  return devCode
    ? Promise.resolve(devCode)
    : Promise.reject(new ApiError(-1, '当前环境不支持登录'))
  // #endif
}

/**
 * 换取会话令牌；网络失败时用新的 code 再试一次（code 只能用一次，超时的请求可能已被后端消费），
 * 覆盖云托管实例从 0 扩容时首个请求超时的情况.
 */
async function loginWithRetry(): Promise<LoginVo> {
  try {
    return await wechatLogin(await obtainLoginCode())
  } catch (e) {
    if (e instanceof ApiError && e.code === NETWORK_ERROR) {
      return wechatLogin(await obtainLoginCode())
    }
    throw e
  }
}

export const useSessionStore = defineStore('session', {
  state: () => ({
    token: getToken(),
    userId: null as number | null,
  }),
  getters: {
    loggedIn: (state) => state.token !== '',
  },
  actions: {
    /** 登录并保存令牌；并发调用共用同一次登录. */
    login(): Promise<void> {
      pendingLogin ??= (async () => {
        const vo = await loginWithRetry()
        setToken(vo.token)
        this.token = vo.token
        this.userId = vo.userId
      })().finally(() => {
        pendingLogin = null
      })
      return pendingLogin
    },

    /** 注销会话并清理本地令牌；服务端失败也清理本地. */
    async logout(): Promise<void> {
      try {
        await logoutApi()
      } finally {
        clearToken()
        this.token = ''
        this.userId = null
      }
    },
  },
})
