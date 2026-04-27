import { CURRENT_DEVICE_UUID_KEY, TOKEN_KEY } from '@/config/api';
import { clearAuthScope } from '@/utils/authScope';
import { CHAT_SESSION_PREFIX } from '@/utils/chatSessionStorage';

/** 与 `pages/ai/index.vue` 中聊天记录键前缀一致（按账号隔离） */
const CHAT_HISTORY_PREFIX = 'clawos_chat_history_v2:';
const ACCOUNT_DEVICE_UUID_PREFIX = 'cc_current_device_uuid_by_scope_v1:';

/**
 * 清除登录 token、当前设备、本地聊天与按设备的 sessionId 缓存。
 * 不删除语言等其它本地偏好（如需一并清除可再调 `clearLanguagePreference`）。
 */
export function clearAllClashcubeLocalData(): void {
  try {
    uni.removeStorageSync(TOKEN_KEY);
  } catch {
    /* ignore */
  }
  clearAuthScope();
  try {
    uni.removeStorageSync(CURRENT_DEVICE_UUID_KEY);
  } catch {
    /* ignore */
  }
  try {
    const info = uni.getStorageInfoSync();
    const keys = info.keys || [];
    for (const k of keys) {
      if (
        typeof k === 'string'
        && (
          k.startsWith(CHAT_SESSION_PREFIX)
          || k.startsWith(CHAT_HISTORY_PREFIX)
          || k.startsWith(ACCOUNT_DEVICE_UUID_PREFIX)
        )
      ) {
        try {
          uni.removeStorageSync(k);
        } catch {
          /* ignore */
        }
      }
    }
  } catch {
    /* ignore */
  }
}
