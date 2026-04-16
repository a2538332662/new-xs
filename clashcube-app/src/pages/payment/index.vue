<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">{{ t('pay.title') }}</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <view class="card">
        <text class="title font-headline">{{ t('pay.choose') }}</text>
        <view class="opt" :class="channel==='wechat'?'opt_on':''" @click="channel='wechat'">
          <text>{{ t('pay.wechat') }}</text><text>{{ channel==='wechat' ? '✓' : '' }}</text>
        </view>
        <view class="opt" :class="channel==='alipay'?'opt_on':''" @click="channel='alipay'">
          <text>{{ t('pay.alipay') }}</text><text>{{ channel==='alipay' ? '✓' : '' }}</text>
        </view>
        <view class="opt" :class="channel==='card'?'opt_on':''" @click="channel='card'">
          <text>{{ t('pay.card') }}</text><text>{{ channel==='card' ? '✓' : '' }}</text>
        </view>

        <view class="summary">
          <text class="sum_label">{{ t('pay.amount') }}{{ periodHint }}</text>
          <text class="sum_price font-headline">¥{{ displayAmount }}</text>
        </view>

        <view class="btn_primary" @click="pay"><text>{{ t('pay.confirm_mock') }}</text><text class="chev">›</text></view>
      </view>

      <view v-if="paid" class="card ok">
        <text class="ok_title">{{ t('pay.ok_title') }}</text>
        <text class="ok_sub">{{ t('pay.ok_sub') }}</text>
        <view class="btn_secondary" @click="goDashboard">{{ t('pay.back_devices') }}</view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { locale, t } from '@/locale/appLocale';

const channel = ref<'wechat' | 'alipay' | 'card'>('wechat');
const paid = ref(false);

const amount = ref(99);
const period = ref('月');
const planId = ref('monthly');

onLoad((q) => {
  const a = q?.amount != null && q.amount !== '' ? Number(q.amount) : NaN;
  if (Number.isFinite(a) && a > 0) amount.value = a;
  if (q?.period) period.value = decodeURIComponent(String(q.period));
  if (q?.plan) planId.value = decodeURIComponent(String(q.plan));
});

const displayAmount = computed(() => amount.value.toFixed(2));
const periodHint = computed(() => {
  void locale.value;
  return period.value ? t('pay.period_hint', { period: period.value }) : '';
});

function back() {
  uni.navigateBack({ delta: 1 });
}
function pay() {
  paid.value = true;
  uni.showToast({
    title: t('pay.toast_ok', {
      amount: displayAmount.value,
      plan: planId.value,
      channel: channel.value,
    }),
    icon: 'none',
  });
}
function goDashboard() {
  uni.switchTab({ url: '/pages/dashboard/index' });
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
.opt{margin-top:12px;border-radius:16px;padding:14px 14px;display:flex;align-items:center;justify-content:space-between;background:rgba(241,245,249,.65);color:var(--onSurface);font-weight:800;}
.opt_on{outline:2px solid rgba(0,89,187,.25);background:rgba(0,89,187,.08);}
.summary{margin-top:18px;display:flex;align-items:baseline;justify-content:space-between;}
.sum_label{color:var(--onSurfaceVariant);font-size:12px;font-weight:800;}
.sum_price{font-size:28px;font-weight:900;color:var(--onSurface);}
.btn_primary{margin-top:14px;border-radius:18px;padding:16px 18px;display:flex;align-items:center;justify-content:center;gap:8px;background:linear-gradient(135deg,var(--primary),var(--primaryContainer));color:var(--onPrimary);font-weight:900;font-size:16px;box-shadow:0 12px 26px rgba(0,89,187,.18);}
.chev{font-size:18px;font-weight:900;}
.ok{background:rgba(16,185,129,.08);border-color:rgba(16,185,129,.18);}
.ok_title{font-size:16px;font-weight:900;color:#059669;}
.ok_sub{display:block;margin-top:6px;color:#065F46;font-size:12px;font-weight:700;}
.btn_secondary{margin-top:12px;border-radius:18px;padding:14px 18px;background:#fff;color:var(--onSurface);font-weight:900;text-align:center;}
</style>
