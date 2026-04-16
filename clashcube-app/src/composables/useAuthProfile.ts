import { computed, ref } from 'vue';
import type { MeResponse } from '@/api/auth';
import { authMe } from '@/api/auth';
import { DEV_MOCK_TOKEN, TOKEN_KEY } from '@/config/api';
import { locale, t } from '@/locale/appLocale';

const me = ref<MeResponse | null>(null);
const loading = ref(false);
const noToken = ref(false);
const devMockToken = ref(false);

function maskOpenId(s: string): string {
  const t = s.trim();
  if (!t) return '';
  if (t.length <= 8) return `${t.slice(0, 2)}…`;
  return `${t.slice(0, 4)}…${t.slice(-4)}`;
}

function displayFromMe(m: MeResponse): string {
  const nick = m.nickname?.trim();
  if (nick) return nick;
  const em = m.email?.trim();
  if (em) {
    const at = em.indexOf('@');
    if (at > 0) return em.slice(0, at);
    return em;
  }
  if (m.userId != null) return t('auth.user_id', { id: String(m.userId) });
  return t('auth.user_default');
}

export async function refreshAuthProfile(): Promise<void> {
  let token: string;
  try {
    token = String(uni.getStorageSync(TOKEN_KEY) || '');
  } catch {
    token = '';
  }
  if (!token) {
    noToken.value = true;
    devMockToken.value = false;
    me.value = null;
    return;
  }
  noToken.value = false;
  if (token === DEV_MOCK_TOKEN) {
    devMockToken.value = true;
    me.value = null;
    return;
  }
  devMockToken.value = false;
  loading.value = true;
  try {
    const data = await authMe();
    me.value = data ?? null;
  } catch {
    me.value = null;
  } finally {
    loading.value = false;
  }
}

/**
 * 模块级共享：首页 / 设置 / 个人信息共用同一套 `authMe` 结果，保证头像与昵称一致。
 */
export function useAuthProfile() {
  const avatarSrc = computed(() => {
    const u = me.value?.avatarUrl?.trim();
    return u || '';
  });

  const displayName = computed(() => {
    void locale.value;
    if (noToken.value) return t('auth.not_signed_in');
    if (devMockToken.value) return t('auth.dev_mode');
    if (loading.value && !me.value) return t('auth.loading');
    if (me.value) return displayFromMe(me.value);
    return t('auth.user_default');
  });

  const initialLetter = computed(() => {
    void locale.value;
    if (loading.value && !me.value && !devMockToken.value && !noToken.value) return '?';
    const n = displayName.value.trim();
    if (!n) return '?';
    const ch = [...n][0];
    return ch ? ch.toUpperCase() : '?';
  });

  const subLine = computed(() => {
    void locale.value;
    if (noToken.value) return t('auth.sub_no_token');
    if (devMockToken.value) return t('auth.sub_dev_token');
    if (loading.value && !me.value) return t('auth.sub_syncing');
    if (!me.value) return t('auth.sub_no_me');
    const parts: string[] = [t('auth.clawos_user')];
    const oid = me.value.openId?.trim();
    if (oid) parts.push(`OpenID ${maskOpenId(oid)}`);
    else if (me.value.userId != null) parts.push(`ID ${me.value.userId}`);
    return parts.join(' · ');
  });

  return {
    me,
    loading,
    noToken,
    devMockToken,
    avatarSrc,
    displayName,
    initialLetter,
    subLine,
    refreshAuthProfile,
  };
}
