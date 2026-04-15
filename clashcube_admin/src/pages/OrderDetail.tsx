import React, { useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { adminFetch } from '../api/client';
import { useAdminMe } from '../context/AdminMeContext';

type OrderItem = {
  id: number;
  skuId: number;
  skuCode: string;
  skuName: string;
  unitPriceCents: number;
  quantity: number;
  lineAmountCents: number;
};

type ShippingEvent = {
  id: number;
  status: string;
  location: string | null;
  message: string | null;
  eventTime: string;
};

type AdminOrder = {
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

type Detail = {
  order: AdminOrder;
  items: OrderItem[];
  shippingEvents: ShippingEvent[];
};

function shippingLabel(s: string) {
  const m: Record<string, string> = { NONE: '未发货', PENDING_SHIP: '待发货', SHIPPED: '运输中', DELIVERED: '已签收' };
  return m[s] || s;
}

function payLabel(s: string) {
  const m: Record<string, string> = { PENDING_PAY: '待支付', PAID: '已支付', CANCELLED: '已取消' };
  return m[s] || s;
}

function ts(iso: string | null) {
  if (!iso) return '-';
  try {
    return new Date(iso).toLocaleString();
  } catch {
    return iso;
  }
}

export default function OrderDetail() {
  const { can } = useAdminMe();
  const canOrderWrite = can('ORDER_WRITE');
  const { id } = useParams();
  const orderId = useMemo(() => (id ? Number(id) : null), [id]);

  const [data, setData] = useState<Detail | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const [note, setNote] = useState('');
  const [savingNote, setSavingNote] = useState(false);

  const [shipCarrier, setShipCarrier] = useState('顺丰速运');
  const [shipTracking, setShipTracking] = useState('');
  const [shipping, setShipping] = useState(false);
  const [templating, setTemplating] = useState(false);

  const load = () => {
    if (!orderId) return;
    setLoading(true);
    setError(null);
    adminFetch<Detail>(`/admin/api/orders/${orderId}`)
      .then((d) => {
        setData(d);
        setNote(d.order.adminNote || '');
      })
      .catch((e: any) => setError(e?.message || '加载失败'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [orderId]);

  const saveNote = async () => {
    if (!orderId) return;
    setSavingNote(true);
    setError(null);
    try {
      const d = await adminFetch<Detail>(`/admin/api/orders/${orderId}/note`, {
        method: 'PATCH',
        body: JSON.stringify({ note: note.trim() ? note.trim() : null }),
      });
      setData(d);
      setNote(d.order.adminNote || '');
    } catch (e: any) {
      setError(e?.message || '保存失败');
    } finally {
      setSavingNote(false);
    }
  };

  const ship = async () => {
    if (!orderId) return;
    if (!shipTracking.trim()) {
      setError('请输入运单号。');
      return;
    }
    setShipping(true);
    setError(null);
    try {
      const d = await adminFetch<Detail>(`/admin/api/orders/${orderId}/ship`, {
        method: 'POST',
        body: JSON.stringify({ carrier: shipCarrier, trackingNo: shipTracking }),
      });
      setData(d);
    } catch (e: any) {
      setError(e?.message || '发货失败');
    } finally {
      setShipping(false);
    }
  };

  const applyTemplate = async () => {
    if (!orderId) return;
    setTemplating(true);
    setError(null);
    try {
      const d = await adminFetch<Detail>(`/admin/api/orders/${orderId}/shipping-template`, {
        method: 'POST',
      });
      setData(d);
    } catch (e: any) {
      setError(e?.message || '写入模板失败');
    } finally {
      setTemplating(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-end justify-between gap-6">
        <div>
          <div className="text-sm text-white/60">
            <Link to="/orders" className="hover:underline">订单</Link> / 详情
          </div>
          <h1 className="text-3xl font-bold tracking-tight">{data?.order.orderNo || (loading ? '加载中…' : '订单详情')}</h1>
        </div>
        {data && (
          <div className="text-right">
            <div className="text-sm text-white/60">支付：{payLabel(data.order.status)}</div>
            <div className="text-sm text-white/60">物流：{shippingLabel(data.order.shippingStatus)}</div>
          </div>
        )}
      </div>

      {error && <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>}

      {data && (
        <div className="grid lg:grid-cols-[1fr,380px] gap-6">
          <div className="space-y-6">
            <div className="bg-black/30 border border-white/10 rounded-2xl p-6">
              <div className="flex items-center justify-between">
                <div className="font-bold text-lg">商品明细</div>
                <div className="text-lg font-bold text-[#00c6ff]">
                  {data.order.amountCents < 0 ? '—' : `¥${Math.round(data.order.amountCents / 100).toLocaleString()}`}
                </div>
              </div>
              <div className="divide-y divide-white/10 mt-4">
                {data.items.map((it) => (
                  <div key={it.id} className="py-4 flex items-center justify-between gap-4">
                    <div className="min-w-0">
                      <div className="font-semibold">{it.skuName}</div>
                      <div className="text-xs text-white/50 font-mono">{it.skuCode}</div>
                      <div className="text-xs text-white/50 mt-1">单价 ¥{Math.round(it.unitPriceCents / 100).toLocaleString()} × {it.quantity}</div>
                    </div>
                    <div className="font-bold">¥{Math.round(it.lineAmountCents / 100).toLocaleString()}</div>
                  </div>
                ))}
              </div>
            </div>

            <div className="bg-black/30 border border-white/10 rounded-2xl p-6">
              <div className="font-bold text-lg mb-4">物流节点</div>
              {data.shippingEvents.length === 0 ? (
                <div className="text-white/50 text-sm">暂无物流节点。</div>
              ) : (
                <ol className="space-y-3">
                  {data.shippingEvents.map((e) => (
                    <li key={e.id} className="flex gap-3">
                      <div className="mt-1 w-2 h-2 rounded-full bg-[#00c6ff] shrink-0" />
                      <div className="min-w-0">
                        <div className="text-sm font-semibold">{e.status}</div>
                        <div className="text-xs text-white/50">{ts(e.eventTime)}</div>
                        {(e.location || e.message) && (
                          <div className="text-sm text-white/70 mt-1">
                            {e.location ? <span className="mr-2">{e.location}</span> : null}
                            {e.message ? <span>{e.message}</span> : null}
                          </div>
                        )}
                      </div>
                    </li>
                  ))}
                </ol>
              )}
            </div>
          </div>

          <div className="space-y-6">
            <div className="bg-black/30 border border-white/10 rounded-2xl p-6 space-y-3">
              <div className="font-bold text-lg">收件信息</div>
              <div className="text-sm text-white/70">收件人：{data.order.receiverName}（{data.order.receiverPhone}）</div>
              <div className="text-sm text-white/70">地址：{data.order.receiverAddress}</div>
              <div className="text-xs text-white/40">创建：{ts(data.order.createdAt)} ｜ 更新：{ts(data.order.updatedAt)}</div>
            </div>

            {canOrderWrite ? (
              <div className="bg-black/30 border border-white/10 rounded-2xl p-6 space-y-4">
                <div className="font-bold text-lg">发货</div>
                <div className="text-sm text-white/60">
                  当前：{shippingLabel(data.order.shippingStatus)} {data.order.trackingNo ? <span className="font-mono ml-2">{data.order.trackingNo}</span> : null}
                </div>
                <div className="space-y-3">
                  <div>
                    <div className="text-xs font-semibold text-white/60 mb-2">承运商</div>
                    <input value={shipCarrier} onChange={(e) => setShipCarrier(e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" />
                  </div>
                  <div>
                    <div className="text-xs font-semibold text-white/60 mb-2">运单号</div>
                    <input value={shipTracking} onChange={(e) => setShipTracking(e.target.value)} className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff]" placeholder="SF123..." />
                  </div>
                  <button
                    type="button"
                    onClick={ship}
                    disabled={shipping}
                    className="w-full py-3 rounded-full bg-[#00c6ff] text-black font-bold hover:bg-[#00b0e6] transition-colors disabled:opacity-60"
                  >
                    {shipping ? '提交中…' : '确认发货'}
                  </button>
                  <div className="text-xs text-white/40">仅支持已支付且待发货的订单。</div>
                  <button
                    type="button"
                    onClick={applyTemplate}
                    disabled={templating}
                    className="w-full py-2 rounded-xl bg-white/10 border border-white/10 text-sm font-semibold hover:bg-white/15 disabled:opacity-60"
                  >
                    {templating ? '写入中…' : '一键写入模拟物流轨迹'}
                  </button>
                </div>
              </div>
            ) : (
              <div className="bg-black/30 border border-white/10 rounded-2xl p-6 space-y-2">
                <div className="font-bold text-lg">物流</div>
                <div className="text-sm text-white/60">
                  当前：{shippingLabel(data.order.shippingStatus)}
                  {data.order.trackingNo ? <span className="font-mono ml-2">{data.order.trackingNo}</span> : null}
                </div>
                <p className="text-xs text-white/40">当前账号无订单写权限，仅可查看。</p>
              </div>
            )}

            <div className="bg-black/30 border border-white/10 rounded-2xl p-6 space-y-3">
              <div className="font-bold text-lg">运营备注</div>
              {canOrderWrite ? (
                <>
                  <textarea
                    value={note}
                    onChange={(e) => setNote(e.target.value)}
                    rows={4}
                    className="w-full bg-black border border-white/10 rounded-xl px-3 py-2 text-sm focus:outline-none focus:border-[#00c6ff] resize-none"
                    placeholder="内部备注（最多 512 字）"
                  />
                  <button
                    type="button"
                    onClick={saveNote}
                    disabled={savingNote}
                    className="w-full py-3 rounded-full bg-white/10 border border-white/10 text-white font-bold hover:bg-white/15 transition-colors disabled:opacity-60"
                  >
                    {savingNote ? '保存中…' : '保存备注'}
                  </button>
                </>
              ) : (
                <div className="text-sm text-white/70 whitespace-pre-wrap">{data.order.adminNote?.trim() ? data.order.adminNote : '（无备注）'}</div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

