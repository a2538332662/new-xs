import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { adminFetch } from '../api/client';

type UserRow = {
  id: number;
  email: string;
  createdAt: string;
  updatedAt: string;
};

type UserDetailDto = {
  user: UserRow;
  orderCount: number;
  paidOrderCount: number;
  totalPaidCents: number | null;
  paymentCount: number | null;
  paidPaymentCount: number | null;
  lastOrderAt: string | null;
  lastPaymentAt: string | null;
  userPiiVisible: boolean;
};

function dashMoney(v: number | null | undefined) {
  if (v == null) return '—（已脱敏）';
  return `¥${Math.round(v / 100).toLocaleString()}`;
}

function dashCount(v: number | null | undefined) {
  if (v == null) return '—';
  return String(v);
}

export default function UserDetail() {
  const { userId } = useParams();
  const [data, setData] = useState<UserDetailDto | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!userId) return;
    adminFetch<UserDetailDto>(`/admin/api/users/${userId}`)
      .then(setData)
      .catch((e: any) => setError(e?.message || '加载失败'));
  }, [userId]);

  if (error) return <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>;
  if (!data) return <div className="text-white/60">加载中…</div>;

  const u = data.user;
  const payloadRedacted = !data.userPiiVisible;

  return (
    <div className="space-y-6">
      <div className="flex items-start justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">用户详情</h1>
          <div className="text-white/60 text-sm mt-2">{u.email}</div>
        </div>
        <Link to="/users" className="px-4 py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold hover:bg-white/15">返回用户列表</Link>
      </div>

      {payloadRedacted && (
        <div className="bg-amber-500/10 border border-amber-500/30 text-amber-100 rounded-2xl px-4 py-3 text-sm">
          当前账号无「用户隐私/资金」权限：邮箱与支付汇总、最近支付时间等已由服务端脱敏；订单笔数仍可辅助排查。
        </div>
      )}

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 grid md:grid-cols-2 gap-4 text-sm">
        <div>用户ID：{u.id}</div>
        <div>注册时间：{new Date(u.createdAt).toLocaleString()}</div>
        <div>订单总数：{data.orderCount}</div>
        <div>已支付订单：{data.paidOrderCount}</div>
        <div>支付单总数：{dashCount(data.paymentCount)}</div>
        <div>支付成功笔数：{dashCount(data.paidPaymentCount)}</div>
        <div>累计支付金额（订单维度）：{dashMoney(data.totalPaidCents)}</div>
        <div>最近下单时间：{data.lastOrderAt ? new Date(data.lastOrderAt).toLocaleString() : '-'}</div>
        <div>最近支付时间：{data.lastPaymentAt ? new Date(data.lastPaymentAt).toLocaleString() : payloadRedacted ? '—（已脱敏）' : '-'}</div>
      </div>
    </div>
  );
}
