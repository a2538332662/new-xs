<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">{{ t('sub.title') }}</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <text class="intro">{{ t('sub.intro') }}</text>

      <view
        v-for="p in plans"
        :key="p.id"
        :class="['card', p.highlight ? 'card_highlight' : '']"
      >
        <view v-if="p.badge" class="badge"><text>{{ p.badge }}</text></view>
        <text class="title font-headline">{{ p.name }}</text>
        <text class="desc">{{ p.desc }}</text>
        <view class="price_row">
          <text class="price font-headline">¥{{ p.price }}</text>
          <text class="per">/{{ p.periodLabel }}</text>
        </view>
        <view class="btn_primary" @click="goPay(p)">
          <text>{{ t('sub.subscribe') }}</text><text class="chev">›</text>
        </view>
      </view>

      <view class="card muted">
        <text class="muted_title">{{ t('sub.benefits') }}</text>
        <view class="li"><text>•</text><text>{{ t('sub.b1') }}</text></view>
        <view class="li"><text>•</text><text>{{ t('sub.b2') }}</text></view>
        <view class="li"><text>•</text><text>{{ t('sub.b3') }}</text></view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { locale, t } from '@/locale/appLocale';

type Plan = {
  id: string;
  name: string;
  desc: string;
  price: number;
  periodLabel: string;
  badge?: string;
  highlight?: boolean;
};

const plans = computed<Plan[]>(() => {
  void locale.value;
  return [
    {
      id: 'monthly',
      name: t('sub.plan_month_name'),
      desc: t('sub.plan_month_desc'),
      price: 99,
      periodLabel: t('common.month'),
    },
    {
      id: 'quarterly',
      name: t('sub.plan_q_name'),
      desc: t('sub.plan_q_desc'),
      price: 289,
      periodLabel: t('common.quarter'),
      badge: t('sub.badge_rec'),
      highlight: true,
    },
    {
      id: 'yearly',
      name: t('sub.plan_y_name'),
      desc: t('sub.plan_y_desc'),
      price: 988,
      periodLabel: t('common.year'),
    },
  ];
});

function back() {
  uni.navigateBack({ delta: 1 });
}

function goPay(p: Plan) {
  const q = `amount=${p.price}&period=${encodeURIComponent(p.periodLabel)}&plan=${encodeURIComponent(p.id)}`;
  uni.navigateTo({ url: `/pages/payment/index?${q}` });
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  background: var(--background);
  padding-bottom: 40px;
}
.header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  max-width: 420px;
  margin: 0 auto;
  height: 64px;
  padding: 0 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  z-index: 40;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(226, 232, 240, 0.55);
}
.icon_btn {
  width: 36px;
  height: 36px;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--onSurfaceVariant);
}
.head_title {
  font-weight: 900;
  color: var(--onSurface);
  font-size: 16px;
}
.content {
  padding-top: 92px;
  padding-left: 24px;
  padding-right: 24px;
  max-width: 420px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.intro {
  font-size: 13px;
  line-height: 1.5;
  color: var(--onSurfaceVariant);
  padding: 0 4px 4px;
}
.card {
  position: relative;
  background: #fff;
  border-radius: 28px;
  border: 1px solid rgba(148, 163, 184, 0.12);
  padding: 18px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}
.card_highlight {
  border-color: rgba(0, 89, 187, 0.22);
  box-shadow: 0 8px 28px rgba(0, 89, 187, 0.1);
}
.badge {
  position: absolute;
  top: 14px;
  right: 16px;
  padding: 4px 10px;
  border-radius: 999px;
  background: rgba(0, 89, 187, 0.12);
}
.badge text {
  font-size: 10px;
  font-weight: 900;
  color: var(--primary);
  letter-spacing: 0.06em;
}
.title {
  font-size: 20px;
  font-weight: 900;
  color: var(--onSurface);
  padding-right: 72px;
}
.desc {
  display: block;
  margin-top: 8px;
  color: var(--onSurfaceVariant);
  font-size: 13px;
  line-height: 1.45;
}
.price_row {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-top: 14px;
}
.price {
  font-size: 34px;
  font-weight: 900;
  color: var(--onSurface);
}
.per {
  font-size: 12px;
  color: var(--onSurfaceVariant);
  font-weight: 700;
}
.btn_primary {
  margin-top: 16px;
  border-radius: 18px;
  padding: 16px 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: linear-gradient(135deg, var(--primary), var(--primaryContainer));
  color: var(--onPrimary);
  font-weight: 900;
  font-size: 16px;
  box-shadow: 0 12px 26px rgba(0, 89, 187, 0.18);
}
.chev {
  font-size: 18px;
  font-weight: 900;
}
.muted {
  background: rgba(255, 255, 255, 0.75);
}
.muted_title {
  font-size: 11px;
  font-weight: 900;
  color: #94a3b8;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}
.li {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-top: 10px;
  color: var(--onSurface);
  font-size: 13px;
  font-weight: 700;
}
</style>
