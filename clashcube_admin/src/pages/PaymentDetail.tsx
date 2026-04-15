import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { adminFetch } from '../api/client';

type PaymentEvent = {
  id: number;
  eventId: string;
  eventType: string;
  rawBody: string | null;
  createdAt: string;
};

type PaymentRow = {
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

type PaymentDetailResponse = {
  payment: PaymentRow;
  events: PaymentEvent[];
  paymentSensitiveVisible: boolean;
};

export default function PaymentDetail() {
  const { paymentId } = useParams();
  const [data, setData] = useState<PaymentDetailResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!paymentId) return;
    adminFetch<PaymentDetailResponse>(`/admin/api/payments/${paymentId}`)
      .then(setData)
      .catch((e: any) => setError(e?.message || '加载失败'));
  }, [paymentId]);

  if (error) return <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>;
  if (!data) return <div className="text-white/60">加载中…</div>;

  const p = data.payment;
  const payloadRedacted = !data.paymentSensitiveVisible;

  return (
    <div className="space-y-6">
      <div className="flex items-start justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">支付详情</h1>
          <div className="text-white/60 text-sm mt-2 font-mono">{p.paymentNo}</div>
        </div>
        <Link to="/payments" className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold hover:bg-white/15">返回支付列表</Link>
      </div>

      {payloadRedacted && (
        <div className="bg-amber-500/10 border border-amber-500/30 text-amber-100 rounded-2xl px-4 py-3 text-sm">
          当前账号无「支付敏感信息」权限：渠道交易号与事件原文已由服务端脱敏，完整内容仅财务/超级管理员可见。
        </div>
      )}

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 grid md:grid-cols-2 gap-4 text-sm">
        <div>支付ID：{p.id}</div>
        <div>订单ID：{p.orderId}</div>
        <div>用户ID：{p.userId ?? '-'}</div>
        <div>状态：{p.status}</div>
        <div>渠道：{p.channel}</div>
        <div>
          金额：{p.amountCents < 0 ? '—' : `${p.currency} ${Math.round(p.amountCents / 100).toLocaleString()}`}
        </div>
        <div>创建时间：{new Date(p.createdAt).toLocaleString()}</div>
        <div>更新时间：{new Date(p.updatedAt).toLocaleString()}</div>
        <div className="md:col-span-2">渠道交易号：{p.providerTradeNo || '-'}</div>
      </div>

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5">
        <h2 className="text-lg font-semibold mb-4">事件时间线</h2>
        <div className="space-y-3">
          {data.events.map((e) => (
            <div key={e.id} className="rounded-xl border border-white/10 p-3">
              <div className="flex items-center justify-between text-sm">
                <div className="font-semibold">{e.eventType}</div>
                <div className="text-white/50">{new Date(e.createdAt).toLocaleString()}</div>
              </div>
              <div className="text-xs text-white/40 mt-1 font-mono">eventId: {e.eventId}</div>
              {e.rawBody ? <pre className="mt-2 text-xs text-white/70 whitespace-pre-wrap break-all">{e.rawBody}</pre> : null}
            </div>
          ))}
          {data.events.length === 0 && <div className="text-sm text-white/50">暂无事件记录</div>}
        </div>
      </div>
    </div>
  );
}
