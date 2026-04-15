import { 
  ArrowLeft, 
  ShieldCheck, 
  Key, 
  Fingerprint, 
  ArrowRight, 
  Laptop, 
  Tablet, 
  Smartphone, 
  MoreHorizontal, 
  BarChart3,
  LayoutGrid,
  Bot,
  Settings as SettingsIcon,
  Shield
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';

interface SecurityTipsProps {
  onNavigate: (screen: Screen) => void;
}

export default function SecurityTips({ onNavigate }: SecurityTipsProps) {
  return (
    <div className="min-h-screen pb-32">
      <header className="fixed top-0 w-full z-50 bg-white/80 backdrop-blur-md flex justify-between items-center px-6 h-16 max-w-lg mx-auto left-0 right-0">
        <div className="flex items-center gap-4">
          <button 
            onClick={() => onNavigate('settings')}
            className="p-2 rounded-full hover:bg-slate-100 transition-colors active:scale-95 duration-200"
          >
            <ArrowLeft size={20} className="text-blue-700" />
          </button>
          <h1 className="font-headline font-bold text-lg tracking-tight text-blue-700">设置</h1>
        </div>
        <button 
          onClick={() => onNavigate('settings')}
          className="p-2 rounded-full hover:bg-slate-100 transition-colors active:scale-95 duration-200"
        >
          <ArrowLeft size={20} className="text-blue-700" />
        </button>
      </header>

      <main className="pt-24 px-6 max-w-lg mx-auto">
        <motion.section 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="mb-10"
        >
          <div className="bg-gradient-to-br from-primary to-primary-container p-8 rounded-3xl text-on-primary shadow-lg relative overflow-hidden">
            <div className="relative z-10">
              <ShieldCheck size={40} className="mb-4" fill="white" />
              <h2 className="font-headline text-3xl font-bold mb-2">安全状态良好</h2>
              <p className="opacity-90 font-sans text-sm leading-relaxed max-w-[80%]">
                您的设备当前受到实时保护。定期检查安全设置以确保 ClawOS 系统的极致安全。
              </p>
            </div>
            <div className="absolute -right-10 -bottom-10 opacity-10">
              <Shield size={200} fill="white" />
            </div>
          </div>
        </motion.section>

        <section className="grid grid-cols-1 md:grid-cols-2 gap-4 mb-10">
          <div className="bg-surface p-6 rounded-2xl hover:bg-surface-container-low transition-colors duration-300 group border border-outline-variant/10">
            <div className="flex justify-between items-start mb-4">
              <div className="bg-secondary-container p-3 rounded-xl text-primary">
                <Key size={24} />
              </div>
              <span className="text-[10px] font-bold uppercase tracking-widest text-secondary opacity-60">推荐</span>
            </div>
            <h3 className="font-headline text-lg font-bold mb-1 text-on-surface">定期更换密码</h3>
            <p className="text-on-surface-variant text-xs leading-relaxed mb-4">建议每 90 天更新一次系统访问密码以防止未授权访问。</p>
            <button className="text-primary font-bold text-sm flex items-center gap-1 group-hover:gap-2 transition-all">
              立即修改 <ArrowRight size={14} />
            </button>
          </div>

          <div className="bg-surface p-6 rounded-2xl hover:bg-surface-container-low transition-colors duration-300 group border border-outline-variant/10">
            <div className="flex justify-between items-start mb-4">
              <div className="bg-tertiary-container p-3 rounded-xl text-on-tertiary-container">
                <Fingerprint size={24} />
              </div>
              <span className="px-2 py-0.5 bg-error-container text-on-error-container text-[10px] font-bold rounded-full">未开启</span>
            </div>
            <h3 className="font-headline text-lg font-bold mb-1 text-on-surface">双重身份验证</h3>
            <p className="text-on-surface-variant text-xs leading-relaxed mb-4">开启 2FA 为您的账户增加一道关键的物理安全防线。</p>
            <button className="text-primary font-bold text-sm flex items-center gap-1 group-hover:gap-2 transition-all">
              前往开启 <ArrowRight size={14} />
            </button>
          </div>
        </section>

        <section className="mb-10">
          <div className="flex items-center justify-between mb-4">
            <h3 className="font-headline text-xl font-bold">最近登录活动</h3>
            <button className="text-primary text-sm font-medium">查看全部</button>
          </div>
          <div className="bg-surface-container-low rounded-3xl p-2">
            <div className="bg-surface rounded-2xl overflow-hidden">
              <div className="p-5 flex items-center justify-between border-b border-outline-variant/10">
                <div className="flex items-center gap-4">
                  <div className="w-12 h-12 rounded-full overflow-hidden bg-surface-container-high flex items-center justify-center">
                    <Smartphone size={24} className="text-secondary" />
                  </div>
                  <div>
                    <h4 className="font-bold text-sm">ClawOS Mobile - 上海</h4>
                    <p className="text-xs text-on-surface-variant">刚刚 • iPhone 15 Pro</p>
                  </div>
                </div>
                <div className="text-right">
                  <span className="text-[10px] font-bold text-tertiary px-2 py-1 bg-tertiary/10 rounded-lg">当前设备</span>
                </div>
              </div>

              <div className="p-5 flex items-center justify-between border-b border-outline-variant/10">
                <div className="flex items-center gap-4">
                  <div className="w-12 h-12 rounded-full overflow-hidden bg-surface-container-high flex items-center justify-center">
                    <Laptop size={24} className="text-secondary opacity-40" />
                  </div>
                  <div>
                    <h4 className="font-bold text-sm">Web 控制台 - 北京</h4>
                    <p className="text-xs text-on-surface-variant">2小时前 • Chrome / macOS</p>
                  </div>
                </div>
                <button className="text-on-surface-variant/40">
                  <MoreHorizontal size={20} />
                </button>
              </div>

              <div className="p-5 flex items-center justify-between">
                <div className="flex items-center gap-4">
                  <div className="w-12 h-12 rounded-full overflow-hidden bg-surface-container-high flex items-center justify-center">
                    <Tablet size={24} className="text-secondary opacity-40" />
                  </div>
                  <div>
                    <h4 className="font-bold text-sm">平板端 - 深圳</h4>
                    <p className="text-xs text-on-surface-variant">昨天 14:20 • iPad Pro</p>
                  </div>
                </div>
                <button className="text-on-surface-variant/40">
                  <MoreHorizontal size={20} />
                </button>
              </div>
            </div>
          </div>
        </section>

        <section className="mb-6">
          <div className="bg-surface-container-high/50 p-6 rounded-3xl border border-outline-variant/20 flex items-center gap-6">
            <div className="flex-1">
              <h3 className="font-headline text-lg font-bold mb-1">隐私数据报告</h3>
              <p className="text-on-surface-variant text-sm">查看过去30天内系统如何处理您的敏感权限。</p>
            </div>
            <div className="w-16 h-16 bg-white rounded-2xl flex items-center justify-center shadow-sm">
              <BarChart3 size={32} className="text-primary" />
            </div>
          </div>
        </section>
      </main>

      <nav className="fixed bottom-0 left-0 right-0 max-w-lg mx-auto flex justify-around items-center px-4 pt-2 pb-6 bg-white/80 backdrop-blur-xl z-50 rounded-t-3xl shadow-[0_-4px_24px_-4px_rgba(15,23,42,0.06)]">
        <button 
          onClick={() => onNavigate('dashboard')}
          className="flex flex-col items-center justify-center text-slate-400 px-5 py-1.5 hover:text-blue-500 transition-colors"
        >
          <LayoutGrid size={24} />
          <span className="font-sans text-[10px] font-medium tracking-wide">设备</span>
        </button>
        <button 
          onClick={() => onNavigate('aiAssistant')}
          className="flex flex-col items-center justify-center text-slate-400 px-5 py-1.5 hover:text-blue-500 transition-colors"
        >
          <Bot size={24} />
          <span className="font-sans text-[10px] font-medium tracking-wide">AI助手</span>
        </button>
        <button 
          onClick={() => onNavigate('settings')}
          className="flex flex-col items-center justify-center text-slate-400 px-5 py-1.5 hover:text-blue-500 transition-colors"
        >
          <SettingsIcon size={24} />
          <span className="font-sans text-[10px] font-medium tracking-wide">设置</span>
        </button>
      </nav>
    </div>
  );
}
