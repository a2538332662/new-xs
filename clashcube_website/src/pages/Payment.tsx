import React, { useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { motion } from 'motion/react';
import { CheckCircle2, CreditCard } from 'lucide-react';
import { useCart } from '../CartContext';
import { apiFetch } from '../api/client';

type OrderSnapshot = {
  amountCents: number;
  status: string;
};

export default function Payment() {
  const { total, clearCart } = useCart();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const orderId = useMemo(() => {
    const raw = searchParams.get('orderId');
    return raw ? Number(raw) : null;
  }, [searchParams]);

  const [method, setMethod] = useState('alipay');
  const [isProcessing, setIsProcessing] = useState(false);
  const [isSuccess, setIsSuccess] = useState(false);
  const [paymentId, setPaymentId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [orderSnapshot, setOrderSnapshot] = useState<OrderSnapshot | null>(null);
  const didSucceedRef = useRef(false);
  const pollTimerRef = useRef<number | null>(null);
  const navTimerRef = useRef<number | null>(null);

  useEffect(() => {
    if (!orderId || Number.isNaN(orderId)) return;
    apiFetch<OrderSnapshot>(`/api/orders/${orderId}`)
      .then(setOrderSnapshot)
      .catch(() => setOrderSnapshot(null));
  }, [orderId]);

  useEffect(() => {
    if (!orderId || Number.isNaN(orderId)) return;
    let cancelled = false;

    (async () => {
      setError(null);
      setPaymentId(null);
      const resp = await apiFetch<{
        paymentId: number;
        paymentNo: string;
        status: string;
        amountCents: number;
        currency: string;
      }>('/api/payments', {
        method: 'POST',
        body: JSON.stringify({
          orderId,
          channel: method,
        }),
      });
      if (!cancelled) setPaymentId(resp.paymentId);
    })().catch((e: any) => {
      if (!cancelled) setError(e?.message || '创建支付失败');
    });

    return () => {
      cancelled = true;
    };
  }, [orderId, method]);

  useEffect(() => {
    if (!orderId) return;
    let stopped = false;

    const poll = async () => {
      try {
        const order = await apiFetch<{ status: string }>(`/api/orders/${orderId}`);
        if (order.status === 'PAID') {
          if (!didSucceedRef.current) {
            didSucceedRef.current = true;
            setIsSuccess(true);
            clearCart();
          }
          // StrictMode can cleanup effects immediately in dev, so ensure we (re)schedule navigation
          // whenever we observe PAID and there's no pending nav timer.
          if (navTimerRef.current == null) {
            navTimerRef.current = window.setTimeout(() => navigate('/'), 3000);
          }
          stopped = true;
          return;
        }
      } catch {
        // ignore polling errors
      }
      if (!stopped) pollTimerRef.current = window.setTimeout(poll, 1200);
    };

    poll();
    return () => {
      stopped = true;
      if (pollTimerRef.current != null) {
        window.clearTimeout(pollTimerRef.current);
        pollTimerRef.current = null;
      }
      if (navTimerRef.current != null) {
        window.clearTimeout(navTimerRef.current);
        navTimerRef.current = null;
      }
    };
  }, [orderId, navigate, clearCart]);

  const displayYuan = orderSnapshot != null ? Math.round(orderSnapshot.amountCents / 100) : total;

  const handleMockPaySuccess = async () => {
    if (!paymentId) return;
    setIsProcessing(true);
    setError(null);
    try {
      await apiFetch('/api/payments/webhook/mock', {
        method: 'POST',
        body: JSON.stringify({
          paymentId,
          eventId: `evt_${Date.now()}`,
          providerTradeNo: `trade_${Date.now()}`,
        }),
      });
    } catch (e: any) {
      setError(e?.message || '模拟支付失败');
    } finally {
      setIsProcessing(false);
    }
  };

  if (isSuccess) {
    return (
      <motion.div initial={{ opacity: 0, scale: 0.9 }} animate={{ opacity: 1, scale: 1 }} className="min-h-screen bg-[#000] text-white flex flex-col items-center justify-center px-6">
        <div className="w-24 h-24 rounded-full bg-green-500/20 flex items-center justify-center mb-8">
          <CheckCircle2 size={48} className="text-green-500" />
        </div>
        <h1 className="text-4xl font-bold tracking-tighter mb-4">支付成功</h1>
        <p className="text-[#b3b3b3] text-lg mb-8">您的订单已确认，我们将尽快为您发货。</p>
        <p className="text-sm text-[#555]">即将返回首页...</p>
      </motion.div>
    );
  }

  return (
    <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="min-h-screen bg-[#000] text-white pt-32 px-6 pb-24">
      <div className="max-w-xl mx-auto">
        <h1 className="text-4xl font-bold tracking-tighter mb-12 text-center">选择支付方式。</h1>

        <div className="bg-[#111] p-8 rounded-3xl border border-white/10 mb-8">
          <div className="text-center mb-8">
            <div className="text-[#b3b3b3] text-sm font-semibold mb-2">支付金额</div>
            <div className="text-5xl font-bold text-[#00c6ff]">¥{displayYuan.toLocaleString()}</div>
            {orderId && (
              <div className="text-xs text-[#555] mt-3">订单号：{orderId}</div>
            )}
          </div>

          <div className="space-y-4">
            <button type="button" onClick={() => setMethod('alipay')} className={`w-full flex items-center justify-between p-4 rounded-2xl border-2 transition-all ${method === 'alipay' ? 'border-[#00c6ff] bg-[#00c6ff]/10' : 'border-white/10 bg-[#000] hover:border-white/30'}`}>
              <div className="flex items-center gap-4">
                <div className="w-10 h-10 rounded-full bg-[#1677FF] flex items-center justify-center text-white font-bold">支</div>
                <span className="font-bold text-lg">支付宝</span>
              </div>
              {method === 'alipay' && <CheckCircle2 className="text-[#00c6ff]" />}
            </button>

            <button type="button" onClick={() => setMethod('wechat')} className={`w-full flex items-center justify-between p-4 rounded-2xl border-2 transition-all ${method === 'wechat' ? 'border-[#00c6ff] bg-[#00c6ff]/10' : 'border-white/10 bg-[#000] hover:border-white/30'}`}>
              <div className="flex items-center gap-4">
                <div className="w-10 h-10 rounded-full bg-[#09B83E] flex items-center justify-center text-white font-bold">微</div>
                <span className="font-bold text-lg">微信支付</span>
              </div>
              {method === 'wechat' && <CheckCircle2 className="text-[#00c6ff]" />}
            </button>

            <button type="button" onClick={() => setMethod('card')} className={`w-full flex items-center justify-between p-4 rounded-2xl border-2 transition-all ${method === 'card' ? 'border-[#00c6ff] bg-[#00c6ff]/10' : 'border-white/10 bg-[#000] hover:border-white/30'}`}>
              <div className="flex items-center gap-4">
                <div className="w-10 h-10 rounded-full bg-[#333] flex items-center justify-center text-white"><CreditCard size={20} /></div>
                <span className="font-bold text-lg">信用卡 / 借记卡</span>
              </div>
              {method === 'card' && <CheckCircle2 className="text-[#00c6ff]" />}
            </button>
          </div>
        </div>

        {error && (
          <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-5 py-4 text-sm mb-6">
            {error}
          </div>
        )}

        <button type="button" onClick={handleMockPaySuccess} disabled={isProcessing || !paymentId || !orderId} className="w-full py-4 rounded-full bg-[#00c6ff] text-black font-bold text-lg hover:bg-[#00b0e6] transition-colors flex items-center justify-center gap-2 shadow-[0_0_20px_rgba(0,198,255,0.3)] disabled:opacity-50 disabled:cursor-not-allowed">
          {isProcessing ? (
            <div className="w-6 h-6 border-2 border-black border-t-transparent rounded-full animate-spin"></div>
          ) : (
            paymentId ? `模拟支付成功 ¥${displayYuan.toLocaleString()}` : '创建支付中...'
          )}
        </button>
      </div>
    </motion.div>
  );
}
