import React, { useEffect, useState } from 'react';
import { adminFetch } from '../api/client';
import { useAdminMe } from '../context/AdminMeContext';

type Sku = {
  id: number;
  skuCode: string;
  name: string;
  color: string;
  storage: string;
  priceCents: number;
  currency: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
};
type Paged<T> = { items: T[]; total: number; page: number; size: number };
type BatchResp = { updated: number; requested?: number };

export default function Skus() {
  const { can } = useAdminMe();
  const canSkuWrite = can('SKU_WRITE');
  const [rows, setRows] = useState<Sku[]>([]);
  const [q, setQ] = useState('');
  const [total, setTotal] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [selected, setSelected] = useState<Record<number, boolean>>({});
  const [batching, setBatching] = useState(false);
  const [batchMsg, setBatchMsg] = useState<string | null>(null);

  const load = () => {
    const p = new URLSearchParams();
    p.set('page', '0');
    p.set('size', '100');
    if (q.trim()) p.set('q', q.trim());
    adminFetch<Paged<Sku>>(`/admin/api/skus?${p.toString()}`)
      .then((r) => {
        setRows(r.items);
        setTotal(r.total);
      })
      .catch((e: any) => setError(e?.message || '加载失败'));
  };

  useEffect(() => {
    load();
  }, []);

  const selectedIds = Object.entries(selected)
    .filter(([, v]) => v)
    .map(([k]) => Number(k))
    .filter((n) => Number.isFinite(n));

  const toggleAll = () => {
    const allSelected = rows.length > 0 && rows.every((r) => selected[r.id]);
    if (allSelected) {
      setSelected({});
      return;
    }
    const next: Record<number, boolean> = {};
    for (const r of rows) next[r.id] = true;
    setSelected(next);
  };

  const toggleActive = async (id: number, active: boolean) => {
    try {
      await adminFetch(`/admin/api/skus/${id}`, {
        method: 'PATCH',
        body: JSON.stringify({ active: !active }),
      });
      load();
    } catch (e: any) {
      setError(e?.message || '更新失败');
    }
  };

  const updatePrice = async (id: number) => {
    const next = window.prompt('输入新的价格（元）');
    if (!next) return;
    const cents = Math.round(Number(next) * 100);
    if (!Number.isFinite(cents) || cents <= 0) return;
    try {
      await adminFetch(`/admin/api/skus/${id}`, {
        method: 'PATCH',
        body: JSON.stringify({ priceCents: cents }),
      });
      load();
    } catch (e: any) {
      setError(e?.message || '更新失败');
    }
  };

  const batchUpdate = async (patch: { priceCents?: number; active?: boolean }) => {
    if (selectedIds.length === 0) {
      setError('请先选择要操作的 SKU。');
      return;
    }
    setBatching(true);
    setError(null);
    setBatchMsg(null);
    try {
      const resp = await adminFetch<BatchResp>('/admin/api/skus/batch', {
        method: 'PATCH',
        body: JSON.stringify({ skuIds: selectedIds, ...patch }),
      });
      setBatchMsg(`批量操作完成：请求 ${resp.requested ?? selectedIds.length} 条，实际更新 ${resp.updated} 条。`);
      setSelected({});
      load();
    } catch (e: any) {
      setError(e?.message || '批量操作失败');
    } finally {
      setBatching(false);
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-3xl font-bold tracking-tight">SKU 运营</h1>
      {!canSkuWrite && <p className="text-sm text-white/50">当前账号仅有查看权限，改价与上下架已隐藏。</p>}
      {canSkuWrite && (
        <div className="bg-black/30 border border-white/10 rounded-2xl p-5 flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <div className="text-sm text-white/70">
            已选择 <span className="font-bold text-white">{selectedIds.length}</span> 个
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              disabled={batching || selectedIds.length === 0}
              onClick={() => batchUpdate({ active: true })}
              className="px-3 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold hover:bg-white/15 disabled:opacity-50"
            >
              批量上架
            </button>
            <button
              type="button"
              disabled={batching || selectedIds.length === 0}
              onClick={() => batchUpdate({ active: false })}
              className="px-3 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold hover:bg-white/15 disabled:opacity-50"
            >
              批量下架
            </button>
            <button
              type="button"
              disabled={batching || selectedIds.length === 0}
              onClick={async () => {
                const next = window.prompt('批量改价（元）');
                if (!next) return;
                const cents = Math.round(Number(next) * 100);
                if (!Number.isFinite(cents) || cents <= 0) return;
                await batchUpdate({ priceCents: cents });
              }}
              className="px-3 py-2 rounded-xl bg-[#00c6ff] text-black text-sm font-semibold hover:bg-[#00b0e6] disabled:opacity-50"
            >
              批量改价
            </button>
          </div>
        </div>
      )}
      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 flex gap-3">
        <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="按编码/名称搜索" className="flex-1 bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
        <button onClick={load} className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold hover:bg-white/15">搜索</button>
      </div>
      {error && <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>}
      {batchMsg && <div className="bg-emerald-500/10 border border-emerald-500/30 text-emerald-200 rounded-2xl px-4 py-3 text-sm">{batchMsg}</div>}
      <div className="bg-black/30 border border-white/10 rounded-2xl overflow-hidden">
        <div className="px-4 py-3 text-xs text-white/50 border-b border-white/10">共 {total} 条</div>
        <div className="divide-y divide-white/10">
          {rows.map((s) => (
            <div key={s.id} className="p-4 flex items-center justify-between gap-4">
              {canSkuWrite ? (
                <input
                  type="checkbox"
                  checked={!!selected[s.id]}
                  onChange={(e) => setSelected((prev) => ({ ...prev, [s.id]: e.target.checked }))}
                  className="accent-[#00c6ff]"
                />
              ) : null}
              <div>
                <div className="font-semibold">{s.name} <span className="text-white/50 text-xs font-mono">{s.skuCode}</span></div>
                <div className="text-xs text-white/50">{s.color} / {s.storage} / {s.active ? 'ACTIVE' : 'INACTIVE'}</div>
              </div>
              {canSkuWrite ? (
                <div className="flex items-center gap-3">
                  <button type="button" onClick={() => updatePrice(s.id)} className="px-3 py-1 rounded-lg text-xs bg-white/10 border border-white/10 hover:bg-white/15">改价 ¥{(s.priceCents / 100).toFixed(2)}</button>
                  <button type="button" onClick={() => toggleActive(s.id, s.active)} className="px-3 py-1 rounded-lg text-xs bg-white/10 border border-white/10 hover:bg-white/15">{s.active ? '下架' : '上架'}</button>
                </div>
              ) : (
                <div className="text-xs text-white/40">¥{(s.priceCents / 100).toFixed(2)}</div>
              )}
            </div>
          ))}
          {rows.length === 0 && <div className="p-8 text-white/50">暂无数据。</div>}
        </div>
      </div>
      {canSkuWrite && rows.length > 0 && (
        <div className="flex items-center justify-between">
          <button
            type="button"
            onClick={toggleAll}
            className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold hover:bg-white/15"
          >
            {rows.length > 0 && rows.every((r) => selected[r.id]) ? '取消全选' : '全选本页'}
          </button>
          <div className="text-xs text-white/50">批量操作作用于“本页已选”</div>
        </div>
      )}
      {canSkuWrite && selectedIds.length > 0 && (
        <div className="text-xs text-white/50">
          已选 SKU ID：{selectedIds.join(', ')}
        </div>
      )}
    </div>
  );
}
