import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { adminFetch } from '../api/client';

type AuditRow = {
  id: number;
  adminUserId: number | null;
  action: string;
  targetType: string | null;
  targetId: string | null;
  requestId: string | null;
  ip: string | null;
  userAgent: string | null;
  diffJson: string | null;
  createdAt: string;
};

type Paged<T> = { items: T[]; total: number; page: number; size: number };

export default function AuditLogs() {
  const [params, setParams] = useSearchParams();
  const [rows, setRows] = useState<AuditRow[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const page = Number(params.get('page') || '0') || 0;
  const size = Number(params.get('size') || '30') || 30;
  const action = params.get('action') || '';
  const targetType = params.get('targetType') || '';
  const targetId = params.get('targetId') || '';

  useEffect(() => {
    const q = new URLSearchParams();
    q.set('page', String(page));
    q.set('size', String(size));
    if (action) q.set('action', action);
    if (targetType) q.set('targetType', targetType);
    if (targetId) q.set('targetId', targetId);
    setLoading(true);
    adminFetch<Paged<AuditRow>>(`/admin/api/audit-logs?${q.toString()}`)
      .then((r) => {
        setRows(r.items);
        setTotal(r.total);
      })
      .catch((e: any) => setError(e?.message || '加载失败'))
      .finally(() => setLoading(false));
  }, [page, size, action, targetType, targetId]);

  const set = (k: string, v: string) => {
    const next = new URLSearchParams(params);
    if (!v) next.delete(k);
    else next.set(k, v);
    next.set('page', '0');
    setParams(next);
  };

  return (
    <div className="space-y-6">
      <h1 className="text-3xl font-bold tracking-tight">审计日志</h1>
      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 grid md:grid-cols-3 gap-4">
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">动作</div>
          <input value={action} onChange={(e) => set('action', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">目标类型</div>
          <input value={targetType} onChange={(e) => set('targetType', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">目标ID</div>
          <input value={targetId} onChange={(e) => set('targetId', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
        </div>
      </div>
      {error && <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>}
      <div className="bg-black/30 border border-white/10 rounded-2xl overflow-hidden">
        <div className="px-4 py-3 text-xs text-white/50 border-b border-white/10">{loading ? '加载中…' : `共 ${total} 条`}</div>
        <div className="divide-y divide-white/10">
          {rows.map((a) => (
            <div key={a.id} className="p-4">
              <div className="flex items-center justify-between gap-4">
                <div className="font-semibold">{a.action}</div>
                <div className="text-xs text-white/50">{new Date(a.createdAt).toLocaleString()}</div>
              </div>
              <div className="text-xs text-white/50 mt-1">
                adminUserId: {a.adminUserId ?? '-'} | {a.targetType ?? '-'}:{a.targetId ?? '-'} | ip: {a.ip ?? '-'}
              </div>
              {a.diffJson ? <pre className="mt-2 text-xs text-white/60 bg-black/40 rounded-lg p-2 overflow-x-auto">{a.diffJson}</pre> : null}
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

