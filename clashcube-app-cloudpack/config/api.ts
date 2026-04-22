/** 与后端约定的本地存储键 */
export const TOKEN_KEY = 'cc_token';
export const CURRENT_DEVICE_UUID_KEY = 'cc_current_device_uuid';

/** 无后端联调时写入的占位 token（请求头仍会带上，接口会失败直至后端就绪） */
export const DEV_MOCK_TOKEN = 'cc-dev-mock-token';

/** 联调环境根地址（与 `docs/backend-miniapp-api.md` 一致，无 `VITE_API_BASE_URL` 时使用） */
export const DEFAULT_API_BASE_URL = 'http://43.156.161.7:8080';

export function isMockAuthEnabled(): boolean {
  const v = String(import.meta.env.VITE_USE_MOCK_AUTH || '').toLowerCase();
  return v === 'true' || v === '1' || v === 'yes';
}

/** 联调时跳过「能力查询」门禁，便于先打通 chat/send + SSE */
export function isChatCapabilityCheckSkipped(): boolean {
  const v = String(import.meta.env.VITE_CHAT_SKIP_CAPABILITY || '').toLowerCase();
  return v === 'true' || v === '1' || v === 'yes';
}

/** 与主工程一致：H5 浏览器或 `uniPlatform===web` 时视为 H5 运行时（上传走 fetch blob）。 */
export function isH5BrowserRuntime(): boolean {
  if (import.meta.env.UNI_PLATFORM === 'h5') return true;
  try {
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    const u = typeof uni !== 'undefined' ? (uni as any) : null;
    const up = u?.getSystemInfoSync?.()?.uniPlatform;
    return up === 'web';
  } catch {
    return false;
  }
}

/**
 * 业务 API 根地址。在 `.env` 中配置 `VITE_API_BASE_URL`（不要尾斜杠）。
 * 设为**空字符串**且配合 Vite `VITE_DEV_API_PROXY` 时，H5 可走同源 `/api` 代理，规避浏览器 CORS。
 * 未配置时默认 {@link DEFAULT_API_BASE_URL}。
 */
export function getApiBaseUrl(): string {
  const raw = import.meta.env.VITE_API_BASE_URL as string | undefined;
  if (raw === '') {
    const platform = import.meta.env.UNI_PLATFORM || '';
    if (platform === 'h5') return '';
    return DEFAULT_API_BASE_URL;
  }
  const s = (raw ?? DEFAULT_API_BASE_URL).trim().replace(/\/+$/, '');
  return s;
}
