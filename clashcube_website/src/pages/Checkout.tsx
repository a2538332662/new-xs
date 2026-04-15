import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { motion } from 'motion/react';
import { ArrowRight, MapPin } from 'lucide-react';
import { useCart } from '../CartContext';
import { apiFetch } from '../api/client';
import { getAuthToken } from '../api/client';
import AddressPickerModal from '../components/AddressPickerModal';

function normalizePhone(raw: string): string {
  return raw.replace(/\D/g, '').slice(0, 11);
}

function isChinaMobile(phone: string): boolean {
  return /^1[3-9]\d{9}$/.test(phone);
}

export default function Checkout() {
  const { items, total } = useCart();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: '', phone: '', address: '' });
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [showPicker, setShowPicker] = useState(false);

  const phoneNormalized = useMemo(() => normalizePhone(form.phone), [form.phone]);
  const phoneOk = phoneNormalized.length === 0 ? true : isChinaMobile(phoneNormalized);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!getAuthToken()) {
      navigate(`/login?redirect=${encodeURIComponent('/checkout')}`);
      return;
    }

    if (items.length === 0) {
      setError('购物袋为空，请先添加商品。');
      return;
    }

    const missing = items.filter((i) => !i.skuId);
    if (missing.length > 0) {
      setError('部分商品未同步规格，请打开购物袋完成同步后重试。');
      return;
    }

    const phone = normalizePhone(form.phone);
    if (!isChinaMobile(phone)) {
      setError('请输入有效的 11 位手机号码。');
      return;
    }
    if (!form.address.trim()) {
      setError('请填写或在地图中选择详细地址。');
      return;
    }

    const lines = items.map((i) => ({ skuId: i.skuId!, quantity: i.quantity }));

    setIsSubmitting(true);
    try {
      const resp = await apiFetch<{
        orderId: number;
        orderNo: string;
        status: string;
        amountCents: number;
        currency: string;
      }>('/api/orders', {
        method: 'POST',
        body: JSON.stringify({
          receiverName: form.name,
          receiverPhone: phone,
          receiverAddress: form.address,
          lines,
        }),
      });
      navigate(`/payment?orderId=${resp.orderId}`);
    } catch (e: any) {
      setError(e?.message || '提交失败');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="min-h-screen bg-black text-white pt-32 px-6 pb-24">
      <div className="max-w-2xl mx-auto">
        <h1 className="text-4xl font-bold tracking-tighter mb-12">配送信息。</h1>

        <form onSubmit={handleSubmit} className="space-y-6">
          <div className="bg-[#111] p-8 rounded-3xl border border-white/10 space-y-6">
            <div>
              <label className="block text-sm font-semibold text-[#b3b3b3] mb-2">收件人姓名</label>
              <input required type="text" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="w-full bg-black border border-white/10 rounded-xl px-4 py-3 text-white focus:outline-none focus:border-[#00c6ff] transition-colors" placeholder="请输入姓名" />
            </div>
            <div>
              <label className="block text-sm font-semibold text-[#b3b3b3] mb-2">手机号码</label>
              <input
                required
                type="tel"
                inputMode="numeric"
                autoComplete="tel"
                value={phoneNormalized}
                onChange={(e) => setForm({ ...form, phone: normalizePhone(e.target.value) })}
                className={`w-full bg-black border rounded-xl px-4 py-3 text-white focus:outline-none transition-colors ${
                  phoneOk ? 'border-white/10 focus:border-[#00c6ff]' : 'border-red-500/50 focus:border-red-400'
                }`}
                placeholder="请输入 11 位手机号"
              />
              {!phoneOk && (
                <div className="mt-2 text-xs text-red-300">
                  手机号格式不正确（示例：13800138000）。
                </div>
              )}
            </div>
            <div>
              <label className="block text-sm font-semibold text-[#b3b3b3] mb-2">详细地址</label>
              <div className="relative">
                <MapPin className="absolute left-4 top-3.5 text-[#b3b3b3]" size={20} />
                <input
                  required
                  type="text"
                  value={form.address}
                  onChange={(e) => setForm({ ...form, address: e.target.value })}
                  className="w-full bg-black border border-white/10 rounded-xl pl-12 pr-28 py-3 text-white focus:outline-none focus:border-[#00c6ff] transition-colors"
                  placeholder="省/市/区/街道/门牌号"
                />
                <button
                  type="button"
                  onClick={() => setShowPicker(true)}
                  className="absolute right-2 top-2 px-4 py-2 rounded-lg bg-white/10 border border-white/10 text-sm font-semibold text-white hover:bg-white/15 transition-colors"
                >
                  地图选择
                </button>
              </div>
            </div>
          </div>

          <div className="bg-[#111] p-8 rounded-3xl border border-white/10 flex justify-between items-center">
            <span className="text-lg font-semibold">应付总额（{items.length} 类商品）</span>
            <span className="text-2xl font-bold text-[#00c6ff]">¥{total.toLocaleString()}</span>
          </div>

          {error && (
            <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-5 py-4 text-sm">
              {error}
            </div>
          )}

          <button disabled={isSubmitting} type="submit" className="w-full py-4 rounded-full bg-white text-black font-bold text-lg hover:bg-gray-200 transition-colors flex items-center justify-center gap-2 disabled:opacity-60 disabled:cursor-not-allowed">
            继续支付 <ArrowRight size={20} />
          </button>
        </form>
      </div>

      <AddressPickerModal
        open={showPicker}
        onClose={() => setShowPicker(false)}
        onSelect={(picked) => {
          setForm((f) => ({ ...f, address: picked.addressText }));
        }}
      />
    </motion.div>
  );
}
