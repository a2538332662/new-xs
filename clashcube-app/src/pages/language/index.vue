<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">{{ t('language.title') }}</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <view class="card" :class="{ card_busy: applying }">
        <view
          class="opt"
          :class="[lang === 'zh' ? 'opt_on' : '', applying ? 'opt_dis' : '']"
          @click="setLang('zh')"
        >
          <text>{{ t('language.zh') }}</text><text>{{ lang === 'zh' ? '✓' : '' }}</text>
        </view>
        <view
          class="opt"
          :class="[lang === 'en' ? 'opt_on' : '', applying ? 'opt_dis' : '']"
          @click="setLang('en')"
        >
          <text>{{ t('language.en') }}</text><text>{{ lang === 'en' ? '✓' : '' }}</text>
        </view>
      </view>
      <view class="card muted">
        <text class="muted_title">{{ t('language.hintTitle') }}</text>
        <text class="desc">{{ t('language.hintDesc') }}</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { LOCALE_STORAGE_KEY, locale, setAppLocale, t } from '@/locale/appLocale';

const lang = ref<'zh' | 'en'>('zh');
const applying = ref(false);
/** 点选后延迟再写入语言并刷新全局 UI，避免切换体感过于突兀 */
const LANG_APPLY_DELAY_MS = 700;

onMounted(() => {
  const v = uni.getStorageSync(LOCALE_STORAGE_KEY);
  if (v === 'en' || v === 'zh') lang.value = v;
  else lang.value = locale.value;
});

function setLang(v: 'zh' | 'en') {
  if (applying.value) return;
  if (locale.value === v) {
    lang.value = v;
    return;
  }
  applying.value = true;
  lang.value = v;
  uni.showLoading({ title: t('language.applying'), mask: true });
  setTimeout(() => {
    setAppLocale(v);
    applying.value = false;
    try {
      uni.hideLoading();
    } catch {
      /* ignore */
    }
    uni.showToast({ title: t('language.saved'), icon: 'success' });
  }, LANG_APPLY_DELAY_MS);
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
.opt_dis{opacity:0.55;pointer-events:none;}
.card_busy{pointer-events:none;}
.muted{background:rgba(255,255,255,.75);}
.muted_title{font-size:11px;font-weight:900;color:#94A3B8;letter-spacing:.18em;text-transform:uppercase;}
.desc{display:block;margin-top:8px;color:var(--onSurfaceVariant);font-size:13px;}
</style>
