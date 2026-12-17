/// <reference types="vite/client" />

declare module '*.vue' {
  import { DefineComponent } from 'vue'
  const component: DefineComponent<object, object, unknown>
  export default component
}

interface ImportMetaEnv {
  /** 后端根地址，小程序端未配置云托管时使用；H5 开发走 vite 代理. */
  readonly VITE_API_BASE_URL: string
  /** 微信云托管环境 ID；与服务名都配置时小程序端经 wx.cloud.callContainer 访问后端. */
  readonly VITE_CLOUDRUN_ENV: string
  /** 微信云托管服务名称. */
  readonly VITE_CLOUDRUN_SERVICE: string
  /** H5 开发登录用的固定 code，仅对后端 dev 桩有效. */
  readonly VITE_DEV_LOGIN_CODE: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
