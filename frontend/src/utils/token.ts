/** 会话令牌的本地存储。令牌只存在本机 storage，不写日志、不放进 URL. */
const TOKEN_KEY = 'fitcraft.token'

export function getToken(): string {
  return uni.getStorageSync(TOKEN_KEY) || ''
}

export function setToken(token: string): void {
  uni.setStorageSync(TOKEN_KEY, token)
}

export function clearToken(): void {
  uni.removeStorageSync(TOKEN_KEY)
}
