<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">个人信息</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <view class="card">
        <view class="profile_row">
          <image
            v-if="avatarSrc"
            class="avatar_img"
            :src="avatarSrc"
            mode="aspectFill"
          />
          <view v-else class="avatar"><text>{{ initialLetter }}</text></view>
          <view>
            <text class="name font-headline">{{ displayName }}</text>
            <text class="sub">{{ subLine }}</text>
          </view>
        </view>
      </view>

      <view class="card muted">
        <text class="muted_title">登录活动</text>
        <text class="login_note">{{ LOGIN_ACTIVITY_HINT }}</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app';
import { useAuthProfile } from '@/composables/useAuthProfile';

/** 后端暂无登录审计接口时，避免展示虚构设备/地点记录 */
const LOGIN_ACTIVITY_HINT =
  '登录设备、地点与历史会话记录需服务端提供接口后展示；当前版本不生成虚构记录。';

const { avatarSrc, displayName, initialLetter, subLine, refreshAuthProfile } = useAuthProfile();

function back() {
  uni.navigateBack({ delta: 1 });
}

onShow(() => {
  refreshAuthProfile();
});
</script>

<style scoped>
.page{min-height:100vh;background:var(--background);padding-bottom:40px;}
.header{position:fixed;top:0;left:0;right:0;max-width:420px;margin:0 auto;height:64px;padding:0 16px;display:flex;align-items:center;justify-content:space-between;z-index:40;background:rgba(255,255,255,.82);backdrop-filter:blur(12px);border-bottom:1px solid rgba(226,232,240,.55);}
.icon_btn{width:36px;height:36px;border-radius:999px;display:flex;align-items:center;justify-content:center;color:var(--onSurfaceVariant);}
.head_title{font-weight:900;color:var(--onSurface);font-size:16px;}
.content{padding-top:92px;padding-left:24px;padding-right:24px;max-width:420px;margin:0 auto;display:flex;flex-direction:column;gap:14px;}
.card{background:#fff;border-radius:28px;border:1px solid rgba(148,163,184,.12);padding:18px;box-shadow:0 1px 2px rgba(15,23,42,.04);}
.profile_row{display:flex;align-items:center;gap:14px;}
.avatar{width:48px;height:48px;border-radius:18px;background:rgba(0,89,187,.10);display:flex;align-items:center;justify-content:center;font-weight:900;color:var(--primary);}
.avatar_img{width:48px;height:48px;border-radius:18px;background:rgba(0,89,187,.06);}
.name{display:block;font-size:18px;font-weight:900;color:var(--onSurface);}
.sub{display:block;margin-top:4px;font-size:12px;color:var(--onSurfaceVariant);font-weight:700;}
.muted{background:rgba(255,255,255,.75);}
.muted_title{font-size:11px;font-weight:900;color:#94A3B8;letter-spacing:.18em;text-transform:uppercase;}
.login_note{display:block;margin-top:10px;color:var(--onSurfaceVariant);font-size:13px;font-weight:600;line-height:1.5;}
</style>
