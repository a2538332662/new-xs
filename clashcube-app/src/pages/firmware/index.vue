<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">{{ t('firmware.title') }}</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <view class="card">
        <text class="title font-headline">{{ t('firmware.current') }}</text>
        <text class="ver font-headline">v1.2.4</text>
        <text class="desc">{{ t('firmware.up_to_date') }}</text>
        <view class="btn_secondary" @click="check">{{ t('firmware.check') }}</view>
      </view>

      <view class="card muted">
        <text class="muted_title">{{ t('firmware.changelog') }}</text>
        <view class="li"><text>•</text><text>{{ t('firmware.li1') }}</text></view>
        <view class="li"><text>•</text><text>{{ t('firmware.li2') }}</text></view>
        <view class="li"><text>•</text><text>{{ t('firmware.li3') }}</text></view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { t } from '@/locale/appLocale';

function back() {
  uni.navigateBack({ delta: 1 });
}
function check() {
  uni.showToast({ title: t('firmware.toast_checked'), icon: 'none' });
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
.ver{margin-top:10px;font-size:34px;font-weight:900;color:var(--onSurface);}
.desc{display:block;margin-top:6px;color:var(--onSurfaceVariant);font-size:13px;}
.btn_secondary{margin-top:14px;border-radius:18px;padding:14px 18px;background:rgba(148,163,184,.18);color:var(--onSurface);font-weight:900;text-align:center;}
.muted{background:rgba(255,255,255,.75);}
.muted_title{font-size:11px;font-weight:900;color:#94A3B8;letter-spacing:.18em;text-transform:uppercase;}
.li{display:flex;gap:10px;align-items:center;margin-top:10px;color:var(--onSurface);font-size:13px;font-weight:700;}
</style>
