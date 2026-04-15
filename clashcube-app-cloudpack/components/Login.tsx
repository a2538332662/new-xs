import { 
  ArrowLeft, 
  Smartphone, 
  Lock, 
  Eye, 
  EyeOff,
  ChevronRight
} from 'lucide-react';
import { motion } from 'motion/react';
import { Screen } from '../types';
import { useState, FormEvent } from 'react';

interface LoginProps {
  onNavigate: (screen: Screen) => void;
}

export default function Login({ onNavigate }: LoginProps) {
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const handleLogin = (e: FormEvent) => {
    e.preventDefault();
    // Mock login
    onNavigate('dashboard');
  };

  return (
    <div className="min-h-screen bg-background flex flex-col">
      <header className="fixed top-0 w-full z-50 flex items-center px-6 h-16 max-w-lg mx-auto left-0 right-0">
        <button 
          onClick={() => onNavigate('dashboard')}
          className="p-2 -ml-2 hover:bg-slate-100 transition-colors active:scale-95 duration-200 rounded-full"
        >
          <ArrowLeft size={20} className="text-on-surface-variant" />
        </button>
      </header>

      <main className="flex-1 pt-24 px-8 max-w-lg mx-auto w-full">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="mb-12"
        >
          <h1 className="font-headline text-4xl font-bold tracking-tight text-on-surface mb-2">欢迎回来</h1>
          <p className="text-on-surface-variant text-sm">登录您的 ClawOS 账户以继续</p>
        </motion.div>

        <form onSubmit={handleLogin} className="space-y-6">
          <div className="space-y-2">
            <label className="text-xs font-bold text-on-surface-variant/60 uppercase tracking-widest ml-1">手机号码</label>
            <div className="relative group">
              <div className="absolute left-4 top-1/2 -translate-y-1/2 text-on-surface-variant/40 group-focus-within:text-primary transition-colors">
                <Smartphone size={20} />
              </div>
              <input 
                type="tel"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="请输入您的手机号"
                className="w-full bg-surface-container-low border-none rounded-2xl pl-12 pr-6 py-4 text-on-surface focus:ring-2 focus:ring-primary transition-all outline-none"
              />
            </div>
          </div>

          <div className="space-y-2">
            <label className="text-xs font-bold text-on-surface-variant/60 uppercase tracking-widest ml-1">登录密码</label>
            <div className="relative group">
              <div className="absolute left-4 top-1/2 -translate-y-1/2 text-on-surface-variant/40 group-focus-within:text-primary transition-colors">
                <Lock size={20} />
              </div>
              <input 
                type={showPassword ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="请输入您的密码"
                className="w-full bg-surface-container-low border-none rounded-2xl pl-12 pr-12 py-4 text-on-surface focus:ring-2 focus:ring-primary transition-all outline-none"
              />
              <button 
                type="button"
                onClick={() => setShowPassword(!showPassword)}
                className="absolute right-4 top-1/2 -translate-y-1/2 text-on-surface-variant/40 hover:text-primary transition-colors"
              >
                {showPassword ? <EyeOff size={20} /> : <Eye size={20} />}
              </button>
            </div>
          </div>

          <div className="flex justify-end">
            <button type="button" className="text-xs font-bold text-primary hover:underline">忘记密码？</button>
          </div>

          <button 
            type="submit"
            className="w-full bg-gradient-to-r from-primary to-primary-container text-on-primary py-4 rounded-2xl font-bold text-lg shadow-lg shadow-primary/20 hover:shadow-primary/40 active:scale-[0.98] transition-all flex items-center justify-center gap-2"
          >
            <span>立即登录</span>
            <ChevronRight size={20} />
          </button>
        </form>

        <div className="mt-12 text-center">
          <p className="text-sm text-on-surface-variant">
            还没有账户？ 
            <button 
              onClick={() => onNavigate('register')}
              className="ml-2 font-bold text-primary hover:underline"
            >
              立即注册
            </button>
          </p>
        </div>
      </main>
    </div>
  );
}
