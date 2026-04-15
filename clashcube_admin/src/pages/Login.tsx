import React, { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { motion } from 'motion/react';
import { adminFetch, setAdminToken } from '../api/client';

export default function Login() {
  const nav = useNavigate();
  const [params] = useSearchParams();
  const redirect = params.get('redirect') || '/dashboard';

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const resp = await adminFetch<{ token: string; email: string; id: number }>('/admin/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email, password }),
      });
      setAdminToken(resp.token);
      nav(redirect);
    } catch (e: any) {
      setError(e?.message || '登录失败');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#0b0b0c] text-white flex items-center justify-center px-6">
      <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} className="w-full max-w-md">
        <div className="bg-black/40 border border-white/10 rounded-3xl p-8 shadow-2xl">
          <h1 className="text-3xl font-bold tracking-tight mb-2">后台登录</h1>
          <p className="text-white/60 mb-8 text-sm">仅限管理员使用。</p>

          <form onSubmit={submit} className="space-y-5">
            <div>
              <label className="block text-sm font-semibold text-white/70 mb-2">邮箱</label>
              <input
                required
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full bg-black border border-white/10 rounded-xl px-4 py-3 text-white focus:outline-none focus:border-[#00c6ff] transition-colors"
                placeholder="admin@example.com"
              />
            </div>
            <div>
              <label className="block text-sm font-semibold text-white/70 mb-2">密码</label>
              <input
                required
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full bg-black border border-white/10 rounded-xl px-4 py-3 text-white focus:outline-none focus:border-[#00c6ff] transition-colors"
                placeholder="请输入密码"
              />
            </div>

            {error && (
              <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={loading}
              className="w-full py-3 rounded-full bg-[#00c6ff] text-black font-bold hover:bg-[#00b0e6] transition-colors disabled:opacity-60"
            >
              {loading ? '登录中…' : '登录'}
            </button>
          </form>

          <div className="mt-6 text-xs text-white/40 leading-relaxed">
            如果尚未初始化管理员，请先调用 <span className="font-mono">/admin/api/auth/bootstrap</span> 完成初始化。
          </div>
        </div>
      </motion.div>
    </div>
  );
}

