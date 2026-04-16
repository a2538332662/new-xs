<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
    </view>

    <view class="content">
      <view class="hero">
        <text class="h1 font-headline">{{ t('login.welcome') }}</text>
        <text class="sub">{{ t('login.sub') }}</text>
      </view>

      <view class="form">
        <view class="field">
          <text class="label">{{ t('login.label_openid') }}</text>
          <view class="inp_wrap">
            <text class="ico">🔑</text>
            <input v-model="openId" class="inp" :placeholder="t('login.ph_openid')" />
          </view>
        </view>

        <view class="field">
          <text class="label">{{ t('login.label_nickname') }}</text>
          <view class="inp_wrap">
            <text class="ico">👤</text>
            <input v-model="nickname" class="inp" :placeholder="t('login.ph_nickname')" />
          </view>
        </view>

        <PresetAvatarPicker v-model="presetAvatarUrl" />

        <view class="field">
          <text class="label">{{ t('login.label_avatar_url') }}</text>
          <view class="inp_wrap">
            <text class="ico">🖼</text>
            <input v-model="customAvatarUrl" class="inp" placeholder="https://..." />
          </view>
        </view>

        <view class="btn_primary" @click="login">
          <text>{{ logging ? t('login.logging') : loginBtnLabel }}</text><text class="chev">›</text>
        </view>

        <view v-if="mockAuthHint" class="mock_hint">
          <text>{{ mockAuthHint }}</text>
        </view>

        <view class="dev_row">
          <text class="dev_link" @click="enterDevMode">{{ t('login.dev_link') }}</text>
        </view>
      </view>

      <view class="footer">
        <text class="footer_txt">{{ t('login.footer_no_account') }}</text>
        <text class="footer_link" @click="goRegister">{{ t('login.register') }}</text>
      </view>
      <view class="footer_note">
        <text>{{ t('login.footer_note') }}</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import PresetAvatarPicker from '@/components/auth/PresetAvatarPicker.vue';
import { authLogin } from '@/api/auth';
import { DEV_MOCK_TOKEN, isMockAuthEnabled, TOKEN_KEY } from '@/config/api';
import { writeAuthScope } from '@/utils/authScope';
import { ApiError, formatApiFailure } from '@/utils/ApiError';
import { locale, t } from '@/locale/appLocale';

const openId = ref('');
const nickname = ref('');
const presetAvatarUrl = ref('');
const customAvatarUrl = ref('');
const logging = ref(false);

/** 登录接口成功后，稍停再提示成功（避免界面闪得太快） */
const LOGIN_SUCCESS_PAUSE_MS = 500;
/** 展示「登录成功」后再停留片刻再跳转，便于用户看到反馈 */
const LOGIN_AFTER_TOAST_NAV_MS = 1000;

const loginBtnLabel = computed(() => {
  void locale.value;
  return isMockAuthEnabled() ? t('login.btn_mock') : t('login.btn_submit');
});

function delay(ms: number) {
  return new Promise<void>((resolve) => {
    setTimeout(resolve, ms);
  });
}

const mockAuthHint = computed(() => {
  void locale.value;
  return isMockAuthEnabled() ? t('login.mock_hint') : '';
});

async function enterDevMode() {
  uni.setStorageSync(TOKEN_KEY, DEV_MOCK_TOKEN);
  writeAuthScope('dev-mock');
  await delay(LOGIN_SUCCESS_PAUSE_MS);
  uni.showToast({ title: t('login.toast_dev_entered'), icon: 'success', duration: 1800 });
  await delay(LOGIN_AFTER_TOAST_NAV_MS);
  uni.switchTab({ url: '/pages/dashboard/index' });
}

function back() {
  uni.switchTab({ url: '/pages/dashboard/index' });
}
function goRegister() {
  uni.navigateTo({ url: '/pages/register/index' });
}

async function login() {
  if (isMockAuthEnabled()) {
    if (logging.value) return;
    logging.value = true;
    try {
      await enterDevMode();
    } finally {
      logging.value = false;
    }
    return;
  }
  if (!openId.value.trim()) {
    uni.showToast({ title: t('login.toast_need_openid'), icon: 'none' });
    return;
  }
  if (logging.value) return;
  logging.value = true;
  try {
    const body: { openId: string; nickname?: string; avatarUrl?: string } = {
      openId: openId.value.trim(),
    };
    if (nickname.value.trim()) body.nickname = nickname.value.trim();
    const avatar = customAvatarUrl.value.trim() || presetAvatarUrl.value.trim();
    if (avatar) body.avatarUrl = avatar;
    const res = await authLogin(body);
    if (!res?.token) {
      uni.showToast({ title: t('login.toast_no_token'), icon: 'none' });
      return;
    }
    uni.setStorageSync(TOKEN_KEY, res.token);
    const scope =
      String(res.openId || '').trim()
      || (res.userId != null ? `uid:${res.userId}` : '')
      || `oid:${openId.value.trim()}`;
    writeAuthScope(scope);
    await delay(LOGIN_SUCCESS_PAUSE_MS);
    uni.showToast({ title: t('login.toast_success'), icon: 'success', duration: 1800 });
    await delay(LOGIN_AFTER_TOAST_NAV_MS);
    uni.switchTab({ url: '/pages/dashboard/index' });
  } catch (e) {
    if (e instanceof ApiError && e.code === 'NETWORK') {
      uni.showModal({
        title: t('login.modal_backend_title'),
        content: t('login.modal_backend_content'),
        confirmText: t('login.modal_dev'),
        cancelText: t('common.cancel'),
        async success(res) {
          if (res.confirm) await enterDevMode();
        },
      });
      return;
    }
    uni.showToast({
      title: formatApiFailure(e, t('login.fail')),
      icon: 'none',
    });
  } finally {
    logging.value = false;
  }
}
</script>

<style scoped>
.page{min-height:100vh;background:var(--background);}
.header{position:fixed;top:0;left:0;right:0;max-width:420px;margin:0 auto;height:64px;display:flex;align-items:center;padding:0 24px;z-index:40;}
.icon_btn{width:36px;height:36px;border-radius:999px;display:flex;align-items:center;justify-content:center;color:var(--onSurfaceVariant);}
.content{padding-top:96px;padding-left:32px;padding-right:32px;max-width:420px;margin:0 auto;}
.hero{margin-bottom:34px;}
.h1{font-size:34px;font-weight:900;color:var(--onSurface);letter-spacing:-.5px;}
.sub{margin-top:8px;font-size:13px;color:var(--onSurfaceVariant);}
.form{display:flex;flex-direction:column;gap:18px;}
.field{display:flex;flex-direction:column;gap:8px;}
.label{font-size:11px;font-weight:900;color:rgba(65,71,84,.6);letter-spacing:.18em;text-transform:uppercase;margin-left:6px;}
.inp_wrap{position:relative;background:var(--surfaceLow);border-radius:18px;padding:14px 16px 14px 44px;}
.ico{position:absolute;left:16px;top:16px;opacity:.55;}
.inp{font-size:14px;color:var(--onSurface);}
.btn_primary{margin-top:4px;border-radius:18px;padding:16px 18px;display:flex;align-items:center;justify-content:center;gap:8px;background:linear-gradient(135deg,var(--primary),var(--primaryContainer));color:var(--onPrimary);font-weight:900;font-size:16px;box-shadow:0 12px 26px rgba(0,89,187,.18);}
.chev{font-size:18px;font-weight:900;}
.mock_hint{margin-top:10px;padding:10px 12px;border-radius:12px;background:rgba(0,89,187,.08);font-size:11px;line-height:1.45;color:var(--onSurfaceVariant);}
.dev_row{margin-top:14px;display:flex;justify-content:center;}
.dev_link{font-size:13px;font-weight:700;color:#64748b;text-decoration:underline;}
.footer{margin-top:40px;display:flex;justify-content:center;gap:8px;font-size:13px;color:var(--onSurfaceVariant);}
.footer_link{font-weight:900;color:var(--primary);}
.footer_note{margin-top:12px;display:flex;justify-content:center;font-size:11px;color:var(--onSurfaceVariant);text-align:center;line-height:1.4;}
</style>
