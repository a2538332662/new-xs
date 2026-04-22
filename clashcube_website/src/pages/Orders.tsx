import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { motion } from 'motion/react';
import { apiFetch } from '../api/client';
import DelayedLoginLink from '../components/DelayedLoginLink';

type Order = {
  id: number;
  orderNo: string;
  status: string;
  amountCents: number;
  currency: string;
  receiverName: string;
  receiverPhone: string;
  receiverAddress: string;
  shippingStatus: string;
  carrier: string | null;
  trackingNo: string | null;
};

function payLabel(s: string): string {
  const m: Record<string, string> = {
    PENDING_PAY: '待支付',
    PAID: '已支付',
    CANCELLED: '已取消',
  };
  return m[s] || s;
}

function shippingLabel(s: string): string {
  const m: Record<string, string> = {
    NONE: '未发货',
    PENDING_SHIP: '待发货',
    SHIPPED: '运输中',
    DELIVERED: '已签收',
  };
  return m[s] || s;
}

export default function Orders() {
  const [orders, setOrders] = useState<Order[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    apiFetch<Order[]>('/api/me/orders')
      .then(setOrders)
      .catch((e: any) => {
        const msg = e?.message || '加载失败';
        if (msg.includes('登录')) {
          setError('当前暂未登录，请登录');
          return;
        }
        setError(msg);
      });
  }, []);

  return (
    <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="min-h-screen bg-black text-white pt-32 px-6 pb-24">
      <div className="max-w-4xl mx-auto">
        <div className="flex items-end justify-between gap-6 mb-10">
          <h1 className="text-4xl font-bold tracking-tighter">我的订单。</h1>
          <Link to="/purchase" className="text-sm font-semibold text-[#00c6ff] hover:underline">继续购物</Link>
        </div>

        {error && (
          <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-5 py-4 text-sm mb-6 flex items-center justify-between gap-4">
            <span>{error}</span>
            {error.includes('当前暂未登录') && (
              <DelayedLoginLink
                to="/login?redirect=%2Forders"
                className="shrink-0 px-3 py-1.5 rounded-lg bg-[#00c6ff] text-black font-semibold hover:bg-[#00b0e6] transition-colors"
                loadingClassName="shrink-0 px-3 py-1.5 rounded-lg bg-[#00a8d9] text-black font-semibold transition-colors opacity-90 cursor-not-allowed"
              >
                去登录
              </DelayedLoginLink>
            )}
          </div>
        )}

        <div className="space-y-4">
          {orders.map((o) => (
            <div key={o.id} className="bg-[#111] border border-white/10 rounded-2xl p-6 flex flex-col md:flex-row md:items-center md:justify-between gap-4">
              <div>
                <div className="font-bold text-lg">订单 {o.orderNo}</div>
                <div className="text-sm text-[#b3b3b3] mt-1">支付：{payLabel(o.status)}</div>
                <div className="text-sm text-[#b3b3b3] mt-1">物流：{shippingLabel(o.shippingStatus)}</div>
                {(o.trackingNo || o.carrier) && (
                  <div className="text-sm text-[#888] mt-1">
                    {o.carrier && <span>{o.carrier} </span>}
                    {o.trackingNo && <span className="font-mono">{o.trackingNo}</span>}
                  </div>
                )}
                <div className="text-sm text-[#b3b3b3] mt-1">收件人：{o.receiverName}（{o.receiverPhone}）</div>
                <div className="text-sm text-[#b3b3b3] mt-1">地址：{o.receiverAddress}</div>
              </div>
              <div className="flex items-center justify-between md:flex-col md:items-end gap-3">
                <div className="text-2xl font-bold text-[#00c6ff]">¥{Math.round(o.amountCents / 100).toLocaleString()}</div>
                <div className="flex items-center gap-2">
                  {o.status === 'PENDING_PAY' && (
                    <Link to={`/payment?orderId=${o.id}`} className="px-4 py-2 rounded-full bg-[#00c6ff] text-black font-bold hover:bg-[#00b0e6] transition-colors text-sm">
                      去支付
                    </Link>
                  )}
                  <Link to={`/order/${o.id}`} className="px-5 py-2 rounded-full bg-white text-black font-bold hover:bg-gray-200 transition-colors text-sm">
                    查看
                  </Link>
                </div>
              </div>
            </div>
          ))}

          {orders.length === 0 && !error && (
            <div className="text-[#b3b3b3] bg-[#111] border border-white/10 rounded-2xl p-8">
              暂无订单。
            </div>
          )}
        </div>
      </div>
    </motion.div>
  );
}
