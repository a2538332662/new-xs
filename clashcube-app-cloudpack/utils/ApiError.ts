export class ApiError extends Error {
  readonly code: string;
  readonly errorCode?: string | null;

  constructor(code: string, message: string, errorCode?: string | null) {
    super(message);
    this.name = 'ApiError';
    this.code = code;
    this.errorCode = errorCode;
  }
}

/**
 * SSE `chat_reply`：优先依据 error_code / error_message。
 * 部分网关会在成功回复上仍带 `finish_reason:"error"` 且无 error 字段——此时若有正文 `text`，不按失败处理。
 */
export function formatSseChatReplyError(pl: {
  error_code?: string | null;
  error_message?: string | null;
  finish_reason?: string | null;
  text?: string | null;
}): string | null {
  const msg = (pl.error_message || '').trim();
  const code = pl.error_code?.trim();
  if (code) {
    return mapBizErrorMessage(code, msg || '请求失败');
  }
  const fr = (pl.finish_reason || '').toLowerCase();
  if (fr !== 'error' && !msg) return null;
  if (/401|invalid\s+authentication|unauthorized/i.test(msg)) {
    return '大模型接口鉴权失败（HTTP 401）：请在「设置 → 大模型与 API」重新开通，确认 API Key 与 Moonshot 控制台一致且未过期；若已开通仍失败，请检查服务端/设备网关调用上游时的 Key 配置。';
  }
  if (msg) return msg;
  if (fr === 'error') {
    const textTrim = (pl.text || '').trim();
    if (textTrim) return null;
    return '对话失败';
  }
  return null;
}

/** 将协议/后端错误码映射为可读中文 */
export function mapBizErrorMessage(code: string | null | undefined, fallback: string): string {
  const c = (code || '').toUpperCase();
  if (c === 'DEVICE_OFFLINE') return '设备离线，请检查设备网络';
  if (c === 'GATEWAY_UNAVAILABLE') return '设备端 AI 网关不可用，请稍后重试';
  if (c === 'UNAUTHORIZED') return '登录已过期，请重新登录';
  if (c === 'NETWORK') return '网络异常，请检查网络或 API 地址';
  if (c === 'ACCOUNT_KEY_REQUIRED') return '请先购买并配置 API Key（或测试环境使用「开通能力」）';
  if (c === 'CHAT_EXECUTION_FAILED') return '对话执行失败，请稍后重试';
  return fallback;
}

/** 结合 HTTP 业务 code 与 errorCode 展示 */
export function formatApiFailure(e: unknown, fallback: string): string {
  if (!(e instanceof ApiError)) return fallback;
  if (e.errorCode) return mapBizErrorMessage(e.errorCode, e.message);
  return mapBizErrorMessage(e.code, e.message);
}
