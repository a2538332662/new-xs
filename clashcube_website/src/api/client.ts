/** 与小程序联调文档一致；可通过 VITE_API_BASE_URL 覆盖 */
export const API_BASE_URL =
  (import.meta as any).env?.VITE_API_BASE_URL?.toString().replace(/\/$/, '') ||
  'http://localhost:8080';

export function getAuthToken(): string | null {
  try {
    return localStorage.getItem('cc_token');
  } catch {
    return null;
  }
}

export function setAuthToken(token: string | null) {
  try {
    if (!token) localStorage.removeItem('cc_token');
    else localStorage.setItem('cc_token', token);
  } catch {
    // ignore
  }
  window.dispatchEvent(new Event('cc_auth_change'));
}

export async function apiFetch<T>(path: string, init?: RequestInit): Promise<T> {
  const token = getAuthToken();
  const res = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(init?.headers || {}),
    },
  });

  if (!res.ok) {
    let body: any = null;
    try {
      body = await res.json();
    } catch {
      // ignore
    }

    const code = body?.error?.toString?.();
    if (res.status === 401) {
      throw new Error('邮箱或密码错误，或登录已过期。');
    }
    if (res.status === 403) {
      // Current backend may return 403 for anonymous requests on protected /api/** routes.
      // Treat it as "needs login" when no token is present or server says unauthorized/forbidden.
      if (!token || code === 'UNAUTHORIZED' || code === 'Forbidden') {
        throw new Error('请先登录。');
      }
    }
    if (res.status === 409 && code === 'EMAIL_EXISTS') {
      throw new Error('该邮箱已注册，请直接登录。');
    }
    if (res.status === 409 && code === 'ORDER_NOT_CANCELLABLE') {
      throw new Error('当前状态不可取消（仅待支付可取消）。');
    }
    if (res.status === 409 && code === 'DELIVERY_NOT_CONFIRMABLE') {
      throw new Error('当前无法确认收货（需已发货状态）。');
    }
    if (res.status === 400 && code === 'ORDER_NOT_PAYABLE') {
      throw new Error('订单当前不可支付。');
    }
    if (res.status === 400 && code === 'ORDER_CURRENCY_MISMATCH') {
      throw new Error('购物车中包含不同币种的商品，请分开下单。');
    }

    const fallback = body ? JSON.stringify(body) : await res.text().catch(() => '');
    throw new Error(`请求失败（${res.status}）：${fallback}`);
  }
  return (await res.json()) as T;
}

