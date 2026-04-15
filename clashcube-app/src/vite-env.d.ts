/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string;
  /** 为 true 时登录页「立即登录」不请求后端，直接写入本地 token */
  readonly VITE_USE_MOCK_AUTH?: string;
  /** SSE 请求超时（毫秒），默认 30 分钟，最小 60 秒 */
  readonly VITE_CHAT_STREAM_REQUEST_MS?: string;
  /** uni-app 构建时注入 */
  readonly UNI_PLATFORM?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
