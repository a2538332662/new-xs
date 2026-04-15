import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { adminFetch, getAdminToken } from '../api/client';

export type AdminMe = {
  id: number;
  email: string;
  status: string;
  roleCodes: string[];
  permissions: string[];
};

type Ctx = {
  me: AdminMe | null;
  loading: boolean;
  refresh: () => void;
  can: (permission: string) => boolean;
};

const AdminMeContext = createContext<Ctx | null>(null);

export function AdminMeProvider({ children }: { children: React.ReactNode }) {
  const loc = useLocation();
  const [me, setMe] = useState<AdminMe | null>(null);
  const [loading, setLoading] = useState(true);

  const refresh = useCallback(() => {
    if (!getAdminToken()) {
      setMe(null);
      setLoading(false);
      return;
    }
    setLoading(true);
    adminFetch<AdminMe>('/admin/api/auth/me')
      .then(setMe)
      .catch(() => setMe(null))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    refresh();
  }, [loc.pathname, refresh]);

  useEffect(() => {
    const onAuth = () => refresh();
    window.addEventListener('cc_admin_auth_change' as any, onAuth);
    return () => window.removeEventListener('cc_admin_auth_change' as any, onAuth);
  }, [refresh]);

  const can = useCallback((permission: string) => !!me?.permissions?.includes(permission), [me]);

  const value = useMemo(() => ({ me, loading, refresh, can }), [me, loading, refresh, can]);

  return <AdminMeContext.Provider value={value}>{children}</AdminMeContext.Provider>;
}

export function useAdminMe(): Ctx {
  const ctx = useContext(AdminMeContext);
  if (!ctx) throw new Error('useAdminMe must be used within AdminMeProvider');
  return ctx;
}

/** 顶栏 Logo 跳转：按权限选第一个可用首页 */
export function useAdminHomePath(can: (p: string) => boolean): string {
  return useMemo(() => {
    if (can('DASHBOARD_READ')) return '/dashboard';
    if (can('ORDER_READ')) return '/orders';
    if (can('PAYMENT_READ')) return '/payments';
    if (can('USER_READ')) return '/users';
    if (can('AUDIT_READ')) return '/audit-logs';
    if (can('ADMIN_USER_MANAGE')) return '/admin-users';
    if (can('SKU_READ')) return '/skus';
    if (can('OPS_METRICS_READ')) return '/ops';
    return '/dashboard';
  }, [can]);
}
