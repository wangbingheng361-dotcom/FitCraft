import { defineStore } from 'pinia'
import { wechatLogin, logout as logoutApi } from '@/api/auth'
import { ApiError } from '@/api/http'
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
        const vo = await wechatLogin(await obtainLoginCode())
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
