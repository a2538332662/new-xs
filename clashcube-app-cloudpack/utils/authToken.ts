import { TOKEN_KEY } from '@/config/api';

/** 读取登录 JWT，供 JSON 请求与 SSE 共用；去掉首尾空白与重复的 Bearer 前缀 */
export function getStoredBearerToken(): string {
  try {
    const raw = uni.getStorageSync(TOKEN_KEY);
    if (raw == null || raw === '') return '';
    let s = typeof raw === 'string' ? raw.trim() : String(raw).trim();
    if (!s) return '';
    if (/^bearer\s+/i.test(s)) {
      s = s.replace(/^bearer\s+/i, '').trim();
    }
    return s;
  } catch {
    return '';
  }
}
