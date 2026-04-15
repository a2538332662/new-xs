import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { adminFetch } from '../api/client';
import { useAdminMe } from '../context/AdminMeContext';

type AdminRole = { id: number; code: string; name: string };
type AdminUser = {
  id: number;
  email: string;
  status: string;
  lastLoginAt: string | null;
  createdAt: string;
  updatedAt: string;
  roleCodes: string[];
};
type AdminUserDetailDto = { user: AdminUser; roles: AdminRole[] };

export default function AdminUserDetail() {
  const { can } = useAdminMe();
  const canManage = can('ADMIN_USER_MANAGE');
  const { adminUserId } = useParams();
  const [detail, setDetail] = useState<AdminUserDetailDto | null>(null);
  const [allRoles, setAllRoles] = useState<AdminRole[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [pwd, setPwd] = useState('');
  const [saving, setSaving] = useState(false);

  const load = () => {
    if (!adminUserId) return;
    setLoading(true);
    setError(null);
    Promise.all([
      adminFetch<AdminUserDetailDto>(`/admin/api/admin-users/${adminUserId}`),
      adminFetch<AdminRole[]>('/admin/api/admin-users/roles'),
    ])
      .then(([d, roles]) => {
        setDetail(d);
        setAllRoles(roles);
      })
      .catch((e: any) => setError(e?.message || '加载失败'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [adminUserId]);

  const updateStatus = async (status: 'ACTIVE' | 'DISABLED') => {
    if (!adminUserId) return;
    setSaving(true);
    setError(null);
    try {
      const d = await adminFetch<AdminUserDetailDto>(`/admin/api/admin-users/${adminUserId}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setDetail(d);
    } catch (e: any) {
      setError(e?.message || '状态更新失败');
    } finally {
      setSaving(false);
    }
  };

  const resetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!adminUserId || !pwd.trim()) return;
    setSaving(true);
    setError(null);
    try {
      await adminFetch(`/admin/api/admin-users/${adminUserId}/password`, {
        method: 'PATCH',
        body: JSON.stringify({ password: pwd }),
      });
      setPwd('');
    } catch (e: any) {
      setError(e?.message || '重置密码失败');
    } finally {
      setSaving(false);
    }
  };

  const toggleRole = async (code: string) => {
    if (!adminUserId || !detail) return;
    const next = detail.user.roleCodes.includes(code)
      ? detail.user.roleCodes.filter((x) => x !== code)
      : [...detail.user.roleCodes, code];
    setSaving(true);
    setError(null);
    try {
      const d = await adminFetch<AdminUserDetailDto>(`/admin/api/admin-users/${adminUserId}/roles`, {
        method: 'PATCH',
        body: JSON.stringify({ roleCodes: next }),
      });
      setDetail(d);
    } catch (e: any) {
      setError(e?.message || '角色更新失败');
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <div className="text-white/60">加载中…</div>;
  if (error) return <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>;
  if (!detail) return null;

  return (
    <div className="space-y-6">
      <div className="flex items-start justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">管理员详情</h1>
          <div className="text-white/60 text-sm mt-2">{detail.user.email}</div>
        </div>
        <Link to="/admin-users" className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold hover:bg-white/15">返回管理员列表</Link>
      </div>

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 grid md:grid-cols-2 gap-4 text-sm">
        <div>ID：{detail.user.id}</div>
        <div>状态：{detail.user.status}</div>
        <div>最后登录：{detail.user.lastLoginAt ? new Date(detail.user.lastLoginAt).toLocaleString() : '-'}</div>
        <div>创建时间：{new Date(detail.user.createdAt).toLocaleString()}</div>
      </div>

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 space-y-3">
        <div className="font-semibold">角色</div>
        {canManage ? (
          <div className="flex flex-wrap gap-2">
            {allRoles.map((r) => (
              <button
                type="button"
                key={r.id}
                disabled={saving}
                onClick={() => toggleRole(r.code)}
                className={`px-3 py-1 rounded-full text-xs border ${detail.user.roleCodes.includes(r.code) ? 'bg-[#00c6ff] text-black border-[#00c6ff]' : 'bg-black border-white/20 text-white/80'} disabled:opacity-60`}
              >
                {r.code}
              </button>
            ))}
          </div>
        ) : (
          <div className="flex flex-wrap gap-2">
            {detail.user.roleCodes.length === 0 ? (
              <span className="text-sm text-white/50">（无）</span>
            ) : (
              detail.user.roleCodes.map((code) => (
                <span key={code} className="px-3 py-1 rounded-full text-xs border bg-black border-white/20 text-white/80">{code}</span>
              ))
            )}
          </div>
        )}
      </div>

      {canManage && (
        <>
          <div className="bg-black/30 border border-white/10 rounded-2xl p-5 space-y-3">
            <div className="font-semibold">账号状态</div>
            <div className="flex gap-3">
              <button type="button" disabled={saving} onClick={() => updateStatus('ACTIVE')} className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold hover:bg-white/15 disabled:opacity-60">启用</button>
              <button type="button" disabled={saving} onClick={() => updateStatus('DISABLED')} className="px-4 py-2 rounded-xl bg-red-500/20 border border-red-500/40 text-sm font-semibold hover:bg-red-500/30 disabled:opacity-60">禁用</button>
            </div>
          </div>

          <form onSubmit={resetPassword} className="bg-black/30 border border-white/10 rounded-2xl p-5 space-y-3">
            <div className="font-semibold">重置密码</div>
            <div className="flex gap-3">
              <input value={pwd} onChange={(e) => setPwd(e.target.value)} type="password" required className="flex-1 bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" placeholder="新密码" />
              <button disabled={saving} type="submit" className="px-4 py-2 rounded-xl bg-[#00c6ff] text-black font-semibold hover:bg-[#00b0e6] disabled:opacity-60">确认重置</button>
            </div>
          </form>
        </>
      )}
    </div>
  );
}
