import { 
  ArrowLeft, 
  MoreVertical, 
  Cpu, 
  RefreshCw, 
  FileText, 
  Download,
  LayoutGrid,
  Bot,
  Settings as SettingsIcon
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';

interface FirmwareUpdateProps {
  onNavigate: (screen: Screen) => void;
}

export default function FirmwareUpdate({ onNavigate }: FirmwareUpdateProps) {
  return (
    <div className="min-h-screen pb-32">
      <header className="fixed top-0 w-full z-50 bg-white/80 backdrop-blur-md flex justify-between items-center px-6 h-16 max-w-lg mx-auto left-0 right-0">
        <div className="flex items-center gap-4">
          <button 
            onClick={() => onNavigate('settings')}
            className="p-2 rounded-full hover:bg-slate-100 transition-colors active:scale-95 duration-200 inline-flex items-center justify-center"
          >
            <ArrowLeft size={20} className="text-blue-700" />
          </button>
          <h1 className="font-headline font-bold text-lg tracking-tight text-blue-700">设置</h1>
        </div>
        <button className="p-2 rounded-full hover:bg-slate-100 transition-colors active:scale-95 duration-200">
          <MoreVertical size={20} className="text-blue-700" />
        </button>
      </header>

      <main className="pt-24 pb-32 px-6 max-w-lg mx-auto">
        <motion.section 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="mb-8"
        >
          <div className="flex flex-col md:flex-row md:items-end justify-between gap-4 mb-8">
            <div>
              <p className="text-[10px] font-medium text-tertiary uppercase tracking-widest mb-1">系统状态</p>
              <h2 className="font-headline text-4xl leading-tight font-bold text-on-surface">固件更新</h2>
            </div>
            <div className="flex items-center gap-2 px-4 py-2 bg-secondary-container/50 rounded-xl w-fit">
              <span className="w-2 h-2 rounded-full bg-primary animate-pulse"></span>
              <span className="text-sm font-medium text-on-secondary-container">检测到新版本</span>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-12 gap-4">
            <div className="md:col-span-5 bg-surface-container-low rounded-xl p-6 flex flex-col justify-between h-40">
              <Cpu size={32} className="text-primary mb-4" />
              <div>
                <p className="text-xs text-on-surface-variant">当前版本</p>
                <p className="font-headline text-3xl font-bold text-on-surface">v2.4.0</p>
              </div>
            </div>

            <div className="md:col-span-7 relative overflow-hidden bg-gradient-to-br from-primary to-primary-container rounded-xl p-6 text-on-primary h-40">
              <div className="relative z-10">
                <div className="flex justify-between items-start mb-4">
                  <div>
                    <p className="text-on-primary/80 text-xs font-medium">可用更新</p>
                    <p className="font-headline text-4xl font-bold">v2.5.0</p>
                  </div>
                  <RefreshCw size={32} className="opacity-50" />
                </div>
                <p className="text-on-primary/90 text-xs leading-relaxed max-w-[200px]">
                  系统优化与性能增强包现已准备就绪。
                </p>
              </div>
              <div className="absolute -right-8 -bottom-8 w-40 h-40 bg-white/10 rounded-full blur-3xl"></div>
            </div>

            <div className="md:col-span-12 bg-surface rounded-xl p-8 mt-4 border border-outline-variant/10">
              <div className="flex items-center gap-3 mb-6">
                <FileText size={20} className="text-tertiary" />
                <h3 className="font-headline text-xl font-bold">更新日志</h3>
              </div>
              <ul className="space-y-6">
                <li className="flex gap-4">
                  <div className="mt-1.5 w-1.5 h-1.5 rounded-full bg-primary shrink-0"></div>
                  <div>
                    <p className="font-bold text-on-surface mb-1">核心算法优化</p>
                    <p className="text-sm text-on-surface-variant leading-relaxed">提高了多核处理器的调度效率，在高性能负载下功耗降低约 15%。</p>
                  </div>
                </li>
                <li className="flex gap-4">
                  <div className="mt-1.5 w-1.5 h-1.5 rounded-full bg-primary shrink-0"></div>
                  <div>
                    <p className="font-bold text-on-surface mb-1">连接稳定性增强</p>
                    <p className="text-sm text-on-surface-variant leading-relaxed">修复了在极少数情况下蓝牙音频延迟的问题，并优化了 Wi-Fi 6 频段的切换速度。</p>
                  </div>
                </li>
                <li className="flex gap-4">
                  <div className="mt-1.5 w-1.5 h-1.5 rounded-full bg-primary shrink-0"></div>
                  <div>
                    <p className="font-bold text-on-surface mb-1">系统安全性</p>
                    <p className="text-sm text-on-surface-variant leading-relaxed">更新了 2023 年 11 月安全补丁，增强了底层内核的防护能力。</p>
                  </div>
                </li>
              </ul>

              <div className="mt-10">
                <button className="w-full py-4 bg-gradient-to-r from-primary to-primary-container text-on-primary rounded-xl font-bold text-lg shadow-lg shadow-primary/20 active:scale-95 transition-all flex items-center justify-center gap-3">
                  <Download size={20} />
                  立即更新
                </button>
                <p className="text-center text-[10px] text-on-surface-variant mt-4">预计下载大小: 428 MB • 建议连接充电器进行操作</p>
              </div>
            </div>
          </div>
        </motion.section>

        <section className="bg-surface-container-low rounded-xl p-6">
          <h4 className="text-[10px] font-bold text-on-surface-variant uppercase tracking-wider mb-4">设备详情</h4>
          <div className="flex items-center gap-6">
            <img 
              alt="Hardware Device" 
              className="w-20 h-20 rounded-xl object-cover grayscale opacity-80" 
              src="https://picsum.photos/seed/device/200/200"
              referrerPolicy="no-referrer"
            />
            <div className="space-y-1">
              <p className="text-sm font-bold text-on-surface">ClawOS Precision Pro</p>
              <p className="text-xs text-on-surface-variant">序列号: CLW-992-X12</p>
              <p className="text-xs text-on-surface-variant">硬件版本: Rev. C</p>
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
