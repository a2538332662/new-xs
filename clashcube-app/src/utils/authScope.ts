export const AUTH_SCOPE_KEY = 'cc_auth_scope_v1';

function decodeBase64Url(input: string): string {
  const b64 = input.replace(/-/g, '+').replace(/_/g, '/');
  const padded = b64 + '='.repeat((4 - (b64.length % 4)) % 4);
  try {
    if (typeof atob === 'function') return atob(padded);
  } catch {
    /* ignore */
  }
  return '';
}

export function readAuthScope(): string {
  try {
    return String(uni.getStorageSync(AUTH_SCOPE_KEY) || '').trim();
  } catch {
    return '';
  }
}

export function writeAuthScope(scope: string): void {
  const s = String(scope || '').trim();
  try {
    if (!s) {
      uni.removeStorageSync(AUTH_SCOPE_KEY);
      return;
    }
    uni.setStorageSync(AUTH_SCOPE_KEY, s);
  } catch {
    /* ignore */
  }
}

export function clearAuthScope(): void {
  try {
    uni.removeStorageSync(AUTH_SCOPE_KEY);
  } catch {
    /* ignore */
  }
}

export function resolveAuthScopeFromToken(token: string): string {
  const raw = String(token || '').trim().replace(/^bearer\s+/i, '');
  if (!raw) return '';
  const parts = raw.split('.');
  if (parts.length < 2) return '';
  const payloadRaw = decodeBase64Url(parts[1]);
  if (!payloadRaw) return '';
  try {
    const payload = JSON.parse(payloadRaw) as Record<string, unknown>;
    const sub = String(payload.sub || '').trim();
    if (sub) return `sub:${sub}`;
    const openId = String(payload.openId || payload.open_id || '').trim();
    if (openId) return `openid:${openId}`;
    const userId = String(payload.userId || payload.user_id || '').trim();
    if (userId) return `uid:${userId}`;
    const email = String(payload.email || '').trim();
    if (email) return `email:${email}`;
  } catch {
    return '';
  }
  return '';
}

export function getEffectiveAuthScope(): string {
  const stored = readAuthScope();
  if (stored) return stored;
  try {
    return resolveAuthScopeFromToken(String(uni.getStorageSync('cc_token') || ''));
  } catch {
    return '';
  }
}
