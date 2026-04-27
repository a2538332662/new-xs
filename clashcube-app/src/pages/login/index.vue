<template>
  <view class="page">
    <view class="content">
      <view class="hero">
        <text class="title">{{ t('login.welcome') }}</text>
      </view>

      <view class="form_card">
        <view class="field">
          <text class="label">微信授权头像</text>
          <!-- #ifdef MP-WEIXIN -->
          <button class="avatar_btn" open-type="chooseAvatar" @chooseavatar="onChooseAvatar">
            <view class="avatar_selector">
              <image v-if="avatarPreview" class="avatar_img" :src="avatarPreview" mode="aspectFill" />
              <view v-else class="avatar_placeholder">
                <text>{{ nicknameInitial }}</text>
              </view>
              <text class="avatar_hint">{{ avatarPreview ? '已选择微信头像' : '点击获取微信头像和昵称' }}</text>
            </view>
          </button>
          <!-- #endif -->
          <!-- #ifndef MP-WEIXIN -->
          <view class="avatar_selector">
            <view class="avatar_placeholder">
              <text>{{ nicknameInitial }}</text>
            </view>
            <text class="avatar_hint">请在微信小程序内授权头像</text>
          </view>
          <!-- #endif -->
        </view>

        <view class="field">
          <text class="label">微信昵称</text>
          <view class="input_shell">
            <!-- #ifdef MP-WEIXIN -->
            <input
              v-model="nickname"
              class="input"
              type="nickname"
              placeholder="点击获取微信昵称和ID"
              @input="onNicknameInput"
            />
            <!-- #endif -->
            <!-- #ifndef MP-WEIXIN -->
            <input
              v-model="nickname"
              class="input"
              placeholder="请在微信小程序内填写昵称"
              @input="onNicknameInput"
            />
            <!-- #endif -->
          </view>
        </view>

        <view class="login_btn" @click="login">
          <text>{{ logging ? '登录中...' : '微信登录' }}</text>
        </view>

        <view v-if="mockAuthHint" class="mock_hint">
          <text>{{ mockAuthHint }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { authLogin } from '@/api/auth';
import { DEV_MOCK_TOKEN, isMockAuthEnabled, TOKEN_KEY } from '@/config/api';
import { resolveAuthScopeFromToken, writeAuthScope } from '@/utils/authScope';
import { ApiError, formatApiFailure } from '@/utils/ApiError';
import { locale, t } from '@/locale/appLocale';

const logging = ref(false);
const nickname = ref('');
const avatarPreview = ref('');
const authorizedCode = ref('');

const LOGIN_SUCCESS_PAUSE_MS = 500;
const LOGIN_AFTER_TOAST_NAV_MS = 1000;

const mockAuthHint = computed(() => {
  void locale.value;
  return isMockAuthEnabled() ? t('login.mock_hint') : '';
});

const nicknameInitial = computed(() => {
  const text = nickname.value.trim();
  return text ? text.slice(0, 1).toUpperCase() : 'W';
});

function delay(ms: number) {
  return new Promise<void>((resolve) => {
    setTimeout(resolve, ms);
  });
}

async function enterDevMode() {
  uni.setStorageSync(TOKEN_KEY, DEV_MOCK_TOKEN);
  writeAuthScope('dev-mock');
  await delay(LOGIN_SUCCESS_PAUSE_MS);
  uni.showToast({ title: t('login.toast_dev_entered'), icon: 'success', duration: 1800 });
  await delay(LOGIN_AFTER_TOAST_NAV_MS);
  uni.switchTab({ url: '/pages/dashboard/index' });
}

function wxLogin(): Promise<string> {
  return new Promise((resolve, reject) => {
    uni.login({
      provider: 'weixin',
      success(res) {
        if (res.code) {
          resolve(res.code);
          return;
        }
        reject(new Error('missing wx.login code'));
      },
      fail(err) {
        reject(err);
      },
    });
  });
}

function onChooseAvatar(e: { detail?: { avatarUrl?: string } }) {
  const avatarUrl = String(e?.detail?.avatarUrl || '').trim();
  if (!avatarUrl) {
    uni.showModal({
      title: '授权失败',
      content: '没有拿到微信头像，请重试。',
      showCancel: false,
      confirmText: '知道了',
    });
    return;
  }
  avatarPreview.value = avatarUrl;
}

function onNicknameInput(e: { detail?: { value?: string } }) {
  const value = String(e?.detail?.value || '').trim();
  nickname.value = value;
}

async function ensureLoginCode() {
  if (authorizedCode.value) return authorizedCode.value;
  authorizedCode.value = await wxLogin();
  return authorizedCode.value;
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

  if (!avatarPreview.value.trim() || !nickname.value.trim()) {
    uni.showModal({
      title: '拒绝登录',
      content: '请先点击头像和昵称，完成微信头像与昵称授权后再登录。',
      showCancel: false,
      confirmText: '知道了',
    });
    return;
  }

  if (logging.value) return;
  logging.value = true;
  try {
    const code = await ensureLoginCode();
    const body: { openId: string; nickname?: string; avatarUrl?: string } = {
      openId: `wxcode:${code}`,
      nickname: nickname.value.trim(),
      avatarUrl: avatarPreview.value.trim(),
    };

    const res = await authLogin(body);
    if (!res?.token) {
      uni.showToast({ title: t('login.toast_no_token'), icon: 'none' });
      return;
    }

    uni.setStorageSync(TOKEN_KEY, res.token);
    const scope =
      resolveAuthScopeFromToken(res.token)
      || String(res.openId || '').trim()
      || (res.userId != null ? `uid:${res.userId}` : '')
      || '';
    if (scope) writeAuthScope(scope);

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
.page{min-height:100vh;background:#ffffff;}
.content{padding:72px 28px 32px;}
.hero{margin-bottom:22px;}
.title{display:block;font-size:28px;font-weight:900;color:#111827;letter-spacing:-0.03em;}
.form_card{display:flex;flex-direction:column;gap:16px;}
.field{display:flex;flex-direction:column;gap:8px;}
.label{font-size:12px;font-weight:700;color:#6b7280;}
.avatar_btn{padding:0;border:0;background:transparent;line-height:inherit;border-radius:18px;}
.avatar_btn::after{border:none;}
.avatar_selector{display:flex;align-items:center;gap:12px;padding:14px 14px;border-radius:18px;background:#f8fafc;border:1px solid #eef2f7;}
.avatar_img,.avatar_placeholder{width:54px;height:54px;border-radius:16px;flex-shrink:0;}
.avatar_placeholder{display:flex;align-items:center;justify-content:center;background:#e8efff;color:#2563eb;font-size:22px;font-weight:800;}
.avatar_hint{font-size:14px;color:#4b5563;font-weight:600;text-align:left;}
.input_shell{padding:14px 16px;border-radius:18px;background:#f8fafc;border:1px solid #eef2f7;}
.input{font-size:15px;color:#111827;}
.login_btn{margin-top:6px;height:50px;border-radius:18px;display:flex;align-items:center;justify-content:center;background:linear-gradient(180deg,#4b68ff 0%,#3559ff 100%);box-shadow:0 10px 24px rgba(53,89,255,.22);color:#ffffff;font-size:17px;font-weight:800;}
.mock_hint{padding:10px 12px;border-radius:12px;background:rgba(53,89,255,.08);font-size:11px;line-height:1.45;color:#64748b;}
</style>
