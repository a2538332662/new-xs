<template>
  <view class="page">
    <view class="header">
      <view class="back_btn" @click="back"><text class="back_txt">&lt;</text></view>
      <text class="head_title">{{ t('network.title') }}</text>
      <view class="ghost" />
    </view>

    <view class="content">
      <view class="intro">
        <text class="intro_title">绑定设备</text>
        <text class="intro_sub">输入设备的 deviceUuid，或扫码自动填入并绑定到当前账号。</text>
      </view>

      <view class="panel">
        <text class="small_label">DEVICEUUID</text>
        <view class="uuid_row">
          <input v-model="bindUuid" class="uuid_input" placeholder="00:16:96:ee:70:22" />
          <view class="uuid_fill" @click="scanUuid">
            <text>{{ scanning ? '扫描中' : '扫码' }}</text>
          </view>
        </view>

        <view class="divider" />

        <text class="small_label">设备名称（可选）</text>
        <input v-model="deviceName" class="name_input" :placeholder="t('network.ph_name')" />

        <view class="bind_btn" @click="doBind">
          <text>{{ binding ? t('network.binding') : '绑定到账号' }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { deviceBind, rememberBoundDeviceForCurrentAccount, setCurrentDeviceUuid } from '@/api/device';
import { formatApiFailure } from '@/utils/ApiError';
import { t } from '@/locale/appLocale';

const bindUuid = ref('');
const deviceName = ref('');
const binding = ref(false);
const scanning = ref(false);

function isDeviceUuidLike(v: string): boolean {
  return /^([0-9a-f]{2}:){5}[0-9a-f]{2}$/.test(v);
}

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
    // ignore
  }
  return s;
}

function back() {
  uni.navigateBack({ delta: 1 });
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
      uni.showToast({ title: t('network.scan_fail'), icon: 'none', duration: 2800 });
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
    rememberBoundDeviceForCurrentAccount({
      deviceUuid: u,
      deviceName: deviceName.value.trim() || null,
      status: 'OFFLINE',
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
</script>

<style scoped>
.page{min-height:100vh;background:#ffffff;}
.header{height:58px;padding:0 18px;display:flex;align-items:center;justify-content:space-between;}
.back_btn,.ghost{width:32px;height:32px;display:flex;align-items:center;justify-content:center;}
.back_txt{font-size:20px;color:#6b7280;font-weight:600;}
.head_title{font-size:16px;font-weight:700;color:#111827;}
.content{padding:4px 22px 28px;}
.intro{margin-bottom:18px;}
.intro_title{display:block;font-size:27px;font-weight:900;color:#111827;letter-spacing:-0.03em;}
.intro_sub{display:block;margin-top:8px;font-size:13px;line-height:1.5;color:#6b7280;}
.panel{padding:18px 16px;border-radius:22px;background:#ffffff;border:1px solid #edf1f7;box-shadow:0 6px 20px rgba(15,23,42,.05);}
.small_label{display:block;font-size:11px;font-weight:800;color:#9aa3b2;letter-spacing:.12em;text-transform:uppercase;margin-bottom:8px;}
.uuid_row{display:flex;align-items:center;gap:10px;padding:0 0 12px;}
.uuid_input,.name_input{flex:1;min-width:0;height:44px;padding:0 14px;border-radius:14px;background:#f8fafc;border:1px solid #eef2f7;font-size:14px;color:#111827;}
.uuid_fill{flex-shrink:0;min-width:68px;height:44px;padding:0 12px;border-radius:14px;background:#f3f6ff;color:#3559ff;display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:800;}
.divider{height:1px;background:#f1f5f9;margin-bottom:12px;}
.bind_btn{margin-top:18px;height:48px;border-radius:16px;background:#ffffff;border:1px solid #eef2f7;display:flex;align-items:center;justify-content:center;color:#111827;font-size:18px;font-weight:800;}
</style>
