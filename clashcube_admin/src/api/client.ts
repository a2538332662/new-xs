/**
 * 必须指向 **clashcube-backend**（本仓库 `clashcube-api`）的根地址，不要混用其它 Java 服务。
 * 本地：`VITE_ADMIN_API_BASE_URL=http://localhost:8080`
 * 线上：在构建/运行环境注入对应域名。
 */
export const ADMIN_API_BASE_URL =
  (import.meta as any).env?.VITE_ADMIN_API_BASE_URL?.toString().replace(/\/$/, '') ||
  'http://localhost:8080';

const TOKEN_KEY = 'cc_admin_token';

export function getAdminToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setAdminToken(token: string | null) {
  try {
    if (!token) localStorage.removeItem(TOKEN_KEY);
    else localStorage.setItem(TOKEN_KEY, token);
  } catch {
    // ignore
  }
  window.dispatchEvent(new Event('cc_admin_auth_change'));
}

export async function adminFetch<T>(path: string, init?: RequestInit): Promise<T> {
  const token = getAdminToken();
  const res = await fetch(`${ADMIN_API_BASE_URL}${path}`, {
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
      if (code === 'INVALID_CREDENTIALS') {
        throw new Error('邮箱或密码不正确；若尚未创建管理员，请先调用 /admin/api/auth/bootstrap 完成初始化。');
      }
      throw new Error('未登录或登录已过期。');
    }
    if (res.status === 403 && code === 'ADMIN_DISABLED') throw new Error('账号已禁用。');
    if (res.status === 403 && code === 'ADMIN_ROLE_REQUIRED') throw new Error('需要管理员角色权限。');
    if (res.status === 403 && code === 'PERMISSION_DENIED') throw new Error('当前账号没有该操作权限。');
    const fallback = body ? JSON.stringify(body) : await res.text().catch(() => '');
    throw new Error(`请求失败（${res.status}）：${fallback}`);
  }

  return (await res.json()) as T;
}

