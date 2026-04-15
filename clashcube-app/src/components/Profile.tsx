import { 
  ArrowLeft, 
  MoreVertical, 
  Edit, 
  Calendar, 
  Phone, 
  Mail, 
  Lock, 
  ChevronRight,
  LayoutGrid,
  Bot,
  Settings as SettingsIcon
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';

interface ProfileProps {
  onNavigate: (screen: Screen) => void;
}

export default function Profile({ onNavigate }: ProfileProps) {
  return (
    <div className="min-h-screen pb-32">
      <header className="fixed top-0 w-full z-50 bg-white/80 backdrop-blur-md flex justify-between items-center px-6 h-16 max-w-lg mx-auto left-0 right-0">
        <div className="flex items-center gap-4">
          <button 
            onClick={() => onNavigate('settings')}
            className="active:scale-95 duration-200 hover:bg-slate-100 p-2 rounded-full"
          >
            <ArrowLeft size={20} className="text-blue-700" />
          </button>
          <h1 className="font-headline font-bold text-lg tracking-tight text-blue-700">个人中心</h1>
        </div>
        <button className="active:scale-95 duration-200 hover:bg-slate-100 p-2 rounded-full">
          <MoreVertical size={20} className="text-blue-700" />
        </button>
      </header>

      <main className="pt-24 px-6 max-w-lg mx-auto space-y-8">
        <motion.section 
          initial={{ opacity: 0, scale: 0.9 }}
          animate={{ opacity: 1, scale: 1 }}
          className="flex flex-col items-center text-center space-y-4"
        >
          <div className="relative group">
            <div className="w-32 h-32 rounded-full overflow-hidden border-4 border-white shadow-xl ring-2 ring-primary/10">
              <img 
                alt="Alex Zhang" 
                className="w-full h-full object-cover" 
                src="https://picsum.photos/seed/alex/400/400"
                referrerPolicy="no-referrer"
              />
            </div>
            <button className="absolute bottom-0 right-0 bg-primary text-on-primary p-2 rounded-full shadow-lg hover:scale-105 active:scale-95 transition-all">
              <Edit size={16} />
            </button>
          </div>
          <div>
            <h2 className="font-headline text-3xl font-bold tracking-tight text-on-surface">Alex Zhang</h2>
            <p className="text-on-surface-variant font-medium mt-1">高级系统架构师</p>
          </div>
        </motion.section>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="bg-surface-container-low p-6 rounded-xl flex flex-col justify-between h-32">
            <span className="text-on-surface-variant text-[10px] font-semibold uppercase tracking-wider">账户等级</span>
            <div className="flex items-baseline gap-2">
              <span className="text-2xl font-headline font-bold text-primary">Premium</span>
              <span className="text-xs text-primary font-medium opacity-80">PRO 计划</span>
            </div>
          </div>
          <div className="bg-primary p-6 rounded-xl flex flex-col justify-between h-32 text-on-primary">
            <div className="flex justify-between items-start">
              <span className="text-[10px] font-semibold uppercase tracking-wider opacity-80">加入日期</span>
              <Calendar size={16} />
            </div>
            <span className="text-2xl font-headline font-bold">2023年05月</span>
          </div>
        </div>

        <section className="space-y-4">
          <h3 className="text-[10px] font-bold text-on-surface-variant/60 uppercase tracking-[0.2em] px-2">基本信息</h3>
          <div className="bg-surface rounded-2xl overflow-hidden shadow-sm border border-outline-variant/10">
            <div className="flex items-center p-5 hover:bg-surface-container-low transition-colors group">
              <div className="w-10 h-10 bg-secondary-container rounded-lg flex items-center justify-center mr-4">
                <Phone size={20} className="text-on-secondary-container" />
              </div>
              <div className="flex-grow">
                <p className="text-[10px] text-on-surface-variant font-medium">手机号码</p>
                <p className="text-on-surface font-semibold tracking-wide">+86 138 •••• 5678</p>
              </div>
              <ChevronRight size={20} className="text-outline-variant group-hover:text-primary transition-colors cursor-pointer" />
            </div>
            <div className="h-px mx-5 bg-outline-variant/15"></div>
            <div className="flex items-center p-5 hover:bg-surface-container-low transition-colors group">
              <div className="w-10 h-10 bg-secondary-container rounded-lg flex items-center justify-center mr-4">
                <Mail size={20} className="text-on-secondary-container" />
              </div>
              <div className="flex-grow">
                <p className="text-[10px] text-on-surface-variant font-medium">电子邮箱</p>
                <p className="text-on-surface font-semibold">alex.zhang@clawos.tech</p>
              </div>
              <ChevronRight size={20} className="text-outline-variant group-hover:text-primary transition-colors cursor-pointer" />
            </div>
          </div>
        </section>

        <section className="space-y-4">
          <h3 className="text-[10px] font-bold text-on-surface-variant/60 uppercase tracking-[0.2em] px-2">账户安全</h3>
          <div className="bg-surface rounded-2xl overflow-hidden shadow-sm border border-outline-variant/10">
            <div className="flex items-center p-5 hover:bg-surface-container-low transition-colors group">
              <div className="w-10 h-10 bg-error-container rounded-lg flex items-center justify-center mr-4">
                <Lock size={20} className="text-on-error-container" />
              </div>
              <div className="flex-grow">
                <p className="text-on-surface font-semibold">修改访问密码</p>
                <p className="text-[10px] text-on-surface-variant">上次更新于 30 天前</p>
              </div>
              <ChevronRight size={20} className="text-outline-variant group-hover:text-primary transition-colors cursor-pointer" />
            </div>
          </div>
        </section>

        <button className="w-full py-4 text-error font-bold text-center bg-error-container/20 rounded-xl hover:bg-error-container/40 active:scale-[0.98] transition-all">
          退出登录
        </button>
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
