import { 
  ArrowLeft, 
  User, 
  RefreshCw, 
  Globe, 
  Shield, 
  Info, 
  LogOut, 
  ChevronRight,
  LayoutGrid,
  Bot,
  Settings as SettingsIcon,
  CreditCard
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';

interface SettingsProps {
  onNavigate: (screen: Screen) => void;
}

export default function Settings({ onNavigate }: SettingsProps) {
  return (
    <div className="min-h-screen pb-32">
      <header className="fixed top-0 w-full z-50 bg-white/80 backdrop-blur-xl flex items-center justify-between px-6 h-16 max-w-lg mx-auto left-0 right-0">
        <div className="flex items-center gap-4">
          <button 
            onClick={() => onNavigate('dashboard')}
            className="p-2 -ml-2 hover:bg-slate-100 transition-colors active:scale-95 duration-200 rounded-full"
          >
            <ArrowLeft size={20} className="text-blue-600" />
          </button>
          <h1 className="font-headline font-bold text-lg text-on-surface">设置</h1>
        </div>
        <div className="font-headline font-black text-blue-700 tracking-tighter">ClawOS</div>
      </header>

      <main className="pt-24 pb-32 max-w-lg mx-auto px-6">
        <motion.section 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="mb-10"
        >
          <div className="flex items-center gap-4 p-4 rounded-2xl bg-surface-container-low mb-6">
            <img 
              alt="Profile" 
              className="w-16 h-16 rounded-full object-cover" 
              src="https://picsum.photos/seed/alex/200/200"
              referrerPolicy="no-referrer"
            />
            <div>
              <h2 className="font-sans font-semibold text-lg text-on-surface">Alex Zhang</h2>
              <p className="text-on-surface-variant text-sm">ClawOS 高级用户</p>
            </div>
            <button 
              onClick={() => onNavigate('profile')}
              className="ml-auto text-primary font-medium text-sm"
            >
              编辑
            </button>
          </div>

          <div className="space-y-1">
            <button 
              onClick={() => onNavigate('profile')}
              className="w-full flex items-center justify-between p-4 hover:bg-surface-container-low transition-colors rounded-xl group"
            >
              <div className="flex items-center gap-4">
                <User size={20} className="text-on-surface-variant" />
                <span className="font-sans font-medium text-on-surface">个人资料</span>
              </div>
              <ChevronRight size={20} className="text-outline-variant group-hover:translate-x-1 transition-transform" />
            </button>

            <button 
              onClick={() => onNavigate('firmware')}
              className="w-full flex items-center justify-between p-4 hover:bg-surface-container-low transition-colors rounded-xl group"
            >
              <div className="flex items-center gap-4">
                <RefreshCw size={20} className="text-on-surface-variant" />
                <span className="font-sans font-medium text-on-surface">固件更新</span>
              </div>
              <div className="flex items-center gap-3">
                <span className="px-2 py-0.5 bg-primary text-on-primary text-[10px] font-bold rounded-full tracking-wider">NEW</span>
                <ChevronRight size={20} className="text-outline-variant group-hover:translate-x-1 transition-transform" />
              </div>
            </button>

            <button 
              onClick={() => onNavigate('language')}
              className="w-full flex items-center justify-between p-4 hover:bg-surface-container-low transition-colors rounded-xl group"
            >
              <div className="flex items-center gap-4">
                <Globe size={20} className="text-on-surface-variant" />
                <div className="flex flex-col items-start">
                  <span className="font-sans font-medium text-on-surface">语言设置</span>
                  <span className="text-[11px] text-on-surface-variant">简体中文</span>
                </div>
              </div>
              <ChevronRight size={20} className="text-outline-variant group-hover:translate-x-1 transition-transform" />
            </button>

            <button 
              onClick={() => onNavigate('subscription')}
              className="w-full flex items-center justify-between p-4 hover:bg-surface-container-low transition-colors rounded-xl group"
            >
              <div className="flex items-center gap-4">
                <CreditCard size={20} className="text-on-surface-variant" />
                <span className="font-sans font-medium text-on-surface">购买订阅</span>
              </div>
              <ChevronRight size={20} className="text-outline-variant group-hover:translate-x-1 transition-transform" />
            </button>

            <button 
              onClick={() => onNavigate('security')}
              className="w-full flex items-center justify-between p-4 hover:bg-surface-container-low transition-colors rounded-xl group"
            >
              <div className="flex items-center gap-4">
                <Shield size={20} className="text-on-surface-variant" />
                <span className="font-sans font-medium text-on-surface">安全提示</span>
              </div>
              <ChevronRight size={20} className="text-outline-variant group-hover:translate-x-1 transition-transform" />
            </button>

            <button className="w-full flex items-center justify-between p-4 hover:bg-surface-container-low transition-colors rounded-xl group">
              <div className="flex items-center gap-4">
                <Info size={20} className="text-on-surface-variant" />
                <span className="font-sans font-medium text-on-surface">关于 ClawOS</span>
              </div>
              <ChevronRight size={20} className="text-outline-variant group-hover:translate-x-1 transition-transform" />
            </button>
          </div>
        </motion.section>

        <section className="mt-8 border-t border-slate-100 pt-8">
          <button 
            onClick={() => onNavigate('login')}
            className="w-full flex items-center justify-center gap-2 py-4 px-6 bg-error-container text-on-error-container font-semibold rounded-2xl active:scale-[0.98] transition-all"
          >
            <LogOut size={20} />
            <span>退出登录</span>
          </button>
          <p className="text-center text-on-surface-variant text-[11px] mt-6 tracking-widest uppercase">
            Device ID: CL-9928-XQ-2024
          </p>
        </section>
      </main>

      <nav className="fixed bottom-0 left-0 right-0 max-w-lg mx-auto flex justify-around items-center px-4 pt-2 pb-6 bg-white/80 backdrop-blur-xl z-50 rounded-t-3xl shadow-[0_-4px_24px_-4px_rgba(15,23,42,0.06)] border-t border-slate-100">
        <button 
          onClick={() => onNavigate('dashboard')}
          className="flex flex-col items-center justify-center text-slate-400 px-5 py-1.5 hover:text-primary transition-colors active:scale-90 duration-200"
        >
          <LayoutGrid size={24} />
          <span className="font-sans text-[10px] font-medium tracking-wide">设备</span>
        </button>
        <button 
          onClick={() => onNavigate('aiAssistant')}
          className="flex flex-col items-center justify-center text-slate-400 px-5 py-1.5 hover:text-primary transition-colors active:scale-90 duration-200"
        >
          <Bot size={24} />
          <span className="font-sans text-[10px] font-medium tracking-wide">AI助手</span>
        </button>
        <button className="flex flex-col items-center justify-center bg-primary/10 text-primary rounded-2xl px-5 py-1.5 active:scale-90 transition-transform duration-200">
          <SettingsIcon size={24} fill="currentColor" />
          <span className="font-sans text-[10px] font-bold tracking-wide">设置</span>
        </button>
      </nav>
    </div>
  );
}
