<template>
  <view class="page">
    <view class="header">
      <view class="header_left">
        <view class="avatar">
          <image
            v-if="avatarSrc"
            class="avatar_img"
            :src="avatarSrc"
            mode="aspectFill"
          />
          <view v-else class="avatar_ph"><text>{{ initialLetter }}</text></view>
        </view>
        <text class="brand font-headline">ClawOS</text>
      </view>
      <view class="icon_btn" @click="goSettings">
        <CcIcon name="settings" :size="20" color="#64748B" />
      </view>
    </view>

    <view class="content" :class="enterClass">
      <view v-if="listErr" class="banner_err">
        <text>{{ listErr }}</text>
        <text class="banner_retry" @click="refresh">重试</text>
      </view>

      <view class="hero">
        <text class="h1">我的设备</text>
        <text class="sub">{{ heroSub }}</text>
      </view>

      <view v-if="loading" class="loading_t">
        <text>加载设备列表…</text>
      </view>

      <view v-else-if="!devices.length" class="empty_box">
        <text class="empty_t">暂无绑定设备</text>
        <text class="empty_hint">可在下方入口扫码或输入 deviceUuid 完成绑定</text>
        <view class="btn_empty" @click="goNetwork">
          <text>去绑定设备</text>
        </view>
      </view>

      <template v-else>
        <view v-if="primary" class="device_shell">
          <view class="device_glow" />
          <view class="device_card">
            <view class="device_top">
              <view class="device_info">
                <view :class="['online_row', deviceOnline(primary) ? 'online_row_on' : 'online_row_off']">
                  <view class="dot" />
                  <text class="online_tag">{{ deviceOnline(primary) ? 'ONLINE' : 'OFFLINE' }}</text>
                </view>
                <view class="title_row">
                  <text class="device_name font-headline">{{ primary.deviceName || 'ClawOS 一体机' }}</text>
                  <text class="device_id">UUID: {{ primary.deviceUuid }}</text>
                </view>
              </view>
              <view class="device_icon">
                <CcIcon name="terminal" :size="32" color="var(--dash-blue)" />
              </view>
            </view>

            <text class="telemetry_hint">以下电量/温度为 UI 示例，待设备遥测接口接入后替换</text>

            <view class="stats">
              <view class="stat">
                <view class="stat_label">
                  <CcIcon name="battery" :size="14" color="var(--dash-id)" />
                  <text>Battery</text>
                </view>
                <view class="stat_value">
                  <text class="num font-headline">84</text>
                  <text class="unit"> %</text>
                </view>
                <view class="bar"><view class="bar_fill" style="width: 84%" /></view>
              </view>
              <view class="stat">
                <view class="stat_label">
                  <CcIcon name="thermometer" :size="14" color="var(--dash-id)" />
                  <text>Thermal</text>
                </view>
                <view class="stat_value">
                  <text class="num font-headline">42</text>
                  <text class="unit"> °C</text>
                </view>
                <view class="bar"><view class="bar_fill bar_fill_ter" style="width: 42%" /></view>
              </view>
            </view>

            <view class="actions">
              <view class="btn_primary" @click="goSettings">
                <CcIcon name="settings" :size="18" color="#fff" />
                <text>设置</text>
              </view>
              <view class="btn_secondary" @click="toast('重启需后端/设备指令，暂未接入')">
                <CcIcon name="rotate-ccw" :size="18" color="var(--dash-btn-sec-icon)" />
                <text>重启</text>
              </view>
            </view>
          </view>
        </view>

        <view class="add_card" @click="goNetwork">
          <view class="add_icon">
            <CcIcon name="plus" :size="24" />
          </view>
          <text class="add_text">添加 / 绑定设备</text>
        </view>

        <view
          v-for="d in secondaryDevices"
          :key="d.deviceUuid"
          :class="['offline_card', deviceOnline(d) ? 'offline_card_active' : '']"
          @click="selectDevice(d)"
        >
          <view class="offline_left">
            <view class="offline_icon">
              <CcIcon name="router" :size="20" color="#94A3B8" />
            </view>
            <view>
              <text class="offline_title">{{ d.deviceName || d.deviceUuid }}</text>
              <text class="offline_sub">最近在线: {{ formatTs(d.lastOnlineTime) }}</text>
            </view>
          </view>
          <text :class="['offline_badge', deviceOnline(d) ? 'offline_badge_on' : '']">{{
            deviceOnline(d) ? '在线' : '离线'
          }}</text>
        </view>
      </template>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import CcIcon from '@/components/cc/CcIcon.vue';
import { useAuthProfile } from '@/composables/useAuthProfile';
import { useTabPageEnter } from '@/composables/useTabPageEnter';
import { deviceList, pickDefaultDeviceUuid, setCurrentDeviceUuid, type DeviceListItem } from '@/api/device';
import { formatApiFailure } from '@/utils/ApiError';

const enterClass = useTabPageEnter();
const { avatarSrc, initialLetter, refreshAuthProfile } = useAuthProfile();

const loading = ref(true);
const listErr = ref('');
const devices = ref<DeviceListItem[]>([]);

const primary = computed(() => {
  const arr = devices.value;
  if (!arr.length) return null;
  const on = arr.find((x) => String(x.status).toUpperCase() === 'ONLINE');
  return on ?? arr[0];
});

const secondaryDevices = computed(() => {
  const p = primary.value;
  if (!p) return [];
  return devices.value.filter((x) => x.deviceUuid !== p.deviceUuid);
});

const heroSub = computed(() => {
  const n = devices.value.length;
  if (n === 0) return '绑定设备后即可管理与对话';
  return `当前管理 ${n} 台设备`;
});

function deviceOnline(d: DeviceListItem) {
  return String(d.status).toUpperCase() === 'ONLINE';
}

function formatTs(ts?: string | number | null) {
  if (ts == null || ts === '') return '—';
  const d = typeof ts === 'number' ? new Date(ts) : new Date(String(ts));
  if (Number.isNaN(d.getTime())) return '—';
  return `${d.getMonth() + 1}/${d.getDate()} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

async function refresh() {
  loading.value = true;
  listErr.value = '';
  try {
    const items = await deviceList();
    devices.value = items;
    pickDefaultDeviceUuid(items);
  } catch (e) {
    listErr.value = formatApiFailure(e, '加载失败');
    devices.value = [];
  } finally {
    loading.value = false;
  }
}

onShow(() => {
  refresh();
  refreshAuthProfile();
});

function selectDevice(d: DeviceListItem) {
  setCurrentDeviceUuid(d.deviceUuid);
  uni.showToast({ title: '已设为当前设备', icon: 'none' });
}

function goSettings() {
  uni.switchTab({ url: '/pages/settings/index' });
}
function goNetwork() {
  uni.navigateTo({ url: '/pages/network/index' });
}
function toast(title: string) {
  uni.showToast({ title, icon: 'none' });
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding-bottom: 120px;
  background: var(--background);
}
.header {
  position: fixed;
  left: 0;
  right: 0;
  top: var(--cc-safe-top);
  z-index: 40;
  max-width: 512px;
  margin: 0 auto;
  height: 64px;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(12px);
}
.header_left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.avatar {
  width: 40px;
  height: 40px;
  border-radius: 999px;
  overflow: hidden;
  background: var(--surfaceLow);
}
.avatar_img {
  width: 100%;
  height: 100%;
}
.avatar_ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 800;
  color: var(--primary);
  background: rgba(0, 89, 187, 0.1);
}
.brand {
  font-weight: 900;
  color: var(--primary);
  letter-spacing: -0.5px;
  font-size: 18px;
}
.icon_btn {
  width: 40px;
  height: 40px;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background-color 0.2s ease, transform 0.2s ease;
  cursor: pointer;
}
.icon_btn:active {
  transform: scale(0.95);
}
@media (hover: hover) {
  .icon_btn:hover {
    background-color: #f1f5f9;
  }
}
.content {
  padding-top: calc(96px + var(--cc-safe-top));
  padding-left: 24px;
  padding-right: 24px;
  max-width: 512px;
  margin: 0 auto;
}
.hero {
  margin-bottom: 36px;
  padding-top: 4px;
}
.h1 {
  display: block;
  font-size: 34px;
  font-weight: 800;
  color: #1a1a1a;
  letter-spacing: -0.02em;
  line-height: 1.2;
  font-family:
    -apple-system,
    BlinkMacSystemFont,
    'PingFang SC',
    'Hiragino Sans GB',
    'Microsoft YaHei',
    'Helvetica Neue',
    sans-serif;
}
.sub {
  display: block;
  margin-top: 10px;
  font-size: 14px;
  line-height: 1.45;
  color: #5f6368;
  font-weight: 400;
  font-family:
    -apple-system,
    BlinkMacSystemFont,
    'PingFang SC',
    'Hiragino Sans GB',
    'Microsoft YaHei',
    sans-serif;
}
.banner_err {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 14px;
  background: #fef2f2;
  color: #b91c1c;
  font-size: 13px;
  margin-bottom: 16px;
}
.banner_retry {
  flex-shrink: 0;
  color: #2563eb;
  font-weight: 800;
}
.loading_t {
  text-align: center;
  color: #64748b;
  font-size: 14px;
  padding: 24px 0;
}
.empty_box {
  padding: 32px 16px;
  text-align: center;
}
.empty_t {
  display: block;
  font-size: 18px;
  font-weight: 800;
  color: #0f172a;
}
.empty_hint {
  display: block;
  margin-top: 8px;
  font-size: 13px;
  color: #64748b;
  line-height: 1.45;
}
.btn_empty {
  margin-top: 20px;
  display: inline-block;
  padding: 14px 28px;
  border-radius: 16px;
  background: var(--primary);
  color: #fff;
  font-weight: 800;
}
.device_shell {
  /* 设备卡专用色（对齐目标稿 #0066da / #f0f2f5 等） */
  --dash-blue: #0066da;
  --dash-blue-bright: #2488ff;
  --dash-blue-soft: #e8f1fc;
  --dash-stat-bg: #f0f2f5;
  --dash-online: #14a464;
  --dash-thermal-bar: #005d5d;
  --dash-id: #5c6370;
  --dash-btn-sec-icon: #3d4554;
  position: relative;
  margin-bottom: 32px;
}
.device_glow {
  position: absolute;
  left: -4px;
  right: -4px;
  top: -4px;
  bottom: -4px;
  border-radius: 2rem;
  background: linear-gradient(90deg, var(--dash-blue), var(--dash-blue-bright));
  opacity: 0.1;
  filter: blur(12px);
  pointer-events: none;
  z-index: 0;
  transition: opacity 1s ease;
}
@media (hover: hover) {
  .device_shell:hover .device_glow {
    opacity: 0.2;
    transition-duration: 0.2s;
  }
}
.device_card {
  position: relative;
  z-index: 1;
  border-radius: 30px;
  background: var(--surface);
  overflow: hidden;
  border: 1px solid rgba(220, 226, 234, 0.85);
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
}
.device_top {
  padding: 24px 24px 12px;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}
.device_info {
  flex: 1;
  min-width: 0;
  padding-right: 12px;
}
.online_row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.online_row_off .dot {
  background: #94a3b8;
}
.online_row_off .online_tag {
  color: #64748b;
}
.telemetry_hint {
  display: block;
  padding: 0 24px 8px;
  font-size: 10px;
  color: #94a3b8;
  line-height: 1.35;
}
.title_row {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 6px 12px;
}
.dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: var(--dash-online);
}
.online_tag {
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.16em;
  color: var(--dash-online);
  text-transform: uppercase;
}
.device_name {
  font-size: 22px;
  font-weight: 700;
  color: #111827;
  line-height: 1.25;
}
.device_id {
  font-size: 12px;
  color: var(--dash-id);
  font-weight: 500;
  line-height: 1.25;
  flex-shrink: 0;
}
.device_icon {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: var(--dash-blue-soft);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.stats {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  padding: 0 24px 18px;
}
.stat {
  background: var(--dash-stat-bg);
  border-radius: 16px;
  padding: 16px;
}
.stat_label {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--dash-id);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.04em;
  text-transform: uppercase;
}
.stat_value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin-top: 8px;
}
.num {
  font-size: 30px;
  font-weight: 800;
  color: #111827;
}
.unit {
  font-size: 14px;
  font-weight: 700;
  color: var(--dash-id);
}
.bar {
  margin-top: 10px;
  height: 4px;
  border-radius: 999px;
  background: rgba(180, 188, 200, 0.45);
  overflow: hidden;
}
.bar_fill {
  height: 100%;
  border-radius: 999px;
  background: var(--dash-blue);
}
.bar_fill_ter {
  background: var(--dash-thermal-bar);
}
.actions {
  padding: 0 24px 24px;
  display: flex;
  gap: 12px;
}
.btn_primary {
  flex: 1;
  border-radius: 14px;
  padding: 14px 0;
  display: flex;
  gap: 8px;
  align-items: center;
  justify-content: center;
  background: var(--dash-blue);
  color: #fff;
  font-weight: 800;
  font-size: 14px;
  box-shadow: 0 8px 20px rgba(0, 102, 218, 0.28);
  transition: transform 0.2s ease;
  cursor: pointer;
}
.btn_primary:active {
  transform: scale(0.95);
}
.btn_secondary {
  flex: 1;
  border-radius: 14px;
  padding: 14px 0;
  display: flex;
  gap: 8px;
  align-items: center;
  justify-content: center;
  background: var(--dash-stat-bg);
  color: var(--dash-btn-sec-icon);
  font-weight: 800;
  font-size: 14px;
  transition: transform 0.2s ease;
  cursor: pointer;
}
.btn_secondary:active {
  transform: scale(0.95);
}
.add_card {
  margin-top: 16px;
  border-radius: 28px;
  padding: 40px 0;
  border: 2px dashed rgba(148, 163, 184, 0.3);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--onSurfaceVariant);
  transition: border-color 0.25s ease, background-color 0.25s ease;
  cursor: pointer;
}
@media (hover: hover) {
  .add_card:hover {
    border-color: rgba(0, 89, 187, 0.4);
    background-color: rgba(0, 89, 187, 0.05);
  }
  .add_card:hover .add_icon {
    background: var(--primary);
    color: #fff;
  }
}
.add_icon {
  width: 48px;
  height: 48px;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--surfaceContainer);
  color: var(--primary);
  transition: background-color 0.25s ease, color 0.25s ease;
}
.add_text {
  font-size: 14px;
  font-weight: 800;
  letter-spacing: 0.04em;
}
.offline_card {
  margin-top: 16px;
  border-radius: 16px;
  padding: 20px;
  background: var(--surfaceLow);
  border: 1px solid rgba(148, 163, 184, 0.1);
  display: flex;
  align-items: center;
  justify-content: space-between;
  opacity: 0.6;
  filter: grayscale(1);
}
.offline_card_active {
  opacity: 1;
  filter: none;
}
.offline_left {
  display: flex;
  align-items: center;
  gap: 16px;
}
.offline_icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
}
.offline_title {
  display: block;
  font-size: 14px;
  font-weight: 800;
  color: var(--onSurface);
}
.offline_sub {
  display: block;
  margin-top: 4px;
  font-size: 10px;
  color: var(--onSurfaceVariant);
  font-weight: 600;
}
.offline_badge {
  font-size: 10px;
  font-weight: 800;
  padding: 4px 8px;
  border-radius: 6px;
  background: #e2e8f0;
  color: #64748b;
}
.offline_badge_on {
  background: #dcfce7;
  color: #166534;
}
</style>
