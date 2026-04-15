import { getApiBaseUrl, TOKEN_KEY } from '@/config/api';
import { getStoredBearerToken } from '@/utils/authToken';
import { ApiError } from '@/utils/ApiError';

export interface Result<T> {
  code: number;
  message: string;
  errorCode?: string | null;
  data: T | null;
}

function clearAuth() {
  try {
    uni.removeStorageSync(TOKEN_KEY);
  } catch {
    /* ignore */
  }
}

export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'DELETE';

export interface RequestOptions {
  path: string;
  method?: HttpMethod;
  data?: Record<string, unknown> | object;
  /** 为 true 时不自动带 Bearer（仅登录等） */
  skipAuth?: boolean;
}

/**
 * 统一 HTTP 请求：解析 `Result<T>`（含 errorCode）。
 * 仅 HTTP 401 或 body `code===401` 时清 token；HTTP 403 不清（能力/权限等业务错误）。
 */
export function request<T>(options: RequestOptions): Promise<T> {
  const { path, method = 'GET', data, skipAuth } = options;
  const header: Record<string, string> = {
    'Content-Type': 'application/json',
  };
  if (!skipAuth) {
    const token = getStoredBearerToken();
    if (token) header.Authorization = `Bearer ${token}`;
  }

  const url = `${getApiBaseUrl()}${path.startsWith('/') ? path : `/${path}`}`;

  return new Promise<T>((resolve, reject) => {
    uni.request({
      url,
      method,
      data: method === 'GET' ? undefined : data,
      header,
      success(res) {
        const sc = res.statusCode ?? 0;
        const body = res.data as unknown;

        if (typeof body === 'object' && body !== null && 'code' in body) {
          const r = body as Result<T>;
          if (r.code === 200) {
            resolve(r.data as T);
            return;
          }
          if (r.code === 401) {
            clearAuth();
            reject(new ApiError('UNAUTHORIZED', r.message || '未登录或登录已失效', r.errorCode ?? null));
            return;
          }
          reject(new ApiError(String(r.code), r.message || '请求失败', r.errorCode ?? null));
          return;
        }

        if (sc === 401) {
          clearAuth();
          reject(new ApiError('UNAUTHORIZED', '登录已过期，请重新登录'));
          return;
        }
        if (sc === 403) {
          reject(new ApiError('HTTP_403', '无权限或设备未绑定', null));
          return;
        }
        if (sc >= 200 && sc < 300) {
          resolve(body as T);
          return;
        }
        reject(new ApiError('HTTP', `HTTP ${sc}`));
      },
      fail(err) {
        reject(new ApiError('NETWORK', err.errMsg || '网络请求失败'));
      },
    });
  });
}
