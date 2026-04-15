import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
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
type Paged<T> = { items: T[]; total: number; page: number; size: number };

export default function AdminUsers() {
  const { can } = useAdminMe();
  const canManage = can('ADMIN_USER_MANAGE');
  const [params, setParams] = useSearchParams();
  const [rows, setRows] = useState<AdminUser[]>([]);
  const [roles, setRoles] = useState<AdminRole[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [createEmail, setCreateEmail] = useState('');
  const [createPassword, setCreatePassword] = useState('');
  const [createRoles, setCreateRoles] = useState<string[]>(['OPS']);
  const [creating, setCreating] = useState(false);

  const page = Number(params.get('page') || '0') || 0;
  const size = Number(params.get('size') || '20') || 20;
  const email = params.get('email') || '';
  const status = params.get('status') || '';

  const set = (k: string, v: string) => {
    const next = new URLSearchParams(params);
    if (!v) next.delete(k);
    else next.set(k, v);
    next.set('page', '0');
    setParams(next);
  };

  const load = () => {
    setError(null);
    setLoading(true);
    const q = new URLSearchParams();
    q.set('page', String(page));
    q.set('size', String(size));
    if (email) q.set('email', email);
    if (status) q.set('status', status);
    adminFetch<Paged<AdminUser>>(`/admin/api/admin-users?${q.toString()}`)
      .then((res) => {
        setRows(res.items);
        setTotal(res.total);
      })
      .catch((e: any) => setError(e?.message || '加载失败'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    adminFetch<AdminRole[]>('/admin/api/admin-users/roles')
      .then(setRoles)
      .catch((e: any) => setError(e?.message || '角色加载失败'));
  }, []);

  useEffect(() => {
    load();
  }, [page, size, email, status]);

  const toggleRole = (code: string) => {
    setCreateRoles((prev) => (prev.includes(code) ? prev.filter((x) => x !== code) : [...prev, code]));
  };

  const create = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setCreating(true);
    try {
      await adminFetch('/admin/api/admin-users', {
        method: 'POST',
        body: JSON.stringify({ email: createEmail, password: createPassword, roleCodes: createRoles }),
      });
      setCreateEmail('');
      setCreatePassword('');
      setCreateRoles(['OPS']);
      load();
    } catch (err: any) {
      setError(err?.message || '创建失败');
    } finally {
      setCreating(false);
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-3xl font-bold tracking-tight">管理员账号</h1>
      {error && <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>}

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 grid md:grid-cols-3 gap-4">
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">邮箱检索</div>
          <input value={email} onChange={(e) => set('email', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">状态</div>
          <select value={status} onChange={(e) => set('status', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]">
            <option value="">全部</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="DISABLED">DISABLED</option>
          </select>
        </div>
      </div>

      {canManage && (
        <form onSubmit={create} className="bg-black/30 border border-white/10 rounded-2xl p-5 space-y-4">
          <div className="font-semibold">新建管理员</div>
          <div className="grid md:grid-cols-2 gap-4">
            <input required type="email" value={createEmail} onChange={(e) => setCreateEmail(e.target.value)} placeholder="admin@example.com" className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
            <input required type="password" value={createPassword} onChange={(e) => setCreatePassword(e.target.value)} placeholder="初始密码" className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
          </div>
          <div className="flex flex-wrap gap-2">
            {roles.map((r) => (
              <button
                type="button"
                key={r.id}
                onClick={() => toggleRole(r.code)}
                className={`px-3 py-1 rounded-full text-xs border ${createRoles.includes(r.code) ? 'bg-[#00c6ff] text-black border-[#00c6ff]' : 'bg-black border-white/20 text-white/80'}`}
              >
                {r.code}
              </button>
            ))}
          </div>
          <button disabled={creating} type="submit" className="px-4 py-2 rounded-xl bg-[#00c6ff] text-black font-semibold hover:bg-[#00b0e6] disabled:opacity-60">{creating ? '创建中…' : '创建管理员'}</button>
        </form>
      )}

      <div className="bg-black/30 border border-white/10 rounded-2xl overflow-hidden">
        <div className="px-4 py-3 text-xs text-white/50 border-b border-white/10">{loading ? '加载中…' : `共 ${total} 条`}</div>
        <div className="divide-y divide-white/10">
          {rows.map((u) => (
            <div key={u.id} className="p-4 flex items-center justify-between gap-4">
              <div>
                <div className="font-semibold">
                  <Link className="hover:underline" to={`/admin-users/${u.id}`}>{u.email}</Link>
                </div>
                <div className="text-xs text-white/50">状态：{u.status} | 角色：{u.roleCodes.join(', ') || '-'}</div>
              </div>
              <div className="text-right text-xs text-white/50">
                <div>最后登录：{u.lastLoginAt ? new Date(u.lastLoginAt).toLocaleString() : '-'}</div>
                <div>创建：{new Date(u.createdAt).toLocaleString()}</div>
              </div>
            </div>
          ))}
          {rows.length === 0 && <div className="p-8 text-white/50">暂无数据。</div>}
        </div>
      </div>

      <div className="flex items-center justify-between">
        <button type="button" onClick={() => set('page', String(Math.max(0, page - 1)))} disabled={page <= 0} className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold disabled:opacity-50 hover:bg-white/15">上一页</button>
        <button type="button" onClick={() => set('page', String(page + 1))} disabled={(page + 1) * size >= total} className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold disabled:opacity-50 hover:bg-white/15">下一页</button>
      </div>
    </div>
  );
}
