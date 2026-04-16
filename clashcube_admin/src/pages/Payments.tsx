import React, { useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { adminFetch } from '../api/client';
import { useAdminMe } from '../context/AdminMeContext';

type Payment = {
  id: number;
  userId: number | null;
  orderId: number;
  paymentNo: string;
  channel: string;
  status: string;
  amountCents: number;
  currency: string;
  providerTradeNo: string | null;
  createdAt: string;
  updatedAt: string;
};

type Paged<T> = { items: T[]; total: number; page: number; size: number };

export default function Payments() {
  const { can } = useAdminMe();
  const [params, setParams] = useSearchParams();
  const [rows, setRows] = useState<Payment[]>([]);
  const [total, setTotal] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const createdFromRef = useRef<HTMLInputElement>(null);
  const createdToRef = useRef<HTMLInputElement>(null);

  const page = Number(params.get('page') || '0') || 0;
  const size = Number(params.get('size') || '20') || 20;
  const qPaymentNo = params.get('paymentNo') || '';
  const qStatus = params.get('status') || '';
  const qChannel = params.get('channel') || '';
  const qOrderId = params.get('orderId') || '';
  const qCreatedFrom = params.get('createdFrom') || '';
  const qCreatedTo = params.get('createdTo') || '';

  useEffect(() => {
    const q = new URLSearchParams();
    q.set('page', String(page));
    q.set('size', String(size));
    if (qPaymentNo) q.set('paymentNo', qPaymentNo);
    if (qStatus) q.set('status', qStatus);
    if (qChannel) q.set('channel', qChannel);
    if (qOrderId) q.set('orderId', qOrderId);
    if (qCreatedFrom) q.set('createdFrom', qCreatedFrom);
    if (qCreatedTo) q.set('createdTo', qCreatedTo);
    setLoading(true);
    adminFetch<Paged<Payment>>(`/admin/api/payments?${q.toString()}`)
      .then((r) => {
        setRows(r.items);
        setTotal(r.total);
      })
      .catch((e: any) => setError(e?.message || '加载失败'))
      .finally(() => setLoading(false));
  }, [page, size, qPaymentNo, qStatus, qChannel, qOrderId, qCreatedFrom, qCreatedTo]);

  const set = (k: string, v: string) => {
    const next = new URLSearchParams(params);
    if (!v) next.delete(k);
    else next.set(k, v);
    next.set('page', '0');
    setParams(next);
  };

  const openDatePicker = (ref: React.RefObject<HTMLInputElement | null>) => {
    const el = ref.current;
    if (!el) return;
    if (typeof el.showPicker === 'function') el.showPicker();
    else el.focus();
  };

  return (
    <div className="space-y-6">
      <h1 className="text-3xl font-bold tracking-tight">支付管理</h1>
      {!can('PAYMENT_SENSITIVE_READ') && (
        <p className="text-sm text-amber-200/80 bg-amber-500/10 border border-amber-500/25 rounded-xl px-4 py-2">
          列表中的渠道交易号为脱敏展示；完整信息见有权限账号或支付详情页说明。
        </p>
      )}
      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 grid md:grid-cols-6 gap-4">
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">支付单号</div>
          <input value={qPaymentNo} onChange={(e) => set('paymentNo', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">订单ID</div>
          <input value={qOrderId} onChange={(e) => set('orderId', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">状态</div>
          <select value={qStatus} onChange={(e) => set('status', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]">
            <option value="">全部</option>
            <option value="CREATED">CREATED</option>
            <option value="PAID">PAID</option>
          </select>
        </div>
        <div>
          <div className="text-xs font-semibold text-white/60 mb-2">渠道</div>
          <select value={qChannel} onChange={(e) => set('channel', e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]">
            <option value="">全部</option>
            <option value="alipay">alipay</option>
            <option value="wechat">wechat</option>
            <option value="card">card</option>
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
        <div className="px-4 py-3 text-xs text-white/50 border-b border-white/10">{loading ? '加载中…' : `共 ${total} 条`}</div>
        <div className="divide-y divide-white/10">
          {rows.map((p) => (
            <div key={p.id} className="p-4 flex items-center justify-between gap-4">
              <div className="min-w-0">
                <div className="font-semibold">
                  <Link className="hover:underline" to={`/payments/${p.id}`}>{p.paymentNo}</Link>
                </div>
                <div className="text-xs text-white/50">orderId: {p.orderId} | channel: {p.channel} | status: {p.status}</div>
                {p.providerTradeNo ? <div className="text-xs text-white/50 font-mono">{p.providerTradeNo}</div> : null}
              </div>
              <div className="text-right text-[#00c6ff] font-bold">
                {p.amountCents < 0 ? '—' : `¥${Math.round(p.amountCents / 100).toLocaleString()}`}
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

