<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
    </view>

    <view class="content">
      <view class="hero">
        <text class="h1 font-headline">{{ t('register.title') }}</text>
        <text class="sub">{{ t('register.sub') }}</text>
      </view>

      <view class="form">
        <view class="field">
          <text class="label">{{ t('login.label_openid') }}</text>
          <view class="inp_wrap">
            <text class="ico">🔑</text>
            <input v-model="openId" class="inp" :placeholder="t('register.ph_openid')" />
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

        <view class="btn_primary" @click="submit">
          <text>{{ submitting ? t('register.submitting') : btnLabel }}</text><text class="chev">›</text>
        </view>

        <view v-if="mockAuthHint" class="mock_hint">
          <text>{{ mockAuthHint }}</text>
        </view>

        <view class="dev_row">
          <text class="dev_link" @click="enterDevMode">{{ t('login.dev_link') }}</text>
        </view>
      </view>

      <view class="footer">
        <text class="footer_txt">{{ t('register.footer_has_account') }}</text>
        <text class="footer_link" @click="goLogin">{{ t('register.go_login') }}</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import PresetAvatarPicker from '@/components/auth/PresetAvatarPicker.vue';
import { authLogin } from '@/api/auth';
import { DEV_MOCK_TOKEN, isMockAuthEnabled, TOKEN_KEY } from '@/config/api';
import { ApiError, formatApiFailure } from '@/utils/ApiError';
import { locale, t } from '@/locale/appLocale';

const openId = ref('');
const nickname = ref('');
const presetAvatarUrl = ref('');
const customAvatarUrl = ref('');
const submitting = ref(false);

const btnLabel = computed(() => {
  void locale.value;
  return isMockAuthEnabled() ? t('register.btn_mock') : t('register.btn');
});

const mockAuthHint = computed(() => {
  void locale.value;
  return isMockAuthEnabled() ? t('register.mock_hint') : '';
});

function enterDevMode() {
  uni.setStorageSync(TOKEN_KEY, DEV_MOCK_TOKEN);
  uni.showToast({ title: t('register.toast_dev'), icon: 'none' });
  uni.switchTab({ url: '/pages/dashboard/index' });
}

function back() {
  uni.redirectTo({ url: '/pages/login/index' });
}
function goLogin() {
  uni.redirectTo({ url: '/pages/login/index' });
}

async function submit() {
  if (isMockAuthEnabled()) {
    enterDevMode();
    return;
  }
  if (!openId.value.trim()) {
    uni.showToast({ title: t('login.toast_need_openid'), icon: 'none' });
    return;
  }
  submitting.value = true;
  try {
    const body: { openId: string; nickname?: string; avatarUrl?: string } = {
      openId: openId.value.trim(),
    };
    if (nickname.value.trim()) body.nickname = nickname.value.trim();
    const avatar = customAvatarUrl.value.trim() || presetAvatarUrl.value.trim();
    if (avatar) body.avatarUrl = avatar;
    const res = await authLogin(body);
    if (!res?.token) {
      uni.showToast({ title: t('register.toast_no_token'), icon: 'none' });
      return;
    }
    uni.setStorageSync(TOKEN_KEY, res.token);
    uni.showToast({ title: t('register.toast_ok'), icon: 'none' });
    uni.switchTab({ url: '/pages/dashboard/index' });
  } catch (e) {
    if (e instanceof ApiError && e.code === 'NETWORK') {
      uni.showModal({
        title: t('register.modal_backend_title'),
        content: t('register.modal_backend_content'),
        confirmText: t('login.modal_dev'),
        cancelText: t('common.cancel'),
        success(res) {
          if (res.confirm) enterDevMode();
        },
      });
      return;
    }
    uni.showToast({
      title: formatApiFailure(e, t('register.fail')),
      icon: 'none',
    });
  } finally {
    submitting.value = false;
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
.sub{margin-top:8px;font-size:13px;color:var(--onSurfaceVariant);line-height:1.45;}
.form{display:flex;flex-direction:column;gap:18px;}
.field{display:flex;flex-direction:column;gap:8px;}
.label{font-size:11px;font-weight:900;color:rgba(65,71,84,.6);letter-spacing:.18em;text-transform:uppercase;margin-left:6px;}
.inp_wrap{position:relative;background:var(--surfaceLow);border-radius:18px;padding:14px 16px 14px 44px;}
.ico{position:absolute;left:16px;top:16px;opacity:.55;}
.inp{font-size:14px;color:var(--onSurface);}
.btn_primary{margin-top:6px;border-radius:18px;padding:16px 18px;display:flex;align-items:center;justify-content:center;gap:8px;background:linear-gradient(135deg,var(--primary),var(--primaryContainer));color:var(--onPrimary);font-weight:900;font-size:16px;box-shadow:0 12px 26px rgba(0,89,187,.18);}
.chev{font-size:18px;font-weight:900;}
.mock_hint{margin-top:10px;padding:10px 12px;border-radius:12px;background:rgba(0,89,187,.08);font-size:11px;line-height:1.45;color:var(--onSurfaceVariant);}
.dev_row{margin-top:14px;display:flex;justify-content:center;}
.dev_link{font-size:13px;font-weight:700;color:#64748b;text-decoration:underline;}
.footer{margin-top:40px;display:flex;justify-content:center;gap:8px;font-size:13px;color:var(--onSurfaceVariant);}
.footer_link{font-weight:900;color:var(--primary);}
</style>
