export const AUTH_SCOPE_KEY = 'cc_auth_scope_v1';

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
