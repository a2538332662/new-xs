import React, { useEffect, useState } from 'react';
import { adminFetch } from '../api/client';

type Metrics = {
  orders24h: number;
  paidPayments24h: number;
  auditEvents24h: number;
  failureEvents24h: number;
  revenueCents24h: number;
};

export default function OpsMetrics() {
  const [data, setData] = useState<Metrics | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    adminFetch<Metrics>('/admin/api/ops/metrics')
      .then(setData)
      .catch((e: any) => setError(e?.message || '加载失败'));
  }, []);

  return (
    <div className="space-y-6">
      <h1 className="text-3xl font-bold tracking-tight">运维指标（24h）</h1>
      {error && <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>}
      {data && (
        <div className="grid md:grid-cols-2 xl:grid-cols-3 gap-4">
          <Card title="新增订单" value={data.orders24h} />
          <Card title="支付成功数" value={data.paidPayments24h} />
          <Card title="后台操作数" value={data.auditEvents24h} />
          <Card title="失败事件数" value={data.failureEvents24h} />
          <Card title="支付收入" value={`¥${Math.round(data.revenueCents24h / 100).toLocaleString()}`} />
        </div>
      )}
    </div>
  );
}

function Card({ title, value }: { title: string; value: number | string }) {
  return (
    <div className="bg-black/30 border border-white/10 rounded-2xl p-5">
      <div className="text-xs text-white/60 mb-2">{title}</div>
      <div className="text-2xl font-bold text-[#00c6ff]">{value}</div>
    </div>
  );
}
