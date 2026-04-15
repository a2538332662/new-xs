<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
    </view>

    <view class="content">
      <view class="hero">
        <text class="h1 font-headline">欢迎回来</text>
        <text class="sub">使用微信 openId 登录（与后端 miniapp 接口一致）</text>
      </view>

      <view class="form">
        <view class="field">
          <text class="label">openId</text>
          <view class="inp_wrap">
            <text class="ico">🔑</text>
            <input v-model="openId" class="inp" placeholder="微信 openId 或联调占位 ID" />
          </view>
        </view>

        <view class="field">
          <text class="label">昵称（可选）</text>
          <view class="inp_wrap">
            <text class="ico">👤</text>
            <input v-model="nickname" class="inp" placeholder="展示用昵称" />
          </view>
        </view>

        <PresetAvatarPicker v-model="presetAvatarUrl" />

        <view class="field">
          <text class="label">或使用图片链接（可选，优先于自选）</text>
          <view class="inp_wrap">
            <text class="ico">🖼</text>
            <input v-model="customAvatarUrl" class="inp" placeholder="https://..." />
          </view>
        </view>

        <view class="btn_primary" @click="login">
          <text>{{ logging ? '登录中…' : loginBtnLabel }}</text><text class="chev">›</text>
        </view>

        <view v-if="mockAuthHint" class="mock_hint">
          <text>{{ mockAuthHint }}</text>
        </view>

        <view class="dev_row">
          <text class="dev_link" @click="enterDevMode">暂无后端？开发模式进入</text>
        </view>
      </view>

      <view class="footer">
        <text class="footer_txt">还没有账户？</text>
        <text class="footer_link" @click="goRegister">注册</text>
      </view>
      <view class="footer_note">
        <text>生产环境应由 wx.login 换取 openId</text>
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

const openId = ref('');
const nickname = ref('');
const presetAvatarUrl = ref('');
const customAvatarUrl = ref('');
const logging = ref(false);

const loginBtnLabel = computed(() => (isMockAuthEnabled() ? '进入应用（开发模式）' : '立即登录'));

const mockAuthHint = computed(() =>
  isMockAuthEnabled()
    ? '已开启 VITE_USE_MOCK_AUTH：无需后端即可进入（接口联调前先看 UI）。'
    : ''
);

function enterDevMode() {
  uni.setStorageSync(TOKEN_KEY, DEV_MOCK_TOKEN);
  writeAuthScope('dev-mock');
  uni.showToast({ title: '开发模式：未连接真实登录接口', icon: 'none' });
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
    enterDevMode();
    return;
  }
  if (!openId.value.trim()) {
    uni.showToast({ title: '请输入 openId', icon: 'none' });
    return;
  }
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
      uni.showToast({ title: '登录响应缺少 token', icon: 'none' });
      return;
    }
    uni.setStorageSync(TOKEN_KEY, res.token);
    const scope =
      String(res.openId || '').trim()
      || (res.userId != null ? `uid:${res.userId}` : '')
      || `oid:${openId.value.trim()}`;
    writeAuthScope(scope);
    uni.showToast({ title: '登录成功', icon: 'none' });
    uni.switchTab({ url: '/pages/dashboard/index' });
  } catch (e) {
    if (e instanceof ApiError && e.code === 'NETWORK') {
      uni.showModal({
        title: '无法连接后端',
        content: '是否使用开发模式进入？进入后设备列表、聊天等仍会请求失败，直至后端可用。',
        confirmText: '开发模式',
        cancelText: '取消',
        success(res) {
          if (res.confirm) enterDevMode();
        },
      });
      return;
    }
    uni.showToast({
      title: formatApiFailure(e, '登录失败'),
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
