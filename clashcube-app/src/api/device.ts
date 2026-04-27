import { CURRENT_DEVICE_UUID_KEY } from '@/config/api';
import { request } from '@/utils/request';
import { getEffectiveAuthScope } from '@/utils/authScope';

export type DeviceStatus = 'ONLINE' | 'OFFLINE' | 'UNACTIVATED' | string;

export interface DeviceListItem {
  deviceUuid: string;
  deviceName?: string | null;
  status: DeviceStatus;
  activated?: number;
  lastOnlineTime?: string | number | null;
  lastOfflineTime?: string | number | null;
  daemonVersion?: string | null;
}

export interface DeviceListData {
  items: DeviceListItem[];
}

export interface BindBody {
  deviceUuid: string;
  deviceName?: string;
}

export interface UnbindBody {
  deviceUuid: string;
  deviceName?: string;
}

const ACCOUNT_DEVICE_UUID_PREFIX = 'cc_current_device_uuid_by_scope_v1:';
const ACCOUNT_DEVICE_LIST_PREFIX = 'cc_device_list_by_scope_v1:';

function currentDeviceScopeKey(): string {
  const scope = getEffectiveAuthScope();
  return scope ? `${ACCOUNT_DEVICE_UUID_PREFIX}${scope}` : '';
}

function currentDeviceListScopeKey(): string {
  const scope = getEffectiveAuthScope();
  return scope ? `${ACCOUNT_DEVICE_LIST_PREFIX}${scope}` : '';
}

function getScopedCurrentDeviceUuid(): string {
  const key = currentDeviceScopeKey();
  if (!key) return '';
  try {
    return String(uni.getStorageSync(key) || '').trim();
  } catch {
    return '';
  }
}

function setScopedCurrentDeviceUuid(uuid: string): void {
  const key = currentDeviceScopeKey();
  if (!key) return;
  const value = String(uuid || '').trim();
  try {
    if (value) uni.setStorageSync(key, value);
    else uni.removeStorageSync(key);
  } catch {
    /* ignore */
  }
}

export function getCachedDeviceListForCurrentAccount(): DeviceListItem[] {
  const key = currentDeviceListScopeKey();
  if (!key) return [];
  try {
    const raw = uni.getStorageSync(key);
    if (!raw) return [];
    const parsed = typeof raw === 'string' ? JSON.parse(raw) : raw;
    return Array.isArray(parsed) ? (parsed as DeviceListItem[]) : [];
  } catch {
    return [];
  }
}

export function setCachedDeviceListForCurrentAccount(items: DeviceListItem[]): void {
  const key = currentDeviceListScopeKey();
  if (!key) return;
  try {
    if (!items.length) {
      uni.removeStorageSync(key);
      return;
    }
    uni.setStorageSync(key, items);
  } catch {
    /* ignore */
  }
}

export function rememberBoundDeviceForCurrentAccount(item: DeviceListItem): void {
  const uuid = String(item.deviceUuid || '').trim();
  if (!uuid) return;
  const list = getCachedDeviceListForCurrentAccount();
  const next = list.filter((x) => String(x.deviceUuid || '').trim() !== uuid);
  next.unshift(item);
  setCachedDeviceListForCurrentAccount(next);
  setCurrentDeviceUuid(uuid);
}

export function forgetBoundDeviceForCurrentAccount(deviceUuid: string): void {
  const uuid = String(deviceUuid || '').trim();
  if (!uuid) return;
  const next = getCachedDeviceListForCurrentAccount().filter(
    (x) => String(x.deviceUuid || '').trim() !== uuid,
  );
  setCachedDeviceListForCurrentAccount(next);
}

/** 兼容后端返回 `{ items:[] }` 或直接数组 */
export async function deviceList(): Promise<DeviceListItem[]> {
  const raw = await request<DeviceListData | DeviceListItem[]>({ path: '/api/device/list', method: 'GET' });
  if (Array.isArray(raw)) return raw;
  const items = (raw as DeviceListData)?.items;
  return Array.isArray(items) ? items : [];
}

export function deviceBind(body: BindBody) {
  return request<unknown>({
    path: '/api/device/bind',
    method: 'POST',
    data: body as unknown as Record<string, unknown>,
  });
}

export function deviceUnbind(body: UnbindBody) {
  return request<unknown>({
    path: '/api/device/unbind',
    method: 'POST',
    data: body as unknown as Record<string, unknown>,
  });
}

export interface DeviceDetail {
  deviceUuid?: string;
  deviceName?: string | null;
  status?: string;
  config?: Record<string, unknown> | null;
  [key: string]: unknown;
}

export function getDeviceDetail(deviceUuid: string) {
  return request<DeviceDetail>({
    path: `/api/device/${encodeURIComponent(deviceUuid)}/detail`,
    method: 'GET',
  });
}

/** 列表加载成功后同步当前选中设备到本地（供 AI / 配置页使用） */
export function pickDefaultDeviceUuid(items: DeviceListItem[]): string | null {
  if (!items.length) {
    try {
      uni.removeStorageSync(CURRENT_DEVICE_UUID_KEY);
    } catch {
      /* ignore */
    }
    setScopedCurrentDeviceUuid('');
    return null;
  }
  let current = '';
  current = getScopedCurrentDeviceUuid();
  if (!current) {
    try {
      current = String(uni.getStorageSync(CURRENT_DEVICE_UUID_KEY) || '').trim();
    } catch {
      current = '';
    }
  }
  if (current && items.some((x) => x.deviceUuid === current)) {
    try {
      uni.setStorageSync(CURRENT_DEVICE_UUID_KEY, current);
    } catch {
      /* ignore */
    }
    setScopedCurrentDeviceUuid(current);
    return current;
  }
  const online = items.find((x) => String(x.status).toUpperCase() === 'ONLINE');
  const pick = online?.deviceUuid ?? items[0].deviceUuid;
  try {
    uni.setStorageSync(CURRENT_DEVICE_UUID_KEY, pick);
  } catch {
    /* ignore */
  }
  setScopedCurrentDeviceUuid(pick);
  return pick;
}

export function getCurrentDeviceUuid(): string {
  const scoped = getScopedCurrentDeviceUuid();
  if (scoped) return scoped;
  try {
    return String(uni.getStorageSync(CURRENT_DEVICE_UUID_KEY) || '').trim();
  } catch {
    return '';
  }
}

export function setCurrentDeviceUuid(uuid: string) {
  const value = String(uuid || '').trim();
  try {
    uni.setStorageSync(CURRENT_DEVICE_UUID_KEY, value);
  } catch {
    /* ignore */
  }
  setScopedCurrentDeviceUuid(value);
}
