<template>
  <view class="page">
    <view class="header">
      <view class="header_side header_side_l">
        <view class="back_btn" @click="goDashboard">
          <CcIcon name="arrow-left" :size="22" color="#2563eb" />
        </view>
      </view>
      <text class="title_center font-headline">{{ t('settings.title') }}</text>
      <view class="header_side header_side_r">
        <text class="logo_mark font-headline">ClawOS</text>
      </view>
    </view>

    <view class="content" :class="enterClass">
      <view class="profile_card">
        <image
          v-if="avatarSrc"
          class="profile_avatar"
          :src="avatarSrc"
          mode="aspectFill"
        />
        <view v-else class="profile_avatar profile_avatar_ph"><text>{{ initialLetter }}</text></view>
        <view class="profile_meta">
          <text class="profile_name">{{ displayName }}</text>
          <text class="profile_role">{{ subLine }}</text>
        </view>
        <text class="profile_edit" @click="goProfile">{{ t('settings.profile_edit') }}</text>
      </view>

      <view class="list">
        <view class="row" @click="goProfile">
          <view class="row_l">
            <view class="row_icon">
              <CcIcon name="user" :size="22" color="#334155" />
            </view>
            <text class="row_t">{{ t('settings.row_profile') }}</text>
          </view>
          <CcIcon name="chevron-right" :size="20" color="#94a3b8" />
        </view>

        <view class="row" @click="goFirmware">
          <view class="row_l">
            <view class="row_icon">
              <CcIcon name="refresh-cw" :size="22" color="#334155" />
            </view>
            <text class="row_t">{{ t('settings.row_firmware') }}</text>
          </view>
          <view class="row_r">
            <text class="badge_new">NEW</text>
            <CcIcon name="chevron-right" :size="20" color="#94a3b8" />
          </view>
        </view>

        <view class="row row_tall" @click="goLanguage">
          <view class="row_l">
            <view class="row_icon">
              <CcIcon name="globe" :size="22" color="#334155" />
            </view>
            <view class="col">
              <text class="row_t">{{ t('settings.row_language') }}</text>
              <text class="row_sub">{{ currentLangLabel }}</text>
            </view>
          </view>
          <CcIcon name="chevron-right" :size="20" color="#94a3b8" />
        </view>

        <view class="row" @click="goDeviceConfig">
          <view class="row_l">
            <view class="row_icon">
              <CcIcon name="brain" :size="22" color="#334155" />
            </view>
            <view class="col">
              <text class="row_t">{{ t('settings.row_api') }}</text>
              <text class="row_sub">{{ t('settings.row_api_sub') }}</text>
            </view>
          </view>
          <CcIcon name="chevron-right" :size="20" color="#94a3b8" />
        </view>

        <view class="row" @click="goSubscription">
          <view class="row_l">
            <view class="row_icon">
              <CcIcon name="credit-card" :size="22" color="#334155" />
            </view>
            <text class="row_t">{{ t('settings.row_subscription') }}</text>
          </view>
          <CcIcon name="chevron-right" :size="20" color="#94a3b8" />
        </view>

        <view class="row" @click="goSecurity">
          <view class="row_l">
            <view class="row_icon">
              <CcIcon name="shield" :size="22" color="#334155" />
            </view>
            <text class="row_t">{{ t('settings.row_security') }}</text>
          </view>
          <CcIcon name="chevron-right" :size="20" color="#94a3b8" />
        </view>

        <view class="row">
          <view class="row_l">
            <view class="row_icon">
              <CcIcon name="info" :size="22" color="#334155" />
            </view>
            <text class="row_t">{{ t('settings.row_about') }}</text>
          </view>
          <CcIcon name="chevron-right" :size="20" color="#94a3b8" />
        </view>

        <view class="row row_danger" @click="confirmResetLocal">
          <view class="row_l">
            <view class="row_icon">
              <CcIcon name="rotate-ccw" :size="22" color="#b91c1c" />
            </view>
            <view class="col">
              <text class="row_t row_t_danger">{{ t('settings.row_clear') }}</text>
              <text class="row_sub">{{ t('settings.row_clear_sub') }}</text>
            </view>
          </view>
          <CcIcon name="chevron-right" :size="20" color="#94a3b8" />
        </view>

        <view
          class="row row_logout"
          :class="{ row_logout_busy: logoutLoading }"
          @click="onLogoutClick"
        >
          <view v-if="logoutLoading" class="logout_spinner" aria-hidden="true" />
          <CcIcon v-else name="log-out" :size="20" color="#a30000" />
          <text class="logout_txt">{{ t('settings.logout') }}</text>
        </view>
        <text class="logout_hint">{{ t('settings.logout_hint') }}</text>
      </view>

      <view class="footer_block">
        <text class="device_id">{{ t('settings.device_uuid') }} {{ footerDevice || t('settings.unbound') }}</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { getCurrentDeviceUuid } from '@/api/device';
import { locale, syncTabBarTexts, t } from '@/locale/appLocale';
import CcIcon from '@/components/cc/CcIcon.vue';
import { useAuthProfile } from '@/composables/useAuthProfile';
import { useTabPageEnter } from '@/composables/useTabPageEnter';
import { TOKEN_KEY } from '@/config/api';
import { clearAuthScope } from '@/utils/authScope';
import { CHAT_SESSION_PREFIX } from '@/utils/chatSessionStorage';
import { clearAllClashcubeLocalData } from '@/utils/clearLocalAppState';

const enterClass = useTabPageEnter();
const { avatarSrc, displayName, initialLetter, subLine, refreshAuthProfile } = useAuthProfile();

const footerDevice = ref('');
const logoutLoading = ref(false);
/** 退出前展示加载态的时长（毫秒），再清理会话并跳转登录页 */
const LOGOUT_UI_DELAY_MS = 900;

const currentLangLabel = computed(() => (locale.value === 'en' ? t('language.en') : t('language.zh')));

onShow(() => {
  syncTabBarTexts();
  logoutLoading.value = false;
  footerDevice.value = getCurrentDeviceUuid();
  refreshAuthProfile();
});

function goDashboard() {
  uni.switchTab({ url: '/pages/dashboard/index' });
}
function goProfile() {
  uni.navigateTo({ url: '/pages/profile/index' });
}
function goFirmware() {
  uni.navigateTo({ url: '/pages/firmware/index' });
}
function goLanguage() {
  uni.navigateTo({ url: '/pages/language/index' });
}
function goDeviceConfig() {
  uni.navigateTo({ url: '/pages/device-config/index' });
}
function goSubscription() {
  uni.showToast({ title: t('settings.subscription_unavailable'), icon: 'none' });
}
function goSecurity() {
  uni.navigateTo({ url: '/pages/security/index' });
}
function confirmResetLocal() {
  uni.showModal({
    title: t('settings.clear_title'),
    content: t('settings.clear_content'),
    confirmText: t('settings.clear_ok'),
    confirmColor: '#b91c1c',
    success(res) {
      if (!res.confirm) return;
      clearAllClashcubeLocalData();
      footerDevice.value = '';
      refreshAuthProfile();
      uni.showToast({ title: t('settings.clear_toast'), icon: 'none' });
      uni.navigateTo({ url: '/pages/login/index' });
    },
  });
}

function performLogoutCleanup() {
  try {
    uni.removeStorageSync(TOKEN_KEY);
    clearAuthScope();
    /** 保留当前选中设备：服务端 mock 开通按账号保存，再登录同一 openId 仍可用 */
    const info = uni.getStorageInfoSync();
    for (const k of info.keys || []) {
      if (typeof k === 'string' && k.startsWith(CHAT_SESSION_PREFIX)) {
        try {
          uni.removeStorageSync(k);
        } catch {
          /* ignore */
        }
      }
    }
  } catch {
    /* ignore */
  }
}

function onLogoutClick() {
  if (logoutLoading.value) return;
  logoutLoading.value = true;
  setTimeout(() => {
    performLogoutCleanup();
    uni.navigateTo({
      url: '/pages/login/index',
      fail() {
        logoutLoading.value = false;
        uni.showToast({ title: t('settings.login_nav_fail'), icon: 'none' });
      },
    });
  }, LOGOUT_UI_DELAY_MS);
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding-bottom: 120px;
  background: var(--background);
}
.header {
  position: fixed;
  left: 0;
  right: 0;
  top: var(--status-bar-height, 0px);
  z-index: 40;
  max-width: 512px;
  margin: 0 auto;
  height: 56px;
  padding: 0 16px 0 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #ffffff;
  border-bottom: 1px solid rgba(241, 245, 249, 0.95);
  box-sizing: border-box;
}
.header_side {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
}
.header_side_l {
  justify-content: flex-start;
}
.header_side_r {
  justify-content: flex-end;
}
.title_center {
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  max-width: 50%;
  text-align: center;
  font-size: 17px;
  font-weight: 700;
  color: #0f172a;
  pointer-events: none;
}
.back_btn {
  width: 40px;
  height: 40px;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.logo_mark {
  font-size: 17px;
  font-weight: 800;
  color: #2563eb;
  letter-spacing: -0.4px;
}
.content {
  padding-top: calc(72px + var(--status-bar-height, 0px));
  padding-left: 16px;
  padding-right: 16px;
  padding-bottom: 24px;
  max-width: 512px;
  margin: 0 auto;
}
.profile_card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  border-radius: 16px;
  background: #ffffff;
  margin-bottom: 16px;
  box-shadow:
    0 1px 2px rgba(15, 23, 42, 0.04),
    0 4px 12px rgba(15, 23, 42, 0.04);
  border: 1px solid rgba(241, 245, 249, 0.9);
}
.profile_avatar {
  width: 64px;
  height: 64px;
  border-radius: 999px;
  flex-shrink: 0;
}
.profile_avatar_ph {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  font-weight: 800;
  color: #2563eb;
  background: rgba(37, 99, 235, 0.1);
}
.profile_meta {
  flex: 1;
  min-width: 0;
}
.profile_name {
  display: block;
  font-size: 17px;
  font-weight: 700;
  color: #0f172a;
}
.profile_role {
  display: block;
  margin-top: 4px;
  font-size: 13px;
  color: #64748b;
}
.profile_edit {
  font-size: 14px;
  font-weight: 600;
  color: #2563eb;
  flex-shrink: 0;
}
.list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 18px;
  min-height: 52px;
  box-sizing: border-box;
  background: #ffffff;
  border-radius: 16px;
  box-shadow:
    0 1px 2px rgba(15, 23, 42, 0.04),
    0 4px 12px rgba(15, 23, 42, 0.04);
  border: 1px solid rgba(241, 245, 249, 0.95);
}
.row_tall {
  align-items: center;
  padding-top: 14px;
  padding-bottom: 14px;
}
.row_l {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
  flex: 1;
}
.row_icon {
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}
.col {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
}
.row_t {
  font-size: 15px;
  font-weight: 500;
  color: #0f172a;
}
.row_sub {
  font-size: 12px;
  color: #64748b;
  line-height: 1.3;
}
.row_r {
  display: flex;
  align-items: center;
  gap: 12px;
}
.badge_new {
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.08em;
  padding: 3px 8px;
  border-radius: 999px;
  background: #2563eb;
  color: #ffffff;
}
.row_danger {
  align-items: flex-start;
}
.row_t_danger {
  color: #b91c1c;
}
/* 与示意图一致：浅粉底、深红描边与字色，图标+文案整体居中 */
.row_logout {
  justify-content: center;
  gap: 8px;
  padding-top: 14px;
  padding-bottom: 14px;
  background: #ffe8e8;
  border: 1px solid #a30000;
  border-radius: 24px;
  box-shadow:
    0 1px 2px rgba(163, 0, 0, 0.06),
    0 2px 8px rgba(163, 0, 0, 0.04);
}
.row_logout_busy {
  pointer-events: none;
  opacity: 0.92;
}
.logout_txt {
  font-size: 16px;
  font-weight: 600;
  color: #a30000;
}
.logout_spinner {
  width: 18px;
  height: 18px;
  border-radius: 999px;
  border: 2px solid rgba(163, 0, 0, 0.22);
  border-top-color: #a30000;
  flex-shrink: 0;
  animation: logout_spin 0.65s linear infinite;
}
@keyframes logout_spin {
  to {
    transform: rotate(360deg);
  }
}
.logout_hint {
  display: block;
  padding: 0 8px 8px;
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.45;
}
.footer_block {
  margin-top: 24px;
}
.device_id {
  display: block;
  text-align: center;
  margin-top: 20px;
  font-size: 11px;
  color: #94a3b8;
  letter-spacing: 0.14em;
}

/* #ifdef MP-WEIXIN */
.header {
  /* 预留微信右上角胶囊按钮区域，避免标题/品牌被遮挡 */
  padding-right: 104px;
}
.title_center {
  max-width: 42%;
}
.logo_mark {
  opacity: 0;
}
/* #endif */
</style>
