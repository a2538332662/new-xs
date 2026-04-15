/** 按设备缓存聊天 sessionId，与 AI 页、清除本地数据逻辑一致 */
export const CHAT_SESSION_PREFIX = 'cc_chat_session_' as const;

export function chatSessionStorageKey(deviceUuid: string): string {
  return `${CHAT_SESSION_PREFIX}${deviceUuid}`;
}
