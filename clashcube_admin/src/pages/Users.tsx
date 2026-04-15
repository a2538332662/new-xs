import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { adminFetch } from '../api/client';
import { useAdminMe } from '../context/AdminMeContext';

type UserRow = { id: number; email: string; createdAt: string; updatedAt: string };
type Paged<T> = { items: T[]; total: number; page: number; size: number };

export default function Users() {
  const { can } = useAdminMe();
  const [params, setParams] = useSearchParams();
  const [rows, setRows] = useState<UserRow[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const page = Number(params.get('page') || '0') || 0;
  const size = Number(params.get('size') || '20') || 20;
  const email = params.get('email') || '';

  useEffect(() => {
    const q = new URLSearchParams();
    q.set('page', String(page));
    q.set('size', String(size));
    if (email) q.set('email', email);
    setLoading(true);
    adminFetch<Paged<UserRow>>(`/admin/api/users?${q.toString()}`)
      .then((r) => {
        setRows(r.items);
        setTotal(r.total);
      })
      .catch((e: any) => setError(e?.message || '加载失败'))
      .finally(() => setLoading(false));
  }, [page, size, email]);

  const set = (k: string, v: string) => {
    const next = new URLSearchParams(params);
    if (!v) next.delete(k);
    else next.set(k, v);
    next.set('page', '0');
    setParams(next);
  };

  return (
    <div className="space-y-6">
      <h1 className="text-3xl font-bold tracking-tight">用户管理</h1>
      {!can('USER_PII_READ') && (
        <p className="text-sm text-amber-200/80 bg-amber-500/10 border border-amber-500/25 rounded-xl px-4 py-2">
          列表中的邮箱已脱敏；完整邮箱与资金类汇总需具备用户隐私权限。
        </p>
      )}
      <div className="bg-black/30 border border-white/10 rounded-2xl p-5">
        <div className="text-xs font-semibold text-white/60 mb-2">邮箱检索</div>
        <input value={email} onChange={(e) => set('email', e.target.value)} className="w-full md:w-[360px] bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
      </div>
      {error && <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>}
      <div className="bg-black/30 border border-white/10 rounded-2xl overflow-hidden">
        <div className="px-4 py-3 text-xs text-white/50 border-b border-white/10">{loading ? '加载中…' : `共 ${total} 条`}</div>
        <div className="divide-y divide-white/10">
          {rows.map((u) => (
            <div key={u.id} className="p-4 flex items-center justify-between gap-4">
              <div>
                <div className="font-semibold">
                  <Link className="hover:underline" to={`/users/${u.id}`}>{u.email}</Link>
                </div>
                <div className="text-xs text-white/50">ID: {u.id}</div>
              </div>
              <div className="text-xs text-white/50">{new Date(u.createdAt).toLocaleString()}</div>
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

