import { CURRENT_DEVICE_UUID_KEY } from '@/config/api';
import { request } from '@/utils/request';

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
    return null;
  }
  let current = '';
  try {
    current = String(uni.getStorageSync(CURRENT_DEVICE_UUID_KEY) || '');
  } catch {
    current = '';
  }
  if (current && items.some((x) => x.deviceUuid === current)) return current;
  const online = items.find((x) => String(x.status).toUpperCase() === 'ONLINE');
  const pick = online?.deviceUuid ?? items[0].deviceUuid;
  try {
    uni.setStorageSync(CURRENT_DEVICE_UUID_KEY, pick);
  } catch {
    /* ignore */
  }
  return pick;
}

export function getCurrentDeviceUuid(): string {
  try {
    return String(uni.getStorageSync(CURRENT_DEVICE_UUID_KEY) || '');
  } catch {
    return '';
  }
}

export function setCurrentDeviceUuid(uuid: string) {
  try {
    uni.setStorageSync(CURRENT_DEVICE_UUID_KEY, uuid);
  } catch {
    /* ignore */
  }
}
