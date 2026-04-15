import React, { useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'motion/react';
import { Trash2, Plus, Minus, ArrowRight, ShoppingBag } from 'lucide-react';
import { useCart } from '../CartContext';
import { apiFetch } from '../api/client';

export default function Cart() {
  const { items, removeFromCart, updateQuantity, setItemSkuId, total } = useCart();
  const navigate = useNavigate();

  const syncSku = async (itemId: string, color: string, storage: string) => {
    type Sku = {
      id: number;
      skuCode: string;
      name: string;
      color: string;
      storage: string;
      priceCents: number;
      currency: string;
      active: boolean;
    };
    const skus = await apiFetch<Sku[]>('/api/skus');
    const wantStorage = storage === '512' ? '512' : '1tb';
    const sku = skus.find(s => s.active && s.color === color && s.storage === wantStorage);
    if (sku) setItemSkuId(itemId, sku.id);
  };

  useEffect(() => {
    const missing = items.filter(i => !i.skuId);
    if (missing.length === 0) return;
    missing.forEach(i => {
      syncSku(i.id, i.color, i.storage).catch(() => {});
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  if (items.length === 0) {
    return (
      <div className="min-h-screen bg-[#000] text-white pt-32 px-6 flex flex-col items-center">
        <ShoppingBag size={64} className="text-white/20 mb-6" />
        <h1 className="text-3xl font-bold mb-4">你的购物袋是空的。</h1>
        <p className="text-[#b3b3b3] mb-8">选购一些喜欢的商品吧。</p>
        <Link to="/purchase" className="px-8 py-3 rounded-full bg-white text-black font-bold hover:bg-gray-200 transition-colors">
          继续购物
        </Link>
      </div>
    );
  }

  return (
    <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="min-h-screen bg-[#000] text-white pt-32 px-6 pb-24">
      <div className="max-w-4xl mx-auto">
        <h1 className="text-4xl font-bold tracking-tighter mb-12">购物袋。</h1>
        
        <div className="space-y-8 mb-12">
          {items.map(item => (
            <div key={item.id} className="flex flex-col md:flex-row items-center gap-6 p-6 rounded-2xl bg-[#111] border border-white/10">
              <div className="w-24 h-24 rounded-xl bg-[#222] flex items-center justify-center shrink-0">
                 <ShoppingBag size={32} className="text-white/50" />
              </div>
              <div className="flex-1 text-center md:text-left">
                <h3 className="text-xl font-bold">{item.name}</h3>
                <p className="text-[#b3b3b3] text-sm mt-1">{item.color === 'silver' ? '银色' : '深空灰色'} | {item.storage === '512' ? '16GB+512GB' : '32GB+1TB'}</p>
                {!item.skuId && (
                  <button
                    onClick={() => syncSku(item.id, item.color, item.storage)}
                    className="mt-3 inline-flex items-center gap-2 text-xs font-semibold text-[#00c6ff] hover:underline"
                    type="button"
                  >
                    同步商品信息
                  </button>
                )}
              </div>
              <div className="flex items-center gap-4 bg-[#000] rounded-full px-4 py-2 border border-white/10">
                <button onClick={() => updateQuantity(item.id, item.quantity - 1)} className="text-[#b3b3b3] hover:text-white transition-colors"><Minus size={16} /></button>
                <span className="w-8 text-center font-semibold">{item.quantity}</span>
                <button onClick={() => updateQuantity(item.id, item.quantity + 1)} className="text-[#b3b3b3] hover:text-white transition-colors"><Plus size={16} /></button>
              </div>
              <div className="text-xl font-bold w-32 text-center md:text-right">
                ¥{(item.price * item.quantity).toLocaleString()}
              </div>
              <button onClick={() => removeFromCart(item.id)} className="text-red-500 hover:text-red-400 transition-colors p-2">
                <Trash2 size={20} />
              </button>
            </div>
          ))}
        </div>

        <div className="border-t border-white/10 pt-8 flex flex-col md:flex-row justify-between items-center gap-6">
          <div className="text-2xl font-bold">
            总计: <span className="text-[#00c6ff]">¥{total.toLocaleString()}</span>
          </div>
          <button onClick={() => navigate('/checkout')} className="w-full md:w-auto px-12 py-4 rounded-full bg-[#00c6ff] text-black font-bold text-lg hover:bg-[#00b0e6] transition-colors flex items-center justify-center gap-2 shadow-[0_0_20px_rgba(0,198,255,0.3)]">
            结算 <ArrowRight size={20} />
          </button>
        </div>
      </div>
    </motion.div>
  );
}
