<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">{{ t('network.title') }}</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <view class="card">
        <text class="title font-headline">{{ t('network.bind_title') }}</text>
        <text class="desc">{{ t('network.bind_desc') }}</text>
        <view class="field">
          <text class="label">{{ t('network.label_uuid') }}</text>
          <view class="inp_wrap inp_row">
            <input v-model="bindUuid" class="inp inp_flex" placeholder="00:16:96:ee:70:22" />
            <view class="scan_btn" @click="scanUuid">
              <text class="scan_ico">{{ t('network.scan') }}</text>
            </view>
          </view>
        </view>
        <view class="btn_scan" @click="scanUuid">
          <text>{{ scanning ? t('network.scanning') : t('network.scan_fill') }}</text>
        </view>
        <view class="field">
          <text class="label">{{ t('network.label_name') }}</text>
          <view class="inp_wrap">
            <input v-model="deviceName" class="inp" :placeholder="t('network.ph_name')" />
          </view>
        </view>
        <view class="btn_secondary" @click="doBind"><text>{{ binding ? t('network.binding') : t('network.bind_btn') }}</text></view>
      </view>

      <view class="card">
        <text class="title font-headline">{{ t('network.wifi_title') }}</text>
        <text class="desc">{{ t('network.wifi_desc') }}</text>

        <view class="field">
          <text class="label">{{ t('network.label_ssid') }}</text>
          <view class="inp_wrap">
            <input v-model="ssid" class="inp" :placeholder="t('network.ph_ssid')" />
          </view>
        </view>
        <view class="field">
          <text class="label">{{ t('network.label_pwd') }}</text>
          <view class="inp_wrap">
            <input v-model="pwd" class="inp" :password="!show" :placeholder="t('network.ph_pwd')" />
            <view class="eye" @click="show=!show"><text>{{ show ? '🙈' : '👁' }}</text></view>
          </view>
        </view>

        <view class="btn_primary" @click="connect"><text>{{ t('network.connect_mock') }}</text><text class="chev">›</text></view>
      </view>

      <view class="card muted">
        <text class="muted_title">{{ t('network.tips_title') }}</text>
        <view class="li"><text>•</text><text>{{ t('network.tip_24g') }}</text></view>
        <view class="li"><text>•</text><text>{{ t('network.tip_near') }}</text></view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { deviceBind, setCurrentDeviceUuid } from '@/api/device';
import { formatApiFailure } from '@/utils/ApiError';
import { t } from '@/locale/appLocale';

const bindUuid = ref('');
const deviceName = ref('');
const binding = ref(false);
const scanning = ref(false);
const ssid = ref('');
const pwd = ref('');
const show = ref(false);

function isDeviceUuidLike(v: string): boolean {
  return /^([0-9a-f]{2}:){5}[0-9a-f]{2}$/.test(v);
}

/**
 * 统一设备码为 xx:xx:xx:xx:xx:xx（小写）：
 * - 已是冒号分隔格式：转小写
 * - 纯 12 位十六进制（或夹杂分隔符）：自动补冒号
 */
function canonicalizeDeviceUuid(raw: string): string {
  const s = raw.trim().toLowerCase();
  if (!s) return '';
  if (isDeviceUuidLike(s)) return s;
  const hex = s.replace(/[^0-9a-f]/g, '');
  if (hex.length === 12) {
    return hex.match(/.{1,2}/g)?.join(':') ?? s;
  }
  return s;
}

function back() {
  uni.navigateBack({ delta: 1 });
}

/** 将扫码内容规整为 deviceUuid（支持纯文本、URL 查询参数、路径末段、JSON） */
function normalizeDeviceUuidFromScan(raw: string): string {
  const s = raw.trim();
  if (!s) return '';
  try {
    const u = new URL(s);
    const q =
      u.searchParams.get('deviceUuid') ||
      u.searchParams.get('device_uuid') ||
      u.searchParams.get('uuid');
    if (q) return q.trim();
    const parts = u.pathname.split('/').filter(Boolean);
    const last = parts[parts.length - 1];
    if (last && /^[A-Za-z0-9_.-]+$/.test(last)) return decodeURIComponent(last);
  } catch {
    /* 非 URL */
  }
  try {
    const j = JSON.parse(s) as Record<string, unknown>;
    const id = j.deviceUuid ?? j.device_uuid ?? j.uuid;
    if (typeof id === 'string' && id.trim()) return id.trim();
  } catch {
    /* 非 JSON */
  }
  return s;
}

function scanUuid() {
  if (scanning.value) return;
  scanning.value = true;
  uni.scanCode({
    scanType: ['qrCode', 'barCode'],
    onlyFromCamera: false,
    success(res) {
      const out = canonicalizeDeviceUuid(normalizeDeviceUuidFromScan(String(res.result || '')));
      if (!out) {
        uni.showToast({ title: t('network.toast_no_id'), icon: 'none' });
        return;
      }
      bindUuid.value = out;
      uni.showToast({ title: t('network.toast_filled'), icon: 'none' });
    },
    fail(err) {
      const msg = err.errMsg || '';
      if (msg.includes('cancel') || msg.includes('取消')) return;
      uni.showToast({
        title: t('network.scan_fail'),
        icon: 'none',
        duration: 2800,
      });
    },
    complete() {
      scanning.value = false;
    },
  });
}
async function doBind() {
  const u = canonicalizeDeviceUuid(bindUuid.value);
  bindUuid.value = u;
  if (!u) {
    uni.showToast({ title: t('network.toast_need_uuid'), icon: 'none' });
    return;
  }
  if (!isDeviceUuidLike(u)) {
    uni.showToast({ title: t('network.toast_uuid_invalid'), icon: 'none' });
    return;
  }
  binding.value = true;
  try {
    await deviceBind({
      deviceUuid: u,
      ...(deviceName.value.trim() ? { deviceName: deviceName.value.trim() } : {}),
    });
    setCurrentDeviceUuid(u);
    uni.showToast({ title: t('network.toast_bind_ok'), icon: 'none' });
    bindUuid.value = '';
    deviceName.value = '';
    setTimeout(() => uni.navigateBack(), 400);
  } catch (e) {
    uni.showToast({
      title: formatApiFailure(e, t('common.bindFailed')),
      icon: 'none',
    });
  } finally {
    binding.value = false;
  }
}
function connect() {
  const label = ssid.value.trim() || t('common.notFilled');
  uni.showToast({ title: t('network.mock_connect', { ssid: label }), icon: 'none' });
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
.desc{display:block;margin-top:8px;color:var(--onSurfaceVariant);font-size:13px;}
.field{margin-top:14px;}
.label{display:block;margin:0 0 8px 6px;font-size:11px;font-weight:900;color:rgba(65,71,84,.6);letter-spacing:.18em;text-transform:uppercase;}
.inp_wrap{position:relative;background:var(--surfaceLow);border-radius:18px;padding:14px 16px;}
.inp_row{display:flex;align-items:center;gap:8px;padding-right:10px;}
.inp_flex{flex:1;min-width:0;}
.scan_btn{flex-shrink:0;min-width:52px;padding:0 10px;height:44px;border-radius:14px;background:rgba(0,89,187,.1);display:flex;align-items:center;justify-content:center;}
.scan_ico{font-size:12px;font-weight:800;color:var(--primary);line-height:1;}
.inp{font-size:14px;color:var(--onSurface);}
.btn_scan{margin-top:10px;border-radius:16px;padding:12px 16px;display:flex;align-items:center;justify-content:center;background:#fff;color:var(--primary);font-weight:800;font-size:14px;border:1px dashed rgba(0,89,187,.35);}
.eye{position:absolute;right:14px;top:14px;opacity:.55;}
.btn_secondary{margin-top:12px;border-radius:18px;padding:14px 18px;display:flex;align-items:center;justify-content:center;background:var(--surfaceLow);color:var(--primary);font-weight:900;font-size:15px;border:1px solid rgba(0,89,187,.15);}
.btn_primary{margin-top:16px;border-radius:18px;padding:16px 18px;display:flex;align-items:center;justify-content:center;gap:8px;background:linear-gradient(135deg,var(--primary),var(--primaryContainer));color:var(--onPrimary);font-weight:900;font-size:16px;box-shadow:0 12px 26px rgba(0,89,187,.18);}
.chev{font-size:18px;font-weight:900;}
.muted{background:rgba(255,255,255,.75);}
.muted_title{font-size:11px;font-weight:900;color:#94A3B8;letter-spacing:.18em;text-transform:uppercase;}
.li{display:flex;gap:10px;align-items:center;margin-top:10px;color:var(--onSurface);font-size:13px;font-weight:700;}
</style>
