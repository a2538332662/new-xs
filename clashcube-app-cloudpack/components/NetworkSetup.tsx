import { 
  ArrowLeft, 
  Settings as SettingsIcon, 
  Wifi, 
  Router, 
  CheckCircle2, 
  Lock, 
  Eye, 
  Info,
  Cpu
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';
import { useState } from 'react';

interface NetworkSetupProps {
  onNavigate: (screen: Screen) => void;
}

export default function NetworkSetup({ onNavigate }: NetworkSetupProps) {
  const [selected, setSelected] = useState('ClawOS-9890');

  const networks = [
    { id: 'ClawOS-9890', name: 'ClawOS-9890', strength: '已选择', icon: Wifi, locked: false },
    { id: 'MetalCarbon', name: 'MetalCarbon', strength: '信号强度：极强', icon: Wifi, locked: true },
    { id: 'Guest_Access_5G', name: 'Guest_Access_5G', strength: '信号强度：中等', icon: Wifi, locked: true },
  ];

  return (
    <div className="min-h-screen bg-slate-50/50 text-on-surface flex flex-col">
      <header className="fixed top-0 w-full z-50 bg-white/70 backdrop-blur-xl flex items-center justify-between px-6 h-16 max-w-lg mx-auto left-0 right-0 border-b border-slate-200/50">
        <div className="flex items-center gap-4">
          <button 
            onClick={() => onNavigate('dashboard')}
            className="hover:bg-slate-100 transition-colors active:scale-95 duration-200 p-2 rounded-full"
          >
            <ArrowLeft size={20} className="text-slate-600" />
          </button>
          <h1 className="font-headline font-bold text-lg text-on-surface">网络设置</h1>
        </div>
        <div className="font-headline font-black text-primary tracking-tighter">ClawOS</div>
      </header>

      <main className="flex-1 pt-24 px-6 pb-32 max-w-lg mx-auto w-full">
        <div className="mb-8 flex justify-center items-center gap-2">
          <div className="h-1.5 w-12 rounded-full bg-primary"></div>
          <div className="h-1.5 w-12 rounded-full bg-slate-200"></div>
          <div className="h-1.5 w-12 rounded-full bg-slate-200"></div>
        </div>

        <motion.section 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="mb-10 text-center"
        >
          <div className="relative h-56 w-full flex items-center justify-center overflow-hidden rounded-[2rem] bg-white shadow-sm border border-slate-100 mb-8">
            <div className="absolute inset-0 flex items-center justify-center opacity-40">
              <div className="w-72 h-72 border border-primary/5 rounded-full animate-pulse"></div>
              <div className="absolute w-48 h-48 border border-primary/10 rounded-full"></div>
            </div>
            <div className="z-10 flex items-center gap-8">
              <div className="p-5 bg-slate-50 rounded-2xl flex flex-col items-center gap-2 border border-slate-100 shadow-sm">
                <Cpu size={28} className="text-primary" />
                <span className="text-[9px] font-bold text-slate-400 uppercase tracking-widest">Device</span>
              </div>
              <div className="flex flex-col items-center gap-1">
                <Wifi size={28} className="text-primary animate-bounce" />
                <div className="w-12 h-[2px] bg-gradient-to-r from-transparent via-primary to-transparent"></div>
              </div>
              <div className="p-5 bg-slate-50 rounded-2xl flex flex-col items-center gap-2 border border-slate-100 shadow-sm">
                <Router size={28} className="text-primary" />
                <span className="text-[9px] font-bold text-slate-400 uppercase tracking-widest">Router</span>
              </div>
            </div>
          </div>
          <h2 className="font-headline text-3xl font-bold text-on-surface mb-2 tracking-tight">连接网络</h2>
          <p className="text-on-surface-variant text-sm">选择一个 Wi-Fi 网络以连接您的硬件设备</p>
        </motion.section>

        <section className="mb-8">
          <div className="flex justify-between items-end mb-4 px-2">
            <h3 className="text-[10px] font-bold text-slate-400 tracking-wider uppercase">可用网络</h3>
            <span className="text-[11px] text-primary font-medium cursor-pointer hover:underline">刷新列表</span>
          </div>
          <div className="space-y-3">
            {networks.map((net) => (
              <div 
                key={net.id}
                onClick={() => setSelected(net.id)}
                className={`group cursor-pointer rounded-2xl p-4 flex items-center justify-between transition-all active:scale-[0.98] ${
                  selected === net.id 
                    ? 'bg-white shadow-md border border-primary/20' 
                    : 'bg-white/50 hover:bg-white border border-slate-100'
                }`}
              >
                <div className="flex items-center gap-4">
                  <div className={`w-12 h-12 rounded-xl flex items-center justify-center transition-colors ${
                    selected === net.id ? 'bg-primary text-white' : 'bg-slate-100 text-slate-400 group-hover:bg-primary/10 group-hover:text-primary'
                  }`}>
                    <net.icon size={24} />
                  </div>
                  <div>
                    <p className="font-bold text-sm text-on-surface">{net.name}</p>
                    <p className={`text-[11px] ${selected === net.id ? 'text-primary font-medium' : 'text-slate-400'}`}>
                      {net.strength}
                    </p>
                  </div>
                </div>
                {selected === net.id ? (
                  <CheckCircle2 size={22} className="text-primary" fill="currentColor" />
                ) : (
                  net.locked && <Lock size={18} className="text-slate-300" />
                )}
              </div>
            ))}
          </div>
        </section>

        <section className="mb-10">
          <div className="bg-white rounded-[2rem] p-6 shadow-sm border border-slate-100">
            <label className="block text-[10px] font-bold text-slate-400 uppercase tracking-widest mb-3">输入密码</label>
            <div className="relative">
              <input 
                className="w-full bg-slate-50 border-none rounded-xl px-5 py-4 text-on-surface focus:ring-2 focus:ring-primary/20 transition-all text-base tracking-widest outline-none" 
                placeholder="••••••••" 
                type="password"
              />
              <button className="absolute right-4 top-1/2 -translate-y-1/2 text-slate-300 hover:text-primary transition-colors">
                <Eye size={18} />
              </button>
            </div>
            <p className="mt-3 text-[10px] text-slate-400 flex items-center gap-1">
              <Info size={12} />
              密码至少包含8位字符
            </p>
          </div>
        </section>

        <div className="flex flex-col gap-4">
          <button 
            onClick={() => onNavigate('dashboard')}
            className="w-full bg-gradient-to-r from-primary to-blue-600 text-white py-4.5 rounded-2xl font-bold text-base shadow-lg shadow-primary/20 hover:shadow-primary/40 active:scale-95 transition-all"
          >
            连接设备
          </button>
          <button className="w-full text-slate-400 font-bold py-2 hover:bg-slate-100 rounded-xl transition-all text-xs">
            手动添加网络
          </button>
        </div>
      </main>
    </div>
  );
}
