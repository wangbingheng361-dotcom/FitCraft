/// <reference types="vite/client" />

declare module '*.vue' {
  import { DefineComponent } from 'vue'
  const component: DefineComponent<object, object, unknown>
  export default component
}

interface ImportMetaEnv {
  /** 后端根地址，小程序端使用；H5 开发走 vite 代理. */
  readonly VITE_API_BASE_URL: string
  /** H5 开发登录用的固定 code，仅对后端 dev 桩有效. */
  readonly VITE_DEV_LOGIN_CODE: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
