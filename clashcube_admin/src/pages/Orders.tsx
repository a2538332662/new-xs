import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { adminFetch } from '../api/client';

type AdminOrderRow = {
  id: number;
  orderNo: string;
  userId: number | null;
  status: string;
  shippingStatus: string;
  carrier: string | null;
  trackingNo: string | null;
  amountCents: number;
  currency: string;
  receiverName: string;
  receiverPhone: string;
  receiverAddress: string;
  adminNote: string | null;
  createdAt: string;
  updatedAt: string;
  shippedAt: string | null;
  deliveredAt: string | null;
};

type Paged<T> = { items: T[]; total: number; page: number; size: number };

function shippingLabel(s: string) {
  const m: Record<string, string> = { NONE: '未发货', PENDING_SHIP: '待发货', SHIPPED: '运输中', DELIVERED: '已签收' };
  return m[s] || s;
}

function payLabel(s: string) {
  const m: Record<string, string> = { PENDING_PAY: '待支付', PAID: '已支付', CANCELLED: '已取消' };
  return m[s] || s;
}

export default function Orders() {
  const [params, setParams] = useSearchParams();
  const [rows, setRows] = useState<AdminOrderRow[]>([]);
  const [total, setTotal] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const createdFromRef = useRef<HTMLInputElement>(null);
  const createdToRef = useRef<HTMLInputElement>(null);

  const page = Number(params.get('page') || '0') || 0;
  const size = Number(params.get('size') || '20') || 20;
  const qOrderNo = params.get('orderNo') || '';
  const qTrackingNo = params.get('trackingNo') || '';
  const qStatus = params.get('status') || '';
  const qShipping = params.get('shippingStatus') || '';
  const qCreatedFrom = params.get('createdFrom') || '';
  const qCreatedTo = params.get('createdTo') || '';

  const query = useMemo(
    () => ({ page, size, orderNo: qOrderNo || undefined, trackingNo: qTrackingNo || undefined, status: qStatus || undefined, shippingStatus: qShipping || undefined, createdFrom: qCreatedFrom || undefined, createdTo: qCreatedTo || undefined }),
    [page, size, qOrderNo, qTrackingNo, qStatus, qShipping, qCreatedFrom, qCreatedTo]
  );

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);
    adminFetch<Paged<AdminOrderRow>>(
      `/admin/api/orders?${new URLSearchParams(
        Object.entries(query)
          .filter(([, v]) => v != null && v !== '')
          .map(([k, v]) => [k, String(v)])
      ).toString()}`
    )
      .then((res) => {
        if (cancelled) return;
        setRows(res.items);
        setTotal(res.total);
      })
      .catch((e: any) => !cancelled && setError(e?.message || '加载失败'))
      .finally(() => !cancelled && setLoading(false));
    return () => {
      cancelled = true;
    };
  }, [query]);

  const set = (k: string, v: string) => {
    const next = new URLSearchParams(params);
    if (!v) next.delete(k);
    else next.set(k, v);
    next.set('page', '0');
    setParams(next);
  };

  const nextPage = () => setParams((p) => {
    const n = new URLSearchParams(p);
    n.set('page', String(page + 1));
    return n;
  });
  const prevPage = () => setParams((p) => {
    const n = new URLSearchParams(p);
    n.set('page', String(Math.max(0, page - 1)));
    return n;
  });

  const openDatePicker = (ref: React.RefObject<HTMLInputElement | null>) => {
    const el = ref.current;
    if (!el) return;
    if (typeof el.showPicker === 'function') el.showPicker();
    else el.focus();
  };

  return (
    <div className="space-y-6">
      <div className="flex items-end justify-between gap-6">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">订单管理</h1>
          <div className="text-sm text-white/50 mt-1">共 {total} 条</div>
        </div>
      </div>

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 grid md:grid-cols-6 gap-4">
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">订单号</div>
          <input value={qOrderNo} onChange={(e) => set('orderNo', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" placeholder="CC..." />
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">运单号</div>
          <input value={qTrackingNo} onChange={(e) => set('trackingNo', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" placeholder="SF..." />
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">支付状态</div>
          <select value={qStatus} onChange={(e) => set('status', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]">
            <option value="">全部</option>
            <option value="PENDING_PAY">待支付</option>
            <option value="PAID">已支付</option>
            <option value="CANCELLED">已取消</option>
          </select>
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">物流状态</div>
          <select value={qShipping} onChange={(e) => set('shippingStatus', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]">
            <option value="">全部</option>
            <option value="PENDING_SHIP">待发货</option>
            <option value="SHIPPED">运输中</option>
            <option value="DELIVERED">已签收</option>
          </select>
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">创建起始</div>
          <button
            type="button"
            onClick={() => openDatePicker(createdFromRef)}
            className="relative w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm text-left text-white/80 focus:outline-none focus:border-[#00c6ff] cursor-pointer"
            title="请选择年月日"
          >
            <span>{qCreatedFrom || '请选择年月日'}</span>
            <input
              ref={createdFromRef}
              type="date"
              value={qCreatedFrom}
              onChange={(e) => set('createdFrom', e.target.value)}
              className="absolute inset-0 opacity-0 pointer-events-none"
              tabIndex={-1}
              aria-hidden="true"
            />
          </button>
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">创建截止</div>
          <button
            type="button"
            onClick={() => openDatePicker(createdToRef)}
            className="relative w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm text-left text-white/80 focus:outline-none focus:border-[#00c6ff] cursor-pointer"
            title="请选择年月日"
          >
            <span>{qCreatedTo || '请选择年月日'}</span>
            <input
              ref={createdToRef}
              type="date"
              value={qCreatedTo}
              onChange={(e) => set('createdTo', e.target.value)}
              className="absolute inset-0 opacity-0 pointer-events-none"
              tabIndex={-1}
              aria-hidden="true"
            />
          </button>
        </div>
      </div>

      {error && <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>}

      <div className="bg-black/30 border border-white/10 rounded-2xl overflow-hidden">
        <div className="px-5 py-3 border-b border-white/10 text-sm text-white/60">
          {loading ? '加载中…' : `当前页：${page + 1}`}
        </div>
        <div className="divide-y divide-white/10">
          {rows.map((o) => (
            <div key={o.id} className="p-5 flex flex-col md:flex-row md:items-center md:justify-between gap-4 hover:bg-white/5 transition-colors">
              <div className="min-w-0">
                <div className="font-bold text-white">
                  <Link to={`/orders/${o.id}`} className="hover:underline">
                    {o.orderNo}
                  </Link>
                </div>
                <div className="text-sm text-white/60 mt-1">
                  支付：{payLabel(o.status)} ｜ 物流：{shippingLabel(o.shippingStatus)}
                  {o.trackingNo ? <span className="ml-2 font-mono text-white/50">{o.trackingNo}</span> : null}
                </div>
                <div className="text-sm text-white/60 mt-1 truncate">
                  收件人：{o.receiverName}（{o.receiverPhone}）｜ {o.receiverAddress}
                </div>
                {o.adminNote ? <div className="text-xs text-white/40 mt-2 truncate">备注：{o.adminNote}</div> : null}
              </div>
              <div className="text-right shrink-0">
                <div className="text-lg font-bold text-[#00c6ff]">
                  {o.amountCents < 0 ? '—' : `¥${Math.round(o.amountCents / 100).toLocaleString()}`}
                </div>
                <div className="text-xs text-white/40 mt-1">ID: {o.id}</div>
              </div>
            </div>
          ))}
          {rows.length === 0 && !loading && <div className="p-8 text-white/50">暂无数据。</div>}
        </div>
      </div>

      <div className="flex items-center justify-between">
        <button type="button" onClick={prevPage} disabled={page <= 0} className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold disabled:opacity-50 hover:bg-white/15">
          上一页
        </button>
        <button
          type="button"
          onClick={nextPage}
          disabled={(page + 1) * size >= total}
          className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold disabled:opacity-50 hover:bg-white/15"
        >
          下一页
        </button>
      </div>
    </div>
  );
}

