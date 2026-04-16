<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">{{ t('sec.title') }}</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <view class="card">
        <text class="title font-headline">{{ t('sec.account') }}</text>
        <view class="li"><text>•</text><text>{{ t('sec.a1') }}</text></view>
        <view class="li"><text>•</text><text>{{ t('sec.a2') }}</text></view>
      </view>
      <view class="card">
        <text class="title font-headline">{{ t('sec.device') }}</text>
        <view class="li"><text>•</text><text>{{ t('sec.d1') }}</text></view>
        <view class="li"><text>•</text><text>{{ t('sec.d2') }}</text></view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { t } from '@/locale/appLocale';

function back() {
  uni.navigateBack({ delta: 1 });
}
</script>

<style scoped>
.page{min-height:100vh;background:var(--background);padding-bottom:40px;}
.header{position:fixed;top:0;left:0;right:0;max-width:420px;margin:0 auto;height:64px;padding:0 16px;display:flex;align-items:center;justify-content:space-between;z-index:40;background:rgba(255,255,255,.82);backdrop-filter:blur(12px);border-bottom:1px solid rgba(226,232,240,.55);}
.icon_btn{width:36px;height:36px;border-radius:999px;display:flex;align-items:center;justify-content:center;color:var(--onSurfaceVariant);}
.head_title{font-weight:900;color:var(--onSurface);font-size:16px;}
.content{padding-top:92px;padding-left:24px;padding-right:24px;max-width:420px;margin:0 auto;display:flex;flex-direction:column;gap:14px;}
.card{background:#fff;border-radius:28px;border:1px solid rgba(148,163,184,.12);padding:18px;box-shadow:0 1px 2px rgba(15,23,42,.04);}
.title{font-size:18px;font-weight:900;color:var(--onSurface);}
.li{display:flex;gap:10px;align-items:flex-start;margin-top:10px;color:var(--onSurface);font-size:13px;line-height:1.45;}
</style>
