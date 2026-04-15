import { 
  ArrowLeft, 
  CheckCircle2, 
  ShieldCheck, 
  QrCode,
  Smartphone,
  CreditCard,
  ChevronRight
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';
import { useState, useEffect } from 'react';

interface PaymentProps {
  onNavigate: (screen: Screen) => void;
}

export default function Payment({ onNavigate }: PaymentProps) {
  const [step, setStep] = useState<'selection' | 'processing' | 'success'>('selection');
  const [countdown, setCountdown] = useState(3);

  useEffect(() => {
    if (step === 'processing') {
      const timer = setTimeout(() => {
        setStep('success');
      }, 2000);
      return () => clearTimeout(timer);
    }
    if (step === 'success' && countdown > 0) {
      const timer = setTimeout(() => {
        setCountdown(prev => prev - 1);
      }, 1000);
      return () => clearTimeout(timer);
    }
    if (step === 'success' && countdown === 0) {
      onNavigate('dashboard');
    }
  }, [step, countdown, onNavigate]);

  return (
    <div className="min-h-screen bg-slate-50/50 text-on-surface flex flex-col">
      {/* Header */}
      <header className="fixed top-0 w-full z-50 bg-white/70 backdrop-blur-xl flex items-center justify-between px-6 h-16 max-w-lg mx-auto left-0 right-0 border-b border-slate-200/50">
        <div className="flex items-center gap-4">
          <button 
            onClick={() => onNavigate('subscription')}
            className="p-2 -ml-2 hover:bg-slate-100 transition-colors active:scale-95 duration-200 rounded-full"
          >
            <ArrowLeft size={20} className="text-slate-600" />
          </button>
          <h1 className="font-headline font-bold text-lg text-on-surface">确认付款</h1>
        </div>
        <div className="font-headline font-black text-primary tracking-tighter">ClawOS</div>
      </header>

      <main className="flex-1 pt-24 px-6 pb-32 max-w-lg mx-auto w-full">
        {step === 'selection' && (
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            className="space-y-6"
          >
            {/* Order Summary */}
            <div className="bg-white rounded-[2rem] p-8 shadow-sm border border-slate-100 text-center">
              <p className="text-slate-400 text-xs font-medium mb-2 uppercase tracking-widest">应付金额</p>
              <div className="flex items-baseline justify-center gap-1 mb-4">
                <span className="text-2xl font-bold text-on-surface">¥</span>
                <span className="text-5xl font-headline font-bold text-on-surface">988</span>
                <span className="text-sm text-slate-400">.00</span>
              </div>
              <div className="inline-flex items-center gap-2 px-4 py-2 rounded-2xl bg-slate-50 text-slate-500 text-[11px] font-medium">
                <ShieldCheck size={14} className="text-emerald-500" />
                <span>ClawOS 安全支付保障</span>
              </div>
            </div>

            {/* Payment Methods */}
            <div className="space-y-3">
              <h3 className="text-[10px] font-bold text-slate-400 tracking-wider uppercase px-2">选择支付方式</h3>
              
              <button 
                onClick={() => setStep('processing')}
                className="w-full bg-white hover:bg-slate-50 active:scale-[0.98] transition-all rounded-2xl p-5 flex items-center justify-between border border-slate-100 shadow-sm group"
              >
                <div className="flex items-center gap-4">
                  <div className="w-12 h-12 rounded-xl bg-[#07C160] flex items-center justify-center text-white shadow-lg shadow-[#07C160]/20">
                    <Smartphone size={24} />
                  </div>
                  <div className="text-left">
                    <p className="font-bold text-on-surface">微信支付</p>
                    <p className="text-[11px] text-slate-400">推荐微信用户使用</p>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <span className="text-[10px] font-bold text-[#07C160] bg-[#07C160]/10 px-2 py-0.5 rounded-full">首选</span>
                  <ChevronRight size={18} className="text-slate-300 group-hover:translate-x-1 transition-transform" />
                </div>
              </button>

              <button className="w-full bg-white/50 opacity-60 cursor-not-allowed rounded-2xl p-5 flex items-center justify-between border border-slate-100">
                <div className="flex items-center gap-4">
                  <div className="w-12 h-12 rounded-xl bg-[#1677FF] flex items-center justify-center text-white">
                    <QrCode size={24} />
                  </div>
                  <div className="text-left">
                    <p className="font-bold text-on-surface">支付宝</p>
                    <p className="text-[11px] text-slate-400">暂未开启</p>
                  </div>
                </div>
                <ChevronRight size={18} className="text-slate-200" />
              </button>

              <button className="w-full bg-white/50 opacity-60 cursor-not-allowed rounded-2xl p-5 flex items-center justify-between border border-slate-100">
                <div className="flex items-center gap-4">
                  <div className="w-12 h-12 rounded-xl bg-slate-800 flex items-center justify-center text-white">
                    <CreditCard size={24} />
                  </div>
                  <div className="text-left">
                    <p className="font-bold text-on-surface">银联卡</p>
                    <p className="text-[11px] text-slate-400">暂未开启</p>
                  </div>
                </div>
                <ChevronRight size={18} className="text-slate-200" />
              </button>
            </div>

            {/* Security Note */}
            <div className="p-6 rounded-[2rem] bg-emerald-50/50 border border-emerald-100 flex gap-4">
              <div className="w-10 h-10 rounded-full bg-white flex items-center justify-center flex-shrink-0 shadow-sm">
                <ShieldCheck size={20} className="text-emerald-500" />
              </div>
              <div>
                <h4 className="text-xs font-bold text-emerald-800 mb-1">支付安全说明</h4>
                <p className="text-[10px] text-emerald-600/80 leading-relaxed">
                  您的支付信息将通过 256 位 SSL 加密传输。ClawOS 不会存储您的完整卡号或支付密码。
                </p>
              </div>
            </div>
          </motion.div>
        )}

        {step === 'processing' && (
          <div className="flex flex-col items-center justify-center pt-20">
            <div className="relative w-24 h-24 mb-8">
              <motion.div 
                animate={{ rotate: 360 }}
                transition={{ repeat: Infinity, duration: 2, ease: "linear" }}
                className="absolute inset-0 border-4 border-primary/10 border-t-primary rounded-full"
              />
              <div className="absolute inset-0 flex items-center justify-center">
                <Smartphone size={32} className="text-primary animate-pulse" />
              </div>
            </div>
            <h2 className="text-xl font-bold text-on-surface mb-2">正在跳转微信支付</h2>
            <p className="text-sm text-slate-400">请在弹出的微信窗口中完成支付操作</p>
          </div>
        )}

        {step === 'success' && (
          <motion.div 
            initial={{ opacity: 0, scale: 0.9 }}
            animate={{ opacity: 1, scale: 1 }}
            className="flex flex-col items-center justify-center pt-20 text-center"
          >
            <div className="w-24 h-24 bg-emerald-500 text-white rounded-full flex items-center justify-center mb-8 shadow-xl shadow-emerald-500/20">
              <CheckCircle2 size={48} />
            </div>
            <h2 className="text-2xl font-bold text-on-surface mb-2">支付成功</h2>
            <p className="text-sm text-slate-400 mb-12">感谢您的订阅，ClawOS 旗舰功能已全面解锁</p>
            
            <div className="bg-white rounded-2xl p-6 border border-slate-100 shadow-sm w-full mb-8">
              <div className="flex justify-between mb-3">
                <span className="text-xs text-slate-400">订单编号</span>
                <span className="text-xs font-bold text-on-surface">CL-20240402-8892</span>
              </div>
              <div className="flex justify-between mb-3">
                <span className="text-xs text-slate-400">支付时间</span>
                <span className="text-xs font-bold text-on-surface">{new Date().toLocaleString()}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-xs text-slate-400">支付方式</span>
                <span className="text-xs font-bold text-on-surface">微信支付</span>
              </div>
            </div>

            <p className="text-[11px] text-slate-400">
              将在 <span className="text-primary font-bold">{countdown}</span> 秒后自动返回首页
            </p>
          </motion.div>
        )}
      </main>

      {step === 'selection' && (
        <div className="fixed bottom-8 left-0 right-0 max-w-lg mx-auto px-6 z-50">
          <button 
            onClick={() => setStep('processing')}
            className="w-full bg-gradient-to-r from-[#07C160] to-[#06AD56] text-white py-4.5 rounded-2xl font-bold text-base shadow-xl shadow-[#07C160]/20 hover:shadow-[#07C160]/40 active:scale-95 transition-all flex items-center justify-center gap-2"
          >
            <Smartphone size={20} />
            <span>微信支付 ¥988.00</span>
          </button>
        </div>
      )}
    </div>
  );
}
