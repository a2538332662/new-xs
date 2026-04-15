import { request } from '@/utils/request';

/** 小程序登录：与 backend-miniapp-api 一致 */
export interface LoginOpenIdBody {
  openId: string;
  nickname?: string;
  avatarUrl?: string;
}

export interface LoginResponse {
  token: string;
  userId?: number;
  openId?: string;
  nickname?: string;
  avatarUrl?: string | null;
}

export interface MeResponse {
  userId?: number;
  openId?: string;
  nickname?: string;
  avatarUrl?: string | null;
  email?: string | null;
}

export function authLogin(body: LoginOpenIdBody) {
  return request<LoginResponse>({
    path: '/api/auth/login',
    method: 'POST',
    data: body as unknown as Record<string, unknown>,
    skipAuth: true,
  });
}

export function authMe() {
  return request<MeResponse>({ path: '/api/auth/me', method: 'GET' });
}
