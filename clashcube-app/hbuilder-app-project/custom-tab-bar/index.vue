<template>
  <view class="cc_tab_wrap">
    <view class="cc_tab">
      <view
        :class="['cc_tab_btn', activeIndex === 0 ? 'is_active' : '']"
        @click="switchTo(0)"
      >
        <image class="cc_tab_icon" :src="iconSrc(0)" mode="aspectFit" />
        <text class="cc_label">设备</text>
      </view>
      <view
        :class="['cc_tab_btn', activeIndex === 1 ? 'is_active' : '']"
        @click="switchTo(1)"
      >
        <image class="cc_tab_icon" :src="iconSrc(1)" mode="aspectFit" />
        <text class="cc_label">AI助手</text>
      </view>
      <view
        :class="['cc_tab_btn', activeIndex === 2 ? 'is_active' : '']"
        @click="switchTo(2)"
      >
        <image class="cc_tab_icon" :src="iconSrc(2)" mode="aspectFit" />
        <text class="cc_label">设置</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';

const routes = ['/pages/dashboard/index', '/pages/ai/index', '/pages/settings/index'];
const activeIndex = ref(0);

const tabKey = ['home', 'ai', 'settings'] as const;

/** 相对路径，供小程序等使用 */
function tabRel(i: number) {
  const on = activeIndex.value === i;
  return `/static/tab/${tabKey[i]}-${on ? 'on' : 'off'}.png`;
}

/**
 * H5：uni.getRealPath 会把 `/static/...` 与 router.base 拼成 `./static/...`，
 * 在 hash 路由下常解析错，导致 Network 里看不到请求。这里强制用绝对 URL。
 */
const originRef = ref(
  typeof window !== 'undefined' && window.location?.origin ? window.location.origin : ''
);

function iconSrc(i: number) {
  const rel = tabRel(i);
  const o = originRef.value;
  if (o) {
    try {
      return new URL(rel, o).href;
    } catch {
      /* ignore */
    }
  }
  return rel;
}

function syncActiveFromStack() {
  try {
    const pages = getCurrentPages();
    if (!pages?.length) return;
    const top = pages[pages.length - 1] as { route?: string } | undefined;
    if (!top) return;
    const route = top.route;
    if (route == null || route === '') return;
    const p = `/${route}`;
    const idx = routes.findIndex((r) => r === p);
    activeIndex.value = idx < 0 ? 0 : idx;
  } catch {
    /* ignore */
  }
}

onMounted(() => {
  if (typeof window !== 'undefined' && window.location?.origin) {
    originRef.value = window.location.origin;
  }
  syncActiveFromStack();
});

onShow(() => {
  try {
    if (typeof window !== 'undefined' && window.location?.origin) {
      originRef.value = window.location.origin;
    }
    syncActiveFromStack();
  } catch {
    /* ignore */
  }
});

function switchTo(i: number) {
  activeIndex.value = i;
  uni.switchTab({
    url: routes[i],
    fail() {
      /* ignore */
    },
  });
}
</script>

<style scoped>
.cc_tab_wrap {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 50;
  max-width: 512px;
  margin: 0 auto;
  padding: 12px 12px 28px;
  padding-bottom: calc(28px + constant(safe-area-inset-bottom));
  padding-bottom: calc(28px + env(safe-area-inset-bottom, 0px));
  background: #ffffff;
  border-top-left-radius: 24px;
  border-top-right-radius: 24px;
  box-shadow:
    0 -6px 24px rgba(15, 23, 42, 0.06),
    0 -1px 0 rgba(235, 242, 252, 0.9);
  border-top: 1px solid rgba(241, 245, 249, 0.95);
}

.cc_tab {
  display: flex;
  justify-content: space-around;
  align-items: center;
}

.cc_tab_icon {
  width: 28px;
  height: 28px;
  flex-shrink: 0;
}

.cc_tab_btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-width: 72px;
  padding: 8px 18px 10px;
  border-radius: 16px;
  color: #8e9ead;
  background-color: transparent;
  transition:
    background-color 0.28s cubic-bezier(0.22, 1, 0.36, 1),
    color 0.28s cubic-bezier(0.22, 1, 0.36, 1),
    transform 0.2s ease;
}

.cc_tab_btn:active {
  transform: scale(0.94);
}

.cc_tab_btn.is_active {
  background-color: #ebf2fc;
  color: #0056d2;
}

@media (hover: hover) {
  .cc_tab_btn:not(.is_active):hover {
    color: #6b7c8f;
  }
}

.cc_label {
  margin-top: 6px;
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.02em;
  color: inherit;
  transition:
    color 0.28s cubic-bezier(0.22, 1, 0.36, 1),
    font-weight 0.22s ease;
}

.cc_tab_btn.is_active .cc_label {
  font-weight: 700;
}
</style>
