<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">语言设置</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <view class="card">
        <view class="opt" :class="lang==='zh'?'opt_on':''" @click="setLang('zh')">
          <text>简体中文</text><text>{{ lang==='zh' ? '✓' : '' }}</text>
        </view>
        <view class="opt" :class="lang==='en'?'opt_on':''" @click="setLang('en')">
          <text>English</text><text>{{ lang==='en' ? '✓' : '' }}</text>
        </view>
      </view>
      <view class="card muted">
        <text class="muted_title">说明</text>
        <text class="desc">当前为 Mock：仅保存到本地存储，后续可接入真正的多语言资源。</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';

const KEY = 'clawos_lang_v1';
const lang = ref<'zh' | 'en'>('zh');

onMounted(() => {
  const v = uni.getStorageSync(KEY);
  if (v === 'en' || v === 'zh') lang.value = v;
});

function setLang(v: 'zh' | 'en') {
  lang.value = v;
  uni.setStorageSync(KEY, v);
  uni.showToast({ title: '已保存（Mock）', icon: 'none' });
}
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
.opt{border-radius:16px;padding:14px 14px;display:flex;align-items:center;justify-content:space-between;background:rgba(241,245,249,.65);color:var(--onSurface);font-weight:800;margin-top:10px;}
.opt_on{outline:2px solid rgba(0,89,187,.25);background:rgba(0,89,187,.08);}
.muted{background:rgba(255,255,255,.75);}
.muted_title{font-size:11px;font-weight:900;color:#94A3B8;letter-spacing:.18em;text-transform:uppercase;}
.desc{display:block;margin-top:8px;color:var(--onSurfaceVariant);font-size:13px;}
</style>

