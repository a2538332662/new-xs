import { 
  LayoutGrid, 
  Bot, 
  Settings as SettingsIcon, 
  Terminal, 
  Battery, 
  Thermometer, 
  RotateCcw, 
  Plus, 
  Router,
  MoreVertical
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';

interface DashboardProps {
  onNavigate: (screen: Screen) => void;
}

export default function Dashboard({ onNavigate }: DashboardProps) {
  return (
    <div className="min-h-screen pb-32">
      <header className="fixed top-0 w-full z-50 bg-white/80 backdrop-blur-md flex justify-between items-center px-6 h-16 max-w-lg mx-auto left-0 right-0">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-surface-container-low flex items-center justify-center overflow-hidden">
            <img 
              alt="Profile" 
              className="w-full h-full object-cover" 
              src="https://picsum.photos/seed/alex/200/200"
              referrerPolicy="no-referrer"
            />
          </div>
          <span className="font-headline font-black text-primary tracking-tighter text-lg">ClawOS</span>
        </div>
        <button 
          onClick={() => onNavigate('settings')}
          className="p-2 text-slate-500 hover:bg-slate-100 transition-colors rounded-full active:scale-95 duration-200"
        >
          <SettingsIcon size={20} />
        </button>
      </header>

      <main className="pt-24 px-6 max-w-lg mx-auto">
        <motion.div 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="mb-10"
        >
          <h1 className="font-headline text-4xl font-bold tracking-tight text-on-surface mb-2">我的设备</h1>
          <p className="text-on-surface-variant text-sm font-medium">当前管理 1 台活跃设备</p>
        </motion.div>

        <motion.div 
          initial={{ opacity: 0, scale: 0.95 }}
          animate={{ opacity: 1, scale: 1 }}
          transition={{ delay: 0.1 }}
          className="relative group mb-8"
        >
          <div className="absolute -inset-1 bg-gradient-to-r from-primary to-primary-container rounded-[2rem] blur opacity-10 group-hover:opacity-20 transition duration-1000 group-hover:duration-200"></div>
          <div className="relative bg-surface rounded-[1.75rem] overflow-hidden shadow-[0_8px_30px_rgb(0,0,0,0.04)] border border-outline-variant/10">
            <div className="p-6 pb-0 flex justify-between items-start">
              <div>
                <div className="flex items-center gap-2 mb-1">
                  <span className="w-2 h-2 rounded-full bg-emerald-500"></span>
                  <span className="text-[10px] font-bold uppercase tracking-widest text-emerald-600">Online</span>
                </div>
                <h2 className="font-headline text-2xl font-bold text-on-surface">ClawOS 一体机</h2>
                <p className="text-xs text-on-surface-variant font-medium">ID: CW-8892-X1</p>
              </div>
              <div className="bg-primary/5 p-3 rounded-2xl">
                <Terminal size={32} className="text-primary" />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3 p-6">
              <div className="bg-surface-container-low rounded-2xl p-4 flex flex-col gap-1">
                <div className="flex items-center gap-2 text-on-surface-variant mb-1">
                  <Battery size={14} />
                  <span className="text-[10px] font-bold uppercase tracking-tighter">Battery</span>
                </div>
                <div className="flex items-baseline gap-1">
                  <span className="text-3xl font-headline font-bold text-on-surface">84</span>
                  <span className="text-sm font-bold text-on-surface-variant">%</span>
                </div>
                <div className="w-full bg-outline-variant/20 h-1 rounded-full mt-2 overflow-hidden">
                  <div className="bg-primary h-full rounded-full" style={{ width: '84%' }}></div>
                </div>
              </div>
              <div className="bg-surface-container-low rounded-2xl p-4 flex flex-col gap-1">
                <div className="flex items-center gap-2 text-on-surface-variant mb-1">
                  <Thermometer size={14} />
                  <span className="text-[10px] font-bold uppercase tracking-tighter">Thermal</span>
                </div>
                <div className="flex items-baseline gap-1">
                  <span className="text-3xl font-headline font-bold text-on-surface">42</span>
                  <span className="text-sm font-bold text-on-surface-variant">°C</span>
                </div>
                <div className="w-full bg-outline-variant/20 h-1 rounded-full mt-2 overflow-hidden">
                  <div className="bg-tertiary h-full rounded-full" style={{ width: '42%' }}></div>
                </div>
              </div>
            </div>

            <div className="px-6 pb-6 flex gap-3">
              <button 
                onClick={() => onNavigate('settings')}
                className="flex-1 bg-gradient-to-br from-primary to-primary-container text-on-primary py-3.5 rounded-xl font-bold text-sm flex items-center justify-center gap-2 active:scale-95 transition-transform shadow-lg shadow-primary/20"
              >
                <SettingsIcon size={18} />
                <span>设置</span>
              </button>
              <button className="flex-1 bg-surface-container-high text-on-surface py-3.5 rounded-xl font-bold text-sm flex items-center justify-center gap-2 active:scale-95 transition-transform">
                <RotateCcw size={18} />
                <span>解绑</span>
              </button>
            </div>
          </div>
        </motion.div>

        <div className="space-y-4">
          <button 
            onClick={() => onNavigate('network')}
            className="w-full border-2 border-dashed border-outline-variant/30 hover:border-primary/40 hover:bg-primary/5 transition-all py-10 rounded-[1.75rem] flex flex-col items-center justify-center gap-3 text-on-surface-variant group"
          >
            <div className="w-12 h-12 rounded-full bg-surface-container flex items-center justify-center group-hover:bg-primary group-hover:text-on-primary transition-colors">
              <Plus size={24} />
            </div>
            <span className="font-bold text-sm tracking-wide">添加新设备</span>
          </button>

          <div className="p-5 rounded-2xl bg-surface-container-low border border-outline-variant/10 flex items-center justify-between opacity-60 grayscale">
            <div className="flex items-center gap-4">
              <div className="w-10 h-10 rounded-xl bg-white flex items-center justify-center">
                <Router size={20} className="text-slate-400" />
              </div>
              <div>
                <h4 className="text-sm font-bold">Claw Station Hub</h4>
                <p className="text-[10px] font-medium text-on-surface-variant">上次在线: 2小时前</p>
              </div>
            </div>
            <span className="text-[10px] font-bold py-1 px-2 bg-slate-200 rounded-md text-slate-500">离线</span>
          </div>
        </div>
      </main>

      <nav className="fixed bottom-0 left-0 right-0 max-w-lg mx-auto flex justify-around items-center px-4 pt-2 pb-6 bg-white/80 backdrop-blur-xl z-50 rounded-t-3xl shadow-[0_-4px_24px_-4px_rgba(19,28,30,0.06)] border-t border-slate-100">
        <button className="flex flex-col items-center justify-center bg-primary/10 text-primary rounded-2xl px-5 py-1.5 active:scale-90 transition-transform duration-200">
          <LayoutGrid size={24} fill="currentColor" />
          <span className="font-sans text-[10px] font-bold tracking-wide">设备</span>
        </button>
        <button 
          onClick={() => onNavigate('aiAssistant')}
          className="flex flex-col items-center justify-center text-slate-400 px-5 py-1.5 hover:text-primary transition-colors active:scale-90 duration-200"
        >
          <Bot size={24} />
          <span className="font-sans text-[10px] font-medium tracking-wide">AI助手</span>
        </button>
        <button 
          onClick={() => onNavigate('settings')}
          className="flex flex-col items-center justify-center text-slate-400 px-5 py-1.5 hover:text-primary transition-colors active:scale-90 duration-200"
        >
          <SettingsIcon size={24} />
          <span className="font-sans text-[10px] font-medium tracking-wide">设置</span>
        </button>
      </nav>
    </div>
  );
}
