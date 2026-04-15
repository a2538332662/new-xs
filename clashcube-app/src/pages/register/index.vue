<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
    </view>

    <view class="content">
      <view class="hero">
        <text class="h1 font-headline">加入 ClawOS</text>
        <text class="sub">后端无独立注册接口：首次调用登录接口即创建账号并下发 token（与登录页相同）。</text>
      </view>

      <view class="form">
        <view class="field">
          <text class="label">openId</text>
          <view class="inp_wrap">
            <text class="ico">🔑</text>
            <input v-model="openId" class="inp" placeholder="微信 openId 或联调新用户 ID" />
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

        <view class="btn_primary" @click="submit">
          <text>{{ submitting ? '提交中…' : btnLabel }}</text><text class="chev">›</text>
        </view>

        <view v-if="mockAuthHint" class="mock_hint">
          <text>{{ mockAuthHint }}</text>
        </view>

        <view class="dev_row">
          <text class="dev_link" @click="enterDevMode">暂无后端？开发模式进入</text>
        </view>
      </view>

      <view class="footer">
        <text class="footer_txt">已有账户？</text>
        <text class="footer_link" @click="goLogin">立即登录</text>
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

const openId = ref('');
const nickname = ref('');
const presetAvatarUrl = ref('');
const customAvatarUrl = ref('');
const submitting = ref(false);

const btnLabel = computed(() => (isMockAuthEnabled() ? '进入应用（开发模式）' : '注册并登录'));

const mockAuthHint = computed(() =>
  isMockAuthEnabled()
    ? '已开启 VITE_USE_MOCK_AUTH：与登录页相同，可直接进入主流程。'
    : ''
);

function enterDevMode() {
  uni.setStorageSync(TOKEN_KEY, DEV_MOCK_TOKEN);
  uni.showToast({ title: '开发模式：未连接真实登录接口', icon: 'none' });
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
    uni.showToast({ title: '请输入 openId', icon: 'none' });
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
      uni.showToast({ title: '响应缺少 token', icon: 'none' });
      return;
    }
    uni.setStorageSync(TOKEN_KEY, res.token);
    uni.showToast({ title: '注册成功', icon: 'none' });
    uni.switchTab({ url: '/pages/dashboard/index' });
  } catch (e) {
    if (e instanceof ApiError && e.code === 'NETWORK') {
      uni.showModal({
        title: '无法连接后端',
        content: '是否使用开发模式进入？',
        confirmText: '开发模式',
        cancelText: '取消',
        success(res) {
          if (res.confirm) enterDevMode();
        },
      });
      return;
    }
    uni.showToast({
      title: formatApiFailure(e, '注册失败'),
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
