import { 
  ArrowLeft, 
  MoreVertical, 
  Globe, 
  Globe2, 
  Languages, 
  Check, 
  Info,
  LayoutGrid,
  Bot,
  Settings as SettingsIcon
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';
import { useState } from 'react';

interface LanguageSettingsProps {
  onNavigate: (screen: Screen) => void;
}

export default function LanguageSettings({ onNavigate }: LanguageSettingsProps) {
  const [selected, setSelected] = useState('zh');

  const languages = [
    { id: 'zh', name: '简体中文', sub: 'Simplified Chinese', icon: Globe },
    { id: 'en', name: 'English', sub: '英语', icon: Globe2 },
    { id: 'ja', name: '日本語', sub: 'Japanese', icon: Languages },
    { id: 'fr', name: 'Français', sub: 'French', icon: Languages },
  ];

  return (
    <div className="min-h-screen pb-32">
      <header className="fixed top-0 w-full z-50 bg-white/80 backdrop-blur-md flex justify-between items-center px-6 h-16 max-w-lg mx-auto left-0 right-0">
        <div className="flex items-center gap-4">
          <button 
            onClick={() => onNavigate('settings')}
            className="text-blue-700 active:scale-95 duration-200 hover:bg-slate-100 p-2 rounded-full flex items-center justify-center"
          >
            <ArrowLeft size={20} />
          </button>
          <h1 className="font-headline font-bold text-lg tracking-tight text-blue-700">设置</h1>
        </div>
        <button className="text-blue-700 active:scale-95 duration-200 hover:bg-slate-100 p-2 rounded-full">
          <MoreVertical size={20} />
        </button>
      </header>

      <main className="pt-24 px-6 max-w-lg mx-auto">
        <motion.div 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="mb-10 text-left"
        >
          <h2 className="font-headline text-4xl font-bold tracking-tight text-primary mb-2">Language</h2>
          <p className="text-on-surface-variant text-sm max-w-md">选择您偏好的显示语言，系统将自动应用界面文本与格式设置。</p>
        </motion.div>

        <div className="bg-surface-container-low rounded-3xl p-2 space-y-2">
          {languages.map((lang) => (
            <label 
              key={lang.id}
              className={`group relative flex items-center justify-between p-5 rounded-2xl cursor-pointer transition-all active:scale-[0.98] ${
                selected === lang.id ? 'bg-surface shadow-sm' : 'hover:bg-white/50'
              }`}
            >
              <div className="flex items-center gap-4">
                <div className={`w-12 h-12 rounded-xl flex items-center justify-center ${
                  selected === lang.id ? 'bg-primary/10 text-primary' : 'bg-surface-container-high text-on-surface-variant'
                }`}>
                  <lang.icon size={24} fill={selected === lang.id ? "currentColor" : "none"} />
                </div>
                <div>
                  <p className={`font-bold text-on-surface text-sm ${selected === lang.id ? 'text-primary' : ''}`}>{lang.name}</p>
                  <p className="text-xs text-on-surface-variant font-medium">{lang.sub}</p>
                </div>
              </div>
              <div className="relative flex items-center justify-center">
                <input 
                  type="radio" 
                  name="language" 
                  value={lang.id} 
                  checked={selected === lang.id}
                  onChange={() => setSelected(lang.id)}
                  className="sr-only peer" 
                />
                <div className={`w-6 h-6 border-2 rounded-full transition-all ${
                  selected === lang.id ? 'border-primary bg-primary' : 'border-outline-variant'
                }`}></div>
                {selected === lang.id && (
                  <Check size={14} className="absolute text-white" />
                )}
              </div>
            </label>
          ))}
        </div>

        <div className="mt-12 grid grid-cols-1 md:grid-cols-2 gap-6">
          <div className="bg-primary-container/10 p-6 rounded-3xl border border-primary/5">
            <Info size={24} className="text-primary mb-3" fill="currentColor" />
            <h3 className="text-primary font-bold text-sm mb-1">自动检测</h3>
            <p className="text-xs text-on-surface-variant leading-relaxed">ClawOS 可以根据您的物理位置自动同步当地语言习惯。</p>
          </div>
          <div className="relative overflow-hidden rounded-3xl h-32 md:h-full bg-surface-container-high group">
            <img 
              className="w-full h-full object-cover opacity-20 grayscale group-hover:grayscale-0 transition-all duration-700" 
              src="https://picsum.photos/seed/global/400/300"
              referrerPolicy="no-referrer"
            />
            <div className="absolute inset-0 flex items-center justify-center p-6 text-center">
              <p className="text-xs font-headline font-bold text-on-surface-variant tracking-widest uppercase">Global Cloud Sync</p>
            </div>
          </div>
        </div>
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
