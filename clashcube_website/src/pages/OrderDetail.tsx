import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { motion } from 'motion/react';
import { apiFetch } from '../api/client';

type OrderItem = {
  id: number;
  skuId: number;
  skuCode: string;
  skuName: string;
  unitPriceCents: number;
  quantity: number;
  lineAmountCents: number;
};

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
  shippedAt: string | null;
  deliveredAt: string | null;
  items?: OrderItem[];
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

function formatTs(iso: string | null): string {
  if (!iso) return '';
  try {
    const d = new Date(iso);
    return d.toLocaleString();
  } catch {
    return iso;
  }
}

export default function OrderDetail() {
  const { id } = useParams();
  const orderId = id ? Number(id) : null;
  const [order, setOrder] = useState<Order | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [cancelling, setCancelling] = useState(false);
  const [confirming, setConfirming] = useState(false);

  const load = () => {
    if (!orderId) return;
    setError(null);
    apiFetch<Order>(`/api/orders/${orderId}`)
      .then(setOrder)
      .catch((e: any) => setError(e?.message || '加载失败'));
  };

  useEffect(() => {
    load();
  }, [orderId]);

  const cancel = async () => {
    if (!orderId || !order || order.status !== 'PENDING_PAY') return;
    if (!window.confirm('确定取消该待支付订单？')) return;
    setCancelling(true);
    setError(null);
    try {
      const updated = await apiFetch<Order>(`/api/orders/${orderId}/cancel`, { method: 'POST' });
      setOrder(updated);
    } catch (e: any) {
      setError(e?.message || '取消失败');
    } finally {
      setCancelling(false);
    }
  };

  const confirmDelivery = async () => {
    if (!orderId || !order || order.shippingStatus !== 'SHIPPED') return;
    if (!window.confirm('确认已收到商品？')) return;
    setConfirming(true);
    setError(null);
    try {
      const updated = await apiFetch<Order>(`/api/orders/${orderId}/confirm-delivery`, { method: 'POST' });
      setOrder(updated);
    } catch (e: any) {
      setError(e?.message || '确认失败');
    } finally {
      setConfirming(false);
    }
  };

  return (
    <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="min-h-screen bg-black text-white pt-32 px-6 pb-24">
      <div className="max-w-2xl mx-auto">
        <div className="flex items-end justify-between gap-6 mb-10">
          <h1 className="text-4xl font-bold tracking-tighter">订单详情。</h1>
          <Link to="/orders" className="text-sm font-semibold text-[#00c6ff] hover:underline">返回列表</Link>
        </div>

        {error && (
          <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-5 py-4 text-sm mb-6">
            {error}
          </div>
        )}

        {order && (
          <div className="space-y-6">
            <div className="bg-[#111] border border-white/10 rounded-3xl p-8 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div className="font-bold text-xl">{order.orderNo}</div>
                <div className="text-[#00c6ff] font-bold">{payLabel(order.status)}</div>
              </div>
              <div className="text-[#b3b3b3]">金额：¥{Math.round(order.amountCents / 100).toLocaleString()}</div>
              <div className="border-t border-white/10 pt-4 space-y-2">
                <div className="text-sm font-semibold text-white">物流</div>
                <div className="text-[#b3b3b3]">状态：{shippingLabel(order.shippingStatus)}</div>
                {(order.carrier || order.trackingNo) && (
                  <div className="text-[#b3b3b3]">
                    {order.carrier && <span>{order.carrier} </span>}
                    {order.trackingNo && <span className="font-mono">{order.trackingNo}</span>}
                  </div>
                )}
                {order.shippedAt && (
                  <div className="text-sm text-[#888]">发货时间：{formatTs(order.shippedAt)}</div>
                )}
                {order.deliveredAt && (
                  <div className="text-sm text-[#888]">签收时间：{formatTs(order.deliveredAt)}</div>
                )}
              </div>
              <div className="text-[#b3b3b3]">收件人：{order.receiverName}（{order.receiverPhone}）</div>
              <div className="text-[#b3b3b3]">地址：{order.receiverAddress}</div>
              {order.status === 'PENDING_PAY' && (
                <div className="mt-2 flex flex-wrap gap-2">
                  <Link
                    to={`/payment?orderId=${order.id}`}
                    className="px-5 py-2.5 rounded-xl bg-[#00c6ff] text-black text-sm font-bold hover:bg-[#00b0e6]"
                  >
                    去支付
                  </Link>
                  <button
                    type="button"
                    onClick={cancel}
                    disabled={cancelling}
                    className="px-5 py-2.5 rounded-xl border border-white/20 text-sm font-semibold text-white/90 hover:bg-white/5 disabled:opacity-50"
                  >
                    {cancelling ? '取消中…' : '取消订单'}
                  </button>
                </div>
              )}
              {order.status === 'PAID' && order.shippingStatus === 'SHIPPED' && (
                <button
                  type="button"
                  onClick={confirmDelivery}
                  disabled={confirming}
                  className="mt-2 px-5 py-2.5 rounded-xl bg-[#00c6ff] text-black text-sm font-bold hover:bg-[#00b0e6] disabled:opacity-50"
                >
                  {confirming ? '提交中…' : '确认收货'}
                </button>
              )}
            </div>

            {order.items && order.items.length > 0 && (
              <div className="bg-[#111] border border-white/10 rounded-3xl p-8">
                <h2 className="text-lg font-bold mb-4">商品明细</h2>
                <ul className="divide-y divide-white/10">
                  {order.items.map((line) => (
                    <li key={line.id} className="py-4 first:pt-0 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
                      <div>
                        <div className="font-semibold">{line.skuName}</div>
                        <div className="text-sm text-[#888]">{line.skuCode} × {line.quantity}</div>
                      </div>
                      <div className="text-[#b3b3b3] sm:text-right">
                        ¥{Math.round(line.unitPriceCents / 100).toLocaleString()} / 件
                        <span className="text-white font-semibold ml-3">
                          小计 ¥{Math.round(line.lineAmountCents / 100).toLocaleString()}
                        </span>
                      </div>
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </div>
        )}
      </div>
    </motion.div>
  );
}
