<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">网络设置</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <view class="card">
        <text class="title font-headline">绑定设备</text>
        <text class="desc">输入或扫描设备二维码中的 deviceUuid，将设备绑定到当前账号。</text>
        <view class="field">
          <text class="label">deviceUuid</text>
          <view class="inp_wrap inp_row">
            <input v-model="bindUuid" class="inp inp_flex" placeholder="例如 00:16:96:ee:70:22" />
            <view class="scan_btn" @click="scanUuid">
              <text class="scan_ico">扫码</text>
            </view>
          </view>
        </view>
        <view class="btn_scan" @click="scanUuid">
          <text>{{ scanning ? '正在调起相机…' : '扫一扫填入' }}</text>
        </view>
        <view class="field">
          <text class="label">设备名称（可选）</text>
          <view class="inp_wrap">
            <input v-model="deviceName" class="inp" placeholder="例如客厅网关" />
          </view>
        </view>
        <view class="btn_secondary" @click="doBind"><text>{{ binding ? '绑定中…' : '绑定到账号' }}</text></view>
      </view>

      <view class="card">
        <text class="title font-headline">Wi‑Fi 配网</text>
        <text class="desc">选择热点并输入密码（Mock）。</text>

        <view class="field">
          <text class="label">热点名称</text>
          <view class="inp_wrap">
            <input v-model="ssid" class="inp" placeholder="例如：HomeWiFi" />
          </view>
        </view>
        <view class="field">
          <text class="label">密码</text>
          <view class="inp_wrap">
            <input v-model="pwd" class="inp" :password="!show" placeholder="请输入 Wi‑Fi 密码" />
            <view class="eye" @click="show=!show"><text>{{ show ? '🙈' : '👁' }}</text></view>
          </view>
        </view>

        <view class="btn_primary" @click="connect"><text>开始连接（Mock）</text><text class="chev">›</text></view>
      </view>

      <view class="card muted">
        <text class="muted_title">提示</text>
        <view class="li"><text>•</text><text>建议使用 2.4GHz Wi‑Fi 热点</text></view>
        <view class="li"><text>•</text><text>连接期间保持设备靠近路由器</text></view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { deviceBind, setCurrentDeviceUuid } from '@/api/device';
import { formatApiFailure } from '@/utils/ApiError';

const bindUuid = ref('');
const deviceName = ref('');
const binding = ref(false);
const scanning = ref(false);
const ssid = ref('');
const pwd = ref('');
const show = ref(false);

function back() {
  uni.navigateBack({ delta: 1 });
}

/** 将扫码内容规整为 deviceUuid（支持纯文本、URL 查询参数、路径末段、JSON） */
function normalizeDeviceUuidFromScan(raw: string): string {
  const t = raw.trim();
  if (!t) return '';
  try {
    const u = new URL(t);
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
    const j = JSON.parse(t) as Record<string, unknown>;
    const id = j.deviceUuid ?? j.device_uuid ?? j.uuid;
    if (typeof id === 'string' && id.trim()) return id.trim();
  } catch {
    /* 非 JSON */
  }
  return t;
}

function scanUuid() {
  if (scanning.value) return;
  scanning.value = true;
  uni.scanCode({
    scanType: ['qrCode', 'barCode'],
    onlyFromCamera: false,
    success(res) {
      const out = normalizeDeviceUuidFromScan(String(res.result || ''));
      if (!out) {
        uni.showToast({ title: '未识别到设备 ID', icon: 'none' });
        return;
      }
      bindUuid.value = out;
      uni.showToast({ title: '已填入', icon: 'none' });
    },
    fail(err) {
      const msg = err.errMsg || '';
      if (msg.includes('cancel') || msg.includes('取消')) return;
      uni.showToast({
        title: '扫码不可用时可手动输入（H5 需 HTTPS 或换微信小程序）',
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
  const u = bindUuid.value.trim();
  if (!u) {
    uni.showToast({ title: '请输入 deviceUuid', icon: 'none' });
    return;
  }
  binding.value = true;
  try {
    await deviceBind({
      deviceUuid: u,
      ...(deviceName.value.trim() ? { deviceName: deviceName.value.trim() } : {}),
    });
    setCurrentDeviceUuid(u);
    uni.showToast({ title: '绑定成功', icon: 'none' });
    bindUuid.value = '';
    deviceName.value = '';
    setTimeout(() => uni.navigateBack(), 400);
  } catch (e) {
    uni.showToast({
      title: formatApiFailure(e, '绑定失败'),
      icon: 'none',
    });
  } finally {
    binding.value = false;
  }
}
function connect() {
  uni.showToast({ title: `已提交配网（Mock）: ${ssid.value || '未填写'}`, icon: 'none' });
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

