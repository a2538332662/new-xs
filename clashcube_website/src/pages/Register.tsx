import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { motion } from 'motion/react';
import { apiFetch, setAuthToken } from '../api/client';

export default function Register() {
  const navigate = useNavigate();
  const location = useLocation();
  const redirect = new URLSearchParams(location.search).get('redirect') || '/';
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const validate = (): string | null => {
    const e = email.trim();
    const p = password;
    if (!e) return '请输入邮箱。';
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(e)) return '邮箱格式不正确。';
    if (!p) return '请输入密码。';
    if (p.length < 8) return '密码至少需要 8 位。';
    return null;
  };

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    const v = validate();
    if (v) {
      setError(v);
      return;
    }
    setLoading(true);
    try {
      const resp = await apiFetch<{ token: string }>('/api/auth/register', {
        method: 'POST',
        body: JSON.stringify({ email: email.trim(), password }),
      });
      setAuthToken(resp.token);
      navigate(redirect);
    } catch (e: any) {
      setError(e?.message || '注册失败');
    } finally {
      setLoading(false);
    }
  };

  return (
    <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="min-h-screen bg-[#000] text-white pt-32 px-6 pb-24">
      <div className="max-w-md mx-auto">
        <h1 className="text-4xl font-bold tracking-tighter mb-10">注册。</h1>
        <form noValidate onSubmit={submit} className="space-y-5">
          <div className="bg-[#111] p-8 rounded-3xl border border-white/10 space-y-5">
            <div>
              <label className="block text-sm font-semibold text-[#b3b3b3] mb-2">邮箱</label>
              <input
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                type="text"
                inputMode="email"
                autoComplete="email"
                className="w-full bg-[#000] border border-white/10 rounded-xl px-4 py-3 text-white focus:outline-none focus:border-[#00c6ff] transition-colors"
                placeholder="name@example.com"
              />
            </div>
            <div>
              <label className="block text-sm font-semibold text-[#b3b3b3] mb-2">密码</label>
              <input
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                type="password"
                autoComplete="new-password"
                className="w-full bg-[#000] border border-white/10 rounded-xl px-4 py-3 text-white focus:outline-none focus:border-[#00c6ff] transition-colors"
                placeholder="至少 8 位"
              />
            </div>
          </div>

          {error && (
            <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-5 py-4 text-sm">
              {error}
            </div>
          )}

          <button disabled={loading} type="submit" className="w-full py-4 rounded-full bg-white text-black font-bold text-lg hover:bg-gray-200 transition-colors disabled:opacity-60 disabled:cursor-not-allowed">
            {loading ? '注册中...' : '注册并登录'}
          </button>

          <div className="text-sm text-[#b3b3b3] text-center">
            已有账号？ <Link className="text-[#00c6ff] hover:underline font-semibold" to={`/login?redirect=${encodeURIComponent(redirect)}`}>登录</Link>
          </div>
        </form>
      </div>
    </motion.div>
  );
}

