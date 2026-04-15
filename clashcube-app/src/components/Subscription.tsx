import { 
  ArrowLeft, 
  Check, 
  Crown, 
  Zap, 
  ShieldCheck, 
  Infinity as InfinityIcon,
  Sparkles
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';
import { useState } from 'react';

interface SubscriptionProps {
  onNavigate: (screen: Screen) => void;
}

export default function Subscription({ onNavigate }: SubscriptionProps) {
  const [selectedPlan, setSelectedPlan] = useState('yearly');

  const plans = [
    {
      id: 'monthly',
      name: '月付套餐',
      price: '99',
      period: '/ 月',
      description: '灵活订阅，随时取消',
      features: ['所有 AI 基础功能', '标准响应速度', '1GB 云端存储'],
    },
    {
      id: 'quarterly',
      name: '季度套餐',
      price: '289',
      period: '/ 季',
      description: '更具性价比的选择',
      features: ['所有 AI 基础功能', '优先响应速度', '5GB 云端存储', '高级设备管理'],
      tag: '超值',
    },
    {
      id: 'yearly',
      name: '年付套餐',
      price: '988',
      period: '/ 年',
      description: '极致体验，全面解锁',
      features: ['所有 AI 旗舰功能', '极速响应通道', '20GB 云端存储', '全平台同步', '专属客服支持'],
      tag: '最受欢迎',
      isPopular: true,
    },
  ];

  return (
    <div className="min-h-screen bg-slate-50/50 text-on-surface flex flex-col">
      {/* Header */}
      <header className="fixed top-0 w-full z-50 bg-white/70 backdrop-blur-xl flex items-center justify-between px-6 h-16 max-w-lg mx-auto left-0 right-0 border-b border-slate-200/50">
        <div className="flex items-center gap-4">
          <button 
            onClick={() => onNavigate('settings')}
            className="p-2 -ml-2 hover:bg-slate-100 transition-colors active:scale-95 duration-200 rounded-full"
          >
            <ArrowLeft size={20} className="text-slate-600" />
          </button>
          <h1 className="font-headline font-bold text-lg text-on-surface">订阅计划</h1>
        </div>
        <div className="font-headline font-black text-primary tracking-tighter">ClawOS</div>
      </header>

      <main className="flex-1 pt-24 px-6 pb-32 max-w-lg mx-auto w-full">
        {/* Hero Section */}
        <motion.section 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="text-center mb-10"
        >
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-primary/10 text-primary text-[10px] font-bold uppercase tracking-wider mb-4">
            <Crown size={12} fill="currentColor" />
            <span>解锁 ClawOS 完整潜力</span>
          </div>
          <h2 className="font-headline text-3xl font-bold text-on-surface mb-3 tracking-tight">选择适合您的计划</h2>
          <p className="text-on-surface-variant text-sm leading-relaxed">
            订阅高级版，享受更强大的 AI 能力、更快的响应速度以及无限的云端协作空间。
          </p>
        </motion.section>

        {/* Plans Grid */}
        <div className="space-y-4 mb-10">
          {plans.map((plan) => (
            <motion.div
              key={plan.id}
              initial={{ opacity: 0, x: -20 }}
              animate={{ opacity: 1, x: 0 }}
              onClick={() => setSelectedPlan(plan.id)}
              className={`relative cursor-pointer rounded-[2rem] p-6 transition-all duration-300 border-2 ${
                selectedPlan === plan.id 
                  ? 'bg-white border-primary shadow-xl shadow-primary/10 scale-[1.02]' 
                  : 'bg-white/50 border-transparent hover:border-slate-200'
              }`}
            >
              {plan.tag && (
                <div className={`absolute -top-3 right-6 px-3 py-1 rounded-full text-[10px] font-bold text-white shadow-sm ${
                  plan.isPopular ? 'bg-primary' : 'bg-blue-500'
                }`}>
                  {plan.tag}
                </div>
              )}

              <div className="flex justify-between items-start mb-4">
                <div>
                  <h3 className="font-headline font-bold text-lg text-on-surface">{plan.name}</h3>
                  <p className="text-xs text-slate-400">{plan.description}</p>
                </div>
                <div className="text-right">
                  <div className="flex items-baseline justify-end gap-0.5">
                    <span className="text-xs font-bold text-on-surface">¥</span>
                    <span className="text-2xl font-headline font-bold text-on-surface">{plan.price}</span>
                    <span className="text-xs text-slate-400">{plan.period}</span>
                  </div>
                </div>
              </div>

              <div className="space-y-2">
                {plan.features.map((feature, idx) => (
                  <div key={idx} className="flex items-center gap-2">
                    <div className={`w-4 h-4 rounded-full flex items-center justify-center ${
                      selectedPlan === plan.id ? 'bg-primary/10 text-primary' : 'bg-slate-100 text-slate-400'
                    }`}>
                      <Check size={10} strokeWidth={3} />
                    </div>
                    <span className="text-xs text-slate-600">{feature}</span>
                  </div>
                ))}
              </div>

              {selectedPlan === plan.id && (
                <motion.div 
                  layoutId="active-indicator"
                  className="absolute inset-0 rounded-[2rem] ring-2 ring-primary pointer-events-none"
                />
              )}
            </motion.div>
          ))}
        </div>

        {/* Benefits Section */}
        <section className="grid grid-cols-2 gap-4 mb-10">
          <div className="bg-white p-4 rounded-2xl border border-slate-100 shadow-sm">
            <div className="w-10 h-10 rounded-xl bg-blue-50 flex items-center justify-center mb-3">
              <Zap size={20} className="text-blue-500" />
            </div>
            <h4 className="text-xs font-bold text-on-surface mb-1">极速响应</h4>
            <p className="text-[10px] text-slate-400 leading-relaxed">优先处理您的所有 AI 请求，零等待体验。</p>
          </div>
          <div className="bg-white p-4 rounded-2xl border border-slate-100 shadow-sm">
            <div className="w-10 h-10 rounded-xl bg-emerald-50 flex items-center justify-center mb-3">
              <ShieldCheck size={20} className="text-emerald-500" />
            </div>
            <h4 className="text-xs font-bold text-on-surface mb-1">安全保障</h4>
            <p className="text-[10px] text-slate-400 leading-relaxed">企业级数据加密，确保您的隐私绝对安全。</p>
          </div>
          <div className="bg-white p-4 rounded-2xl border border-slate-100 shadow-sm">
            <div className="w-10 h-10 rounded-xl bg-purple-50 flex items-center justify-center mb-3">
              <InfinityIcon size={20} className="text-purple-500" />
            </div>
            <h4 className="text-xs font-bold text-on-surface mb-1">无限可能</h4>
            <p className="text-[10px] text-slate-400 leading-relaxed">解锁所有高级插件和实验性功能。</p>
          </div>
          <div className="bg-white p-4 rounded-2xl border border-slate-100 shadow-sm">
            <div className="w-10 h-10 rounded-xl bg-amber-50 flex items-center justify-center mb-3">
              <Sparkles size={20} className="text-amber-500" />
            </div>
            <h4 className="text-xs font-bold text-on-surface mb-1">专属特权</h4>
            <p className="text-[10px] text-slate-400 leading-relaxed">抢先体验 ClawOS 的最新版本和功能。</p>
          </div>
        </section>

        {/* Subscribe Button */}
        <div className="fixed bottom-8 left-0 right-0 max-w-lg mx-auto px-6 z-50">
          <button 
            onClick={() => onNavigate('payment')}
            className="w-full bg-gradient-to-r from-primary to-blue-600 text-white py-4.5 rounded-2xl font-bold text-base shadow-xl shadow-primary/20 hover:shadow-primary/40 active:scale-95 transition-all flex items-center justify-center gap-2"
          >
            <Crown size={20} fill="currentColor" />
            <span>立即订阅</span>
          </button>
          <p className="text-center text-[10px] text-slate-400 mt-3">
            点击订阅即表示您同意 <span className="text-primary cursor-pointer">服务条款</span> 和 <span className="text-primary cursor-pointer">隐私政策</span>
          </p>
        </div>
      </main>
    </div>
  );
}
