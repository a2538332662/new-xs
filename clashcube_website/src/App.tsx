import React, { useState, useEffect } from 'react';
import { BrowserRouter, Routes, Route, Link, useLocation, useNavigate } from 'react-router-dom';
import { motion } from 'motion/react';
import { 
  Cpu, Smartphone, Zap, Globe, Code, Store, 
  ChevronRight, CheckCircle2, XCircle, 
  Menu, X, ShoppingBag, ShieldCheck, Truck, RotateCcw, Box,
  Twitter, Github, MessageCircle, Minus, HelpCircle
} from 'lucide-react';
import Cart from './pages/Cart';
import Checkout from './pages/Checkout';
import Payment from './pages/Payment';
import Login from './pages/Login';
import Register from './pages/Register';
import Orders from './pages/Orders';
import OrderDetail from './pages/OrderDetail';
import DelayedLoginLink from './components/DelayedLoginLink';
import { CartProvider, useCart } from './CartContext';
import { apiFetch, getAuthToken, setAuthToken } from './api/client';

const ScrollToTop = () => {
  const { pathname, hash } = useLocation();

  useEffect(() => {
    if (!hash) {
      window.scrollTo(0, 0);
    } else {
      setTimeout(() => {
        const element = document.getElementById(hash.replace('#', ''));
        if (element) {
          element.scrollIntoView({ behavior: 'smooth' });
        }
      }, 100);
    }
  }, [pathname, hash]);

  return null;
};

const Device3D = ({ color = 'silver' }: { color?: string }) => {
  const isSpaceGray = color === 'spacegray';
  const layers = 35;
  
  const topBg = isSpaceGray ? 'bg-gradient-to-br from-[#333] to-[#111]' : 'bg-gradient-to-br from-[#e5e5ea] to-[#b0b0b5]';
  const edgeBg = isSpaceGray ? 'bg-[#222]' : 'bg-[#a1a1a6]';
  const bottomBg = isSpaceGray ? 'bg-[#111]' : 'bg-[#8e8e93]';

  return (
    <div className="relative w-full aspect-square flex items-center justify-center" style={{ perspective: '1200px' }}>
      {/* Ambient Glow */}
      <motion.div
        animate={{ opacity: [0.1, 0.3, 0.1], scale: [0.8, 1.2, 0.8] }}
        transition={{ duration: 5, repeat: Infinity, ease: "easeInOut" }}
        className={`absolute w-3/4 h-3/4 rounded-full blur-3xl ${isSpaceGray ? 'bg-[#00c6ff]/20' : 'bg-white/10'}`}
      />

      <motion.div 
        initial={{ rotateX: 65, rotateZ: -20, y: 0 }}
        animate={{ 
          rotateZ: [-20, 340],
          y: [-15, 15, -15] 
        }}
        transition={{ 
          rotateZ: { duration: 25, repeat: Infinity, ease: "linear" },
          y: { duration: 5, repeat: Infinity, ease: "easeInOut" }
        }}
        className="relative w-64 h-64 md:w-80 md:h-80"
        style={{ transformStyle: 'preserve-3d' }}
      >
        {/* Floor Shadow */}
        <div 
          className="absolute inset-0 rounded-[3.5rem] bg-[#00c6ff]/10 blur-2xl" 
          style={{ transform: 'translateZ(-80px) scale(0.9)' }}
        />

        {/* Base/Foot */}
        <div 
          className="absolute left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 w-32 h-32 md:w-40 md:h-40 rounded-full bg-[#0a0a0a]"
          style={{ transform: 'translateZ(-18px)' }}
        />

        {/* Main Body Layers */}
        {Array.from({ length: layers }).map((_, i) => {
          const isTop = i === layers - 1;
          const isBottom = i === 0;
          const z = i - (layers / 2);

          return (
            <div
              key={i}
              className={`absolute inset-0 rounded-[3.5rem] ${
                isTop ? topBg : isBottom ? bottomBg : edgeBg
              } ${isTop ? 'border border-white/10' : ''}`}
              style={{
                transform: `translateZ(${z}px)`,
                boxShadow: isTop ? 'inset 0 0 30px rgba(255,255,255,0.1)' : 'none'
              }}
            >
              {isTop && (
                <div className="absolute inset-0 flex items-center justify-center">
                  {/* Logo */}
                  <div className="w-16 h-16 md:w-20 md:h-20 border-2 border-white/10 rounded-2xl flex items-center justify-center opacity-40 mix-blend-overlay">
                    <Box size={40} className={isSpaceGray ? 'text-white' : 'text-black'} />
                  </div>
                  {/* Front Status Light */}
                  <div className="absolute bottom-4 left-1/2 -translate-x-1/2 w-2 h-2 rounded-full bg-[#00c6ff] shadow-[0_0_12px_rgba(0,198,255,0.9)]" />
                </div>
              )}
            </div>
          );
        })}
      </motion.div>
    </div>
  );
};

const Navbar = () => {
  const [isOpen, setIsOpen] = useState(false);
  const { items } = useCart();
  const cartCount = items.reduce((sum, item) => sum + item.quantity, 0);
  const [isAuthed, setIsAuthed] = useState(!!getAuthToken());

  useEffect(() => {
    const onChange = () => setIsAuthed(!!getAuthToken());
    window.addEventListener('storage', onChange);
    window.addEventListener('cc_auth_change' as any, onChange);
    return () => {
      window.removeEventListener('storage', onChange);
      window.removeEventListener('cc_auth_change' as any, onChange);
    };
  }, []);

  const navLinks = [
    { name: '硬件设备', href: '/#hardware' },
    { name: '核心优势', href: '/#features' },
    { name: '云端订阅', href: '/#subscription' },
    { name: '创作者中心', href: '/#creator' },
  ];

  return (
    <nav className="fixed top-0 left-0 right-0 z-50 bg-[#000]/80 backdrop-blur-md border-b border-white/10">
      <div className="max-w-6xl mx-auto px-6 h-20 flex items-center justify-between">
        <Link to="/" className="flex items-center gap-2 text-white hover:opacity-80 transition-opacity">
          <Box size={24} className="text-[#00c6ff]" />
          <span className="text-xl font-bold tracking-tight">ClashCube</span>
        </Link>
        
        <div className="hidden md:flex items-center gap-12 text-sm font-semibold text-[#b3b3b3]">
          {navLinks.map(link => (
            <a key={link.name} href={link.href} className="hover:text-white transition-colors">{link.name}</a>
          ))}
        </div>

        <div className="hidden md:flex items-center gap-4">
          <Link to="/orders" className="text-sm font-semibold text-[#b3b3b3] hover:text-white transition-colors">
            订单
          </Link>
          <Link to="/cart" className="relative text-white hover:text-[#00c6ff] transition-colors mr-4">
            <ShoppingBag size={24} />
            {cartCount > 0 && (
              <span className="absolute -top-2 -right-2 bg-[#00c6ff] text-black text-[10px] font-bold w-5 h-5 rounded-full flex items-center justify-center">
                {cartCount}
              </span>
            )}
          </Link>
          {isAuthed ? (
            <button
              type="button"
              onClick={() => setAuthToken(null)}
              className="px-5 py-2.5 text-sm font-semibold rounded-full bg-[#111] border border-white/20 text-white hover:bg-[#222] transition-colors"
            >
              退出
            </button>
          ) : (
            <DelayedLoginLink
              to="/login"
              className="px-5 py-2.5 text-sm font-semibold rounded-full bg-[#111] border border-white/20 text-white hover:bg-[#222] transition-colors"
              loadingClassName="px-5 py-2.5 text-sm font-semibold rounded-full bg-[#1b1b1b] border border-white/20 text-white transition-colors opacity-90 cursor-not-allowed"
            >
              登录
            </DelayedLoginLink>
          )}
          <Link to="/purchase" className="px-6 py-2.5 text-sm font-semibold rounded-full bg-white text-black hover:bg-gray-200 transition-colors">
            购买
          </Link>
        </div>

        <button className="md:hidden text-white" onClick={() => setIsOpen(!isOpen)}>
          {isOpen ? <X size={24} /> : <Menu size={24} />}
        </button>
      </div>

      {/* Mobile menu */}
      {isOpen && (
        <div className="md:hidden absolute top-20 left-0 right-0 bg-[#111] border-b border-white/10 p-6 flex flex-col gap-4 shadow-2xl">
          {navLinks.map(link => (
            <a key={link.name} href={link.href} onClick={() => setIsOpen(false)} className="text-[#b3b3b3] hover:text-white font-semibold text-lg border-b border-white/5 pb-3">{link.name}</a>
          ))}
          <Link to="/purchase" onClick={() => setIsOpen(false)} className="w-full py-3 mt-2 rounded-xl bg-white text-black font-semibold text-center">
            购买
          </Link>
          <Link to="/orders" onClick={() => setIsOpen(false)} className="w-full py-3 rounded-xl bg-[#222] text-white font-semibold text-center border border-white/10">
            我的订单
          </Link>
          {isAuthed ? (
            <button
              type="button"
              onClick={() => { setAuthToken(null); setIsOpen(false); }}
              className="w-full py-3 rounded-xl bg-[#111] text-white font-semibold text-center border border-white/10"
            >
              退出
            </button>
          ) : (
            <DelayedLoginLink
              to="/login"
              onBeforeNavigate={() => setIsOpen(false)}
              className="w-full py-3 rounded-xl bg-[#111] text-white font-semibold text-center border border-white/10"
              loadingClassName="w-full py-3 rounded-xl bg-[#1b1b1b] text-white font-semibold text-center border border-white/10 opacity-90 cursor-not-allowed"
            >
              登录
            </DelayedLoginLink>
          )}
        </div>
      )}
    </nav>
  );
};

const Hero = () => {
  return (
    <section id="hardware" className="relative min-h-screen flex items-center justify-center overflow-hidden bg-[#000] pt-20">
      {/* Background 3D Device */}
      <div className="absolute inset-0 flex items-center justify-center z-0 pointer-events-none mt-40 md:mt-56">
        <motion.div 
          initial={{ opacity: 0, scale: 0.8 }}
          animate={{ opacity: 1, scale: 1.5 }}
          transition={{ duration: 1.5, ease: [0.16, 1, 0.3, 1] }}
        >
          <Device3D color="spacegray" />
        </motion.div>
      </div>

      {/* Foreground Content */}
      <div className="relative z-10 max-w-7xl mx-auto px-6 text-center mt-[-15vh] md:mt-[-20vh]">
        <motion.div 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.8, ease: [0.16, 1, 0.3, 1] }}
          className="flex flex-col items-center"
        >
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/10 border border-white/20 text-[#00c6ff] text-sm font-semibold mb-6 backdrop-blur-md">
            <span className="relative flex h-2 w-2">
              <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-[#00c6ff] opacity-75"></span>
              <span className="relative inline-flex rounded-full h-2 w-2 bg-[#00c6ff]"></span>
            </span>
            全新发布
          </div>
          <h1 className="text-6xl md:text-[8rem] font-bold tracking-tighter mb-4 text-white drop-shadow-2xl leading-none">
            ClashCube
          </h1>
          <p className="text-3xl md:text-5xl font-semibold tracking-tight text-white mb-8 drop-shadow-lg">
            超乎想象的强大。
          </p>
          
          <p className="text-lg md:text-xl text-[#b3b3b3] font-medium leading-relaxed max-w-2xl mx-auto mb-10 drop-shadow-md">
            克拉魔方，你的私人桌面级 AI 终端。一键无缝接入手机，随时随地发送指令，轻松掌控数字生活。
          </p>

          <div className="flex flex-wrap items-center justify-center gap-6">
            <Link to="/purchase" className="px-8 py-4 rounded-full bg-white text-black font-bold hover:bg-gray-200 transition-all text-lg shadow-[0_0_40px_rgba(255,255,255,0.3)] hover:shadow-[0_0_60px_rgba(255,255,255,0.5)] hover:-translate-y-1 transform duration-300">
              立即购买
            </Link>
            <a href="#features" className="px-8 py-4 rounded-full bg-[#111] border border-white/20 text-white font-bold hover:bg-[#222] transition-all text-lg flex items-center gap-2 shadow-lg hover:shadow-xl hover:-translate-y-1 transform duration-300">
              进一步了解 <ChevronRight size={18} />
            </a>
          </div>
        </motion.div>
      </div>
    </section>
  );
};

const Features = () => {
  return (
    <section id="features" className="py-24 bg-[#000] border-t border-white/10">
      <div className="max-w-7xl mx-auto px-6">
        <div className="text-center mb-16">
          <h2 className="text-4xl md:text-6xl font-bold tracking-tighter mb-6 text-white">浑然一体的体验。</h2>
          <p className="text-xl text-[#b3b3b3] font-medium">ClashCube 将强大的硬件与直观的软件完美结合。</p>
        </div>

        {/* Bento Grid */}
        <div className="grid md:grid-cols-2 lg:grid-cols-3 gap-6 mb-16">
          <div className="bg-[#111] border border-white/10 rounded-[2rem] p-10 lg:col-span-2 flex flex-col justify-between overflow-hidden relative group hover:border-white/20 transition-colors">
            <div className="relative z-10">
              <Cpu className="text-[#00c6ff] mb-6" size={40}/>
              <h3 className="text-3xl font-bold tracking-tight mb-4 text-white">芯片。强得离谱。</h3>
              <p className="text-[#b3b3b3] text-lg max-w-md">搭载定制 AI 芯片，本地处理复杂指令，保护隐私的同时提供极速响应。</p>
            </div>
            <div className="absolute right-0 bottom-0 w-64 h-64 bg-gradient-to-br from-[#00c6ff]/20 to-transparent rounded-tl-full opacity-50 transform translate-x-10 translate-y-10 group-hover:scale-105 transition-transform duration-700"></div>
          </div>

          <div className="bg-[#111] border border-white/10 rounded-[2rem] p-10 flex flex-col justify-between hover:border-white/20 transition-colors">
            <div>
              <Smartphone className="text-[#00c6ff] mb-6" size={40}/>
              <h3 className="text-3xl font-bold tracking-tight mb-4 text-white">连接。一触即发。</h3>
              <p className="text-[#b3b3b3] text-lg">手机扫码即刻接入。直观的移动端 UI，随时下达复杂任务。</p>
            </div>
          </div>

          <div className="bg-[#111] border border-white/10 rounded-[2rem] p-10 flex flex-col justify-between hover:border-white/20 transition-colors">
            <div>
              <Globe className="text-[#00c6ff] mb-6" size={40}/>
              <h3 className="text-3xl font-bold tracking-tight mb-4 text-white">生态。无所不能。</h3>
              <p className="text-[#b3b3b3] text-lg">从智能家居到工作流自动化，触达并控制一切。</p>
            </div>
          </div>

          <div className="bg-gradient-to-br from-[#111] to-[#000] border border-white/10 text-white rounded-[2rem] p-10 lg:col-span-2 flex flex-col justify-between hover:border-white/20 transition-colors relative overflow-hidden">
            <div className="absolute inset-0 bg-[url('https://www.transparenttextures.com/patterns/cubes.png')] opacity-5"></div>
            <div className="relative z-10">
              <h3 className="text-3xl font-bold tracking-tight mb-4 text-white">CubeOS。</h3>
              <p className="text-[#b3b3b3] text-lg max-w-md mb-8">专为 AI 打造的操作系统。支持多步骤、跨应用自动化，彻底告别传统智能音箱的单次简单问答。</p>
            </div>
            <div className="flex items-center gap-6 text-sm font-semibold relative z-10">
              <span className="flex items-center gap-2"><CheckCircle2 size={20} className="text-[#00c6ff]" /> 本地算力优先</span>
              <span className="flex items-center gap-2"><CheckCircle2 size={20} className="text-[#00c6ff]" /> 数据不出门</span>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};

const Subscription = () => {
  return (
    <section id="subscription" className="py-24 bg-[#000] border-t border-white/10">
      <div className="max-w-6xl mx-auto px-6">
        <div className="text-center mb-16">
          <h2 className="text-4xl md:text-6xl font-bold tracking-tighter mb-6 text-white">ClashCube Cloud.</h2>
          <p className="text-xl text-[#b3b3b3] font-medium max-w-2xl mx-auto">没有硬件？同样精彩。采用订阅模式，直接在手机上接入云端大脑，随时随地释放 AI 潜能。</p>
        </div>

        {/* Pricing Cards */}
        <div className="grid md:grid-cols-3 gap-6 mb-24">
          {/* Basic */}
          <div className="bg-[#111] border border-white/10 rounded-[2rem] p-10 flex flex-col hover:border-white/20 transition-colors">
            <h3 className="text-2xl font-bold mb-2 text-white">基础版</h3>
            <p className="text-[#b3b3b3] mb-8 h-12">适合初次体验的用户，满足日常轻量级需求。</p>
            <div className="text-5xl font-bold tracking-tight mb-8 text-white">免费</div>
            <ul className="space-y-4 mb-10 flex-1">
              {['每日 50 次云端指令', '访问基础 Skills 库', '标准响应速度', '社区支持'].map((item, i) => (
                <li key={i} className="flex items-center gap-3 text-white font-medium">
                  <CheckCircle2 size={20} className="text-[#555] shrink-0" /> 
                  <span>{item}</span>
                </li>
              ))}
            </ul>
            <button className="w-full py-3 rounded-full bg-[#222] text-white font-bold hover:bg-[#333] transition-colors mt-auto border border-white/10">
              免费开始
            </button>
          </div>

          {/* Pro */}
          <div className="bg-[#111] border-2 border-[#00c6ff] rounded-[2rem] p-10 relative flex flex-col transform md:-translate-y-4 shadow-[0_0_30px_rgba(0,198,255,0.15)]">
            <div className="absolute top-0 right-10 transform -translate-y-1/2 bg-[#00c6ff] text-black text-xs font-bold px-4 py-1.5 rounded-full">
              推荐
            </div>
            <h3 className="text-2xl font-bold mb-2 text-white">Pro 版</h3>
            <p className="text-[#b3b3b3] mb-8 h-12">解锁全部潜能，为重度用户和极客量身打造。</p>
            <div className="text-5xl font-bold tracking-tight mb-8 flex items-baseline gap-1 text-white">
              ¥68 <span className="text-lg text-[#b3b3b3] font-medium">/ 月</span>
            </div>
            <ul className="space-y-4 mb-10 flex-1">
              {['无限次云端指令', '访问所有高级 Skills', '极速专属计算通道', '支持自定义复杂工作流', '优先客服支持'].map((item, i) => (
                <li key={i} className="flex items-center gap-3 text-white font-medium">
                  <CheckCircle2 size={20} className="text-[#00c6ff] shrink-0" /> 
                  <span>{item}</span>
                </li>
              ))}
            </ul>
            <button className="w-full py-3 rounded-full bg-[#00c6ff] text-black font-bold hover:bg-[#00b0e6] transition-colors mt-auto shadow-[0_0_20px_rgba(0,198,255,0.3)]">
              立即订阅
            </button>
          </div>

          {/* Max / Team */}
          <div className="bg-[#111] border border-white/10 rounded-[2rem] p-10 flex flex-col hover:border-white/20 transition-colors">
            <h3 className="text-2xl font-bold mb-2 text-white">团队版</h3>
            <p className="text-[#b3b3b3] mb-8 h-12">专为小型工作室和企业团队设计的协作方案。</p>
            <div className="text-5xl font-bold tracking-tight mb-8 flex items-baseline gap-1 text-white">
              ¥198 <span className="text-lg text-[#b3b3b3] font-medium">/ 月</span>
            </div>
            <ul className="space-y-4 mb-10 flex-1">
              {['包含 5 个 Pro 账号', '团队共享 Skills 库', '企业级 API 接入', '多设备协同管理', '1对1 专属技术支持'].map((item, i) => (
                <li key={i} className="flex items-center gap-3 text-white font-medium">
                  <CheckCircle2 size={20} className="text-[#555] shrink-0" /> 
                  <span>{item}</span>
                </li>
              ))}
            </ul>
            <button className="w-full py-3 rounded-full bg-white text-black font-bold hover:bg-gray-200 transition-colors mt-auto">
              联系销售
            </button>
          </div>
        </div>

        {/* Feature Comparison Table */}
        <div className="mt-20 hidden md:block">
          <h3 className="text-3xl font-bold tracking-tight mb-10 text-center text-white">功能详细对比</h3>
          <div className="overflow-x-auto bg-[#111] rounded-[2rem] border border-white/10 p-8">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-white/10">
                  <th className="py-4 px-6 font-semibold text-[#b3b3b3] w-1/4">核心功能</th>
                  <th className="py-4 px-6 font-bold text-white w-1/4 text-center">基础版</th>
                  <th className="py-4 px-6 font-bold text-[#00c6ff] w-1/4 text-center">Pro 版</th>
                  <th className="py-4 px-6 font-bold text-white w-1/4 text-center">团队版</th>
                </tr>
              </thead>
              <tbody className="text-sm">
                {[
                  { feature: '云端指令额度', basic: '50次 / 天', pro: '无限次', team: '无限次 (团队共享)' },
                  { feature: 'AI 模型推理速度', basic: '标准', pro: '极速 (专属通道)', team: '极速 (最高优先级)' },
                  { feature: 'Skills 市场权限', basic: '仅限免费 Skills', pro: '解锁全部高级 Skills', team: '解锁全部 + 团队私有库' },
                  { feature: '多步骤工作流定制', basic: <Minus className="mx-auto text-[#555]" size={20}/>, pro: <CheckCircle2 className="mx-auto text-white" size={20}/>, team: <CheckCircle2 className="mx-auto text-white" size={20}/> },
                  { feature: 'API 外部调用', basic: <Minus className="mx-auto text-[#555]" size={20}/>, pro: <Minus className="mx-auto text-[#555]" size={20}/>, team: <CheckCircle2 className="mx-auto text-white" size={20}/> },
                  { feature: '技术支持', basic: '社区论坛', pro: '优先邮件支持', team: '7x24小时 1对1 专线' },
                ].map((row, i) => (
                  <tr key={i} className="border-b border-white/5 hover:bg-white/5 transition-colors">
                    <td className="py-5 px-6 font-medium text-white">{row.feature}</td>
                    <td className="py-5 px-6 text-center text-[#b3b3b3]">{row.basic}</td>
                    <td className="py-5 px-6 text-center text-white font-semibold">{row.pro}</td>
                    <td className="py-5 px-6 text-center text-[#b3b3b3]">{row.team}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* FAQ Section */}
        <div className="mt-24 max-w-3xl mx-auto">
          <h3 className="text-3xl font-bold tracking-tight mb-10 text-center text-white">常见问题</h3>
          <div className="space-y-6">
            {[
              { q: '如果我没有购买 ClashCube 硬件，可以订阅 Cloud 服务吗？', a: '完全可以。ClashCube Cloud 是独立的云端服务，您只需下载我们的手机 App，即可通过订阅直接接入云端大脑，体验强大的 AI 自动化功能。' },
              { q: 'Pro 版的“极速专属计算通道”有什么区别？', a: '基础版用户共享公共计算资源，在高峰期可能会有排队延迟。而 Pro 版用户独享高性能 GPU 集群通道，指令响应时间缩短至毫秒级，体验如丝般顺滑。' },
              { q: '团队版如何管理成员？', a: '订阅团队版后，您将获得一个管理员控制台。您可以邀请最多 4 名成员加入，统一管理账单，并共享团队专属的内部 Skills 库和工作流。' }
            ].map((faq, i) => (
              <div key={i} className="bg-[#111] border border-white/10 rounded-2xl p-6 hover:border-white/20 transition-colors">
                <h4 className="font-bold text-lg text-white mb-3 flex items-start gap-3">
                  <HelpCircle className="text-[#00c6ff] shrink-0 mt-1" size={20} />
                  {faq.q}
                </h4>
                <p className="text-[#b3b3b3] leading-relaxed ml-8">{faq.a}</p>
              </div>
            ))}
          </div>
        </div>

      </div>
    </section>
  );
};

const CreatorCenter = () => {
  return (
    <section id="creator" className="py-24 bg-[#000] border-t border-white/10">
      <div className="max-w-7xl mx-auto px-6">
        <div className="grid md:grid-cols-2 gap-16 items-center">
          <div>
            <h2 className="text-4xl md:text-6xl font-bold tracking-tighter mb-6 text-white">
              开发者。<br/>创造无限可能。
            </h2>
            <p className="text-[#b3b3b3] text-xl mb-10 font-medium leading-relaxed">
              ClashCube 拥有强大的开放生态。利用我们的低代码平台或原生 SDK，创建实用的 Skills。将应用上架到市场，获取丰厚分成。
            </p>
            
            <div className="space-y-8 mb-10">
              <div className="flex gap-5">
                <div className="w-12 h-12 rounded-full bg-[#111] border border-white/10 flex items-center justify-center shrink-0">
                  <Code className="text-[#00c6ff]" />
                </div>
                <div>
                  <h4 className="text-white font-bold text-lg mb-1">极简开发体验</h4>
                  <p className="text-[#b3b3b3]">提供完善的 API 文档和可视化编排工具，5分钟即可完成一个基础 Skill。</p>
                </div>
              </div>
              <div className="flex gap-5">
                <div className="w-12 h-12 rounded-full bg-[#111] border border-white/10 flex items-center justify-center shrink-0">
                  <Store className="text-[#00c6ff]" />
                </div>
                <div>
                  <h4 className="text-white font-bold text-lg mb-1">一键发布与变现</h4>
                  <p className="text-[#b3b3b3]">提交审核后即刻上架全球市场，支持买断制与订阅制，最高享受 80% 收益分成。</p>
                </div>
              </div>
            </div>

            <a href="#" className="text-[#00c6ff] font-bold hover:underline transition-colors text-lg flex items-center gap-1">
              加入创作者计划 <ChevronRight size={16} />
            </a>
          </div>

          <div className="bg-[#111] rounded-[2rem] p-8 border border-white/10">
            <div className="flex items-center justify-between mb-8">
              <h3 className="font-bold text-xl text-white">热门 Skills</h3>
              <span className="text-sm text-[#00c6ff] cursor-pointer hover:underline font-semibold">查看全部</span>
            </div>
            <div className="space-y-4">
              {[
                { name: "智能推文助手", author: "CryptoNinja", price: "¥9.9", icon: "🐦" },
                { name: "自动化交易监控", author: "QuantPro", price: "¥29.9/月", icon: "📈" },
                { name: "全屋灯光律动", author: "SmartHome", price: "免费", icon: "💡" },
              ].map((skill, i) => (
                <div key={i} className="flex items-center justify-between p-4 rounded-2xl bg-[#222] border border-white/5 hover:border-white/20 transition-colors cursor-pointer">
                  <div className="flex items-center gap-4">
                    <div className="w-12 h-12 rounded-xl bg-[#333] flex items-center justify-center text-2xl">
                      {skill.icon}
                    </div>
                    <div>
                      <div className="font-bold text-white">{skill.name}</div>
                      <div className="text-sm text-[#b3b3b3]">{skill.author}</div>
                    </div>
                  </div>
                  <div className="text-sm font-bold text-white">{skill.price}</div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};

const PurchasePage = () => {
  const [color, setColor] = useState('spacegray');
  const [storage, setStorage] = useState('512');
  const { addToCart } = useCart();
  const navigate = useNavigate();
  const [priceCents, setPriceCents] = useState<number | null>(null);
  const [skuId, setSkuId] = useState<number | null>(null);

  useEffect(() => {
    let cancelled = false;

    (async () => {
      type Sku = {
        id: number;
        skuCode: string;
        name: string;
        color: string;
        storage: string;
        priceCents: number;
        currency: string;
        active: boolean;
      };

      const skus = await apiFetch<Sku[]>('/api/skus');
      const wantStorage = storage === '512' ? '512' : '1tb';
      const sku = skus.find(s => s.active && s.color === color && s.storage === wantStorage);
      if (!sku) throw new Error('SKU not found');
      if (!cancelled) {
        setPriceCents(sku.priceCents);
        setSkuId(sku.id);
      }
    })().catch(() => {
      if (!cancelled) {
        setPriceCents(null);
        setSkuId(null);
      }
    });

    return () => {
      cancelled = true;
    };
  }, [color, storage]);

  const priceNum = priceCents == null ? (storage === '512' ? 2499 : 3299) : Math.round(priceCents / 100);
  const price = priceNum.toLocaleString();

  const handleAddToCart = () => {
    addToCart({
      id: `clashcube-${color}-${storage}`,
      skuId: skuId ?? undefined,
      name: 'ClashCube',
      color,
      storage,
      price: priceNum,
      quantity: 1
    });
    navigate('/cart');
  };

  return (
    <motion.div 
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      className="bg-[#000] min-h-screen text-white"
    >
      {/* Sticky Header */}
      <div className="sticky top-20 z-40 bg-[#000]/80 backdrop-blur-md border-b border-white/10 py-4">
        <div className="max-w-5xl mx-auto px-6 flex items-center justify-between">
          <h1 className="text-xl font-bold tracking-tight">购买 ClashCube</h1>
          <div className="text-xl font-bold tracking-tight">RMB {price} 起</div>
        </div>
      </div>

      <div className="max-w-5xl mx-auto px-6 py-12">
        <div className="grid md:grid-cols-2 gap-16 lg:gap-24">
          {/* Left: Product Image (Sticky) */}
          <div className="md:sticky md:top-40 h-fit">
            <div className="aspect-square bg-[#111] border border-white/10 rounded-[2rem] flex items-center justify-center overflow-hidden">
              <Device3D color={color} />
            </div>
            <div className="text-center mt-6 text-[#b3b3b3] text-sm font-semibold">
              {color === 'silver' ? '银色' : '深空灰色'}
            </div>
          </div>

          {/* Right: Product Details */}
          <div className="flex flex-col pt-8">
            <h2 className="text-4xl font-bold tracking-tighter mb-2">选择外观。</h2>
            <p className="text-[#b3b3b3] mb-8 font-medium">哪款颜色最惹人喜爱？</p>
            
            <div className="space-y-8 mb-12">
              {/* Color Selection */}
              <div className="grid grid-cols-2 gap-4">
                <button 
                  onClick={() => setColor('silver')}
                  className={`flex flex-col items-center justify-center gap-3 p-6 rounded-2xl border-2 transition-all ${color === 'silver' ? 'border-[#00c6ff] bg-[#111]' : 'border-white/10 bg-[#111] hover:border-white/30'}`}
                >
                  <div className="w-8 h-8 rounded-full bg-gradient-to-br from-gray-200 to-gray-400 border border-gray-300 shadow-inner"></div>
                  <span className="font-bold text-white">银色</span>
                </button>
                <button 
                  onClick={() => setColor('spacegray')}
                  className={`flex flex-col items-center justify-center gap-3 p-6 rounded-2xl border-2 transition-all ${color === 'spacegray' ? 'border-[#00c6ff] bg-[#111]' : 'border-white/10 bg-[#111] hover:border-white/30'}`}
                >
                  <div className="w-8 h-8 rounded-full bg-gradient-to-br from-gray-700 to-gray-900 border border-gray-600 shadow-inner"></div>
                  <span className="font-bold text-white">深空灰色</span>
                </button>
              </div>
            </div>

            <h2 className="text-4xl font-bold tracking-tighter mb-2">选择存储容量。</h2>
            <p className="text-[#b3b3b3] mb-8 font-medium">你需要多少空间？</p>

            <div className="space-y-8 mb-12">
              {/* Storage Selection */}
              <div className="grid grid-cols-1 gap-4">
                <button 
                  onClick={() => setStorage('512')}
                  className={`flex items-center justify-between p-6 rounded-2xl border-2 transition-all ${storage === '512' ? 'border-[#00c6ff] bg-[#111]' : 'border-white/10 bg-[#111] hover:border-white/30'}`}
                >
                  <div className="text-left">
                    <div className="font-bold text-xl text-white">16GB + 512GB</div>
                    <div className="text-sm text-[#b3b3b3] mt-1">标准算力版</div>
                  </div>
                  <div className="text-lg font-bold">RMB 2,499</div>
                </button>
                <button 
                  onClick={() => setStorage('1tb')}
                  className={`flex items-center justify-between p-6 rounded-2xl border-2 transition-all ${storage === '1tb' ? 'border-[#00c6ff] bg-[#111]' : 'border-white/10 bg-[#111] hover:border-white/30'}`}
                >
                  <div className="text-left">
                    <div className="font-bold text-xl text-white">32GB + 1TB</div>
                    <div className="text-sm text-[#b3b3b3] mt-1">Pro 极速算力版</div>
                  </div>
                  <div className="text-lg font-bold">RMB 3,299</div>
                </button>
              </div>
            </div>

            {/* Services */}
            <div className="bg-[#111] border border-white/10 rounded-2xl p-6 mb-10">
              <h4 className="font-bold mb-4 text-white">ClashCube 专属服务</h4>
              <div className="space-y-3 text-sm text-[#b3b3b3] font-medium">
                <div className="flex items-center gap-3"><Truck size={18} className="text-[#00c6ff]" /> 免费送货。顺丰速运。</div>
                <div className="flex items-center gap-3"><RotateCcw size={18} className="text-[#00c6ff]" /> 14 天无理由退换。</div>
                <div className="flex items-center gap-3"><ShieldCheck size={18} className="text-[#00c6ff]" /> 1 年有限保修服务。</div>
              </div>
            </div>

            {/* Actions */}
            <div className="flex flex-col gap-4">
              <button onClick={handleAddToCart} className="w-full py-4 rounded-xl bg-[#00c6ff] text-black font-bold text-lg hover:bg-[#00b0e6] transition-colors shadow-[0_0_20px_rgba(0,198,255,0.3)]">
                添加至购物袋
              </button>
            </div>
          </div>
        </div>
      </div>
    </motion.div>
  );
};

const Footer = () => {
  return (
    <footer className="bg-[#000] py-16 border-t border-white/10 text-white">
      <div className="max-w-6xl mx-auto px-6">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-8 mb-16">
          <div>
            <h4 className="font-bold mb-6 text-sm text-white">选购及了解</h4>
            <ul className="space-y-3 text-sm text-[#b3b3b3] font-medium">
              <li><Link to="/purchase" className="hover:text-white transition-colors">ClashCube</Link></li>
              <li><a href="/#subscription" className="hover:text-white transition-colors">ClashCube Cloud</a></li>
              <li><a href="#" className="hover:text-white transition-colors">配件</a></li>
            </ul>
          </div>

          <div>
            <h4 className="font-bold mb-6 text-sm text-white">开发者</h4>
            <ul className="space-y-3 text-sm text-[#b3b3b3] font-medium">
              <li><a href="/#creator" className="hover:text-white transition-colors">创作者中心</a></li>
              <li><a href="#" className="hover:text-white transition-colors">Skills 市场</a></li>
              <li><a href="#" className="hover:text-white transition-colors">API 文档</a></li>
            </ul>
          </div>

          <div>
            <h4 className="font-bold mb-6 text-sm text-white">关于 ClashCube</h4>
            <ul className="space-y-3 text-sm text-[#b3b3b3] font-medium">
              <li><a href="#" className="hover:text-white transition-colors">公司资讯</a></li>
              <li><a href="#" className="hover:text-white transition-colors">职业发展</a></li>
              <li><a href="#" className="hover:text-white transition-colors">隐私政策</a></li>
            </ul>
          </div>

          <div>
            <h4 className="font-bold mb-6 text-sm text-white">联系我们</h4>
            <div className="flex items-center gap-5 text-[#b3b3b3]">
              <a href="#" className="hover:text-white transition-colors"><Twitter size={20} /></a>
              <a href="#" className="hover:text-white transition-colors"><Github size={20} /></a>
              <a href="#" className="hover:text-white transition-colors"><MessageCircle size={20} /></a>
            </div>
          </div>
        </div>
        
        <div className="pt-8 border-t border-white/10 flex flex-col md:flex-row items-center justify-between gap-4 text-sm text-[#b3b3b3] font-medium">
          <p>Copyright © 2026 ClashCube Inc. 保留所有权利。</p>
          <div className="flex gap-6">
            <a href="#" className="hover:text-white transition-colors">隐私政策</a>
            <span className="w-px h-4 bg-white/20"></span>
            <a href="#" className="hover:text-white transition-colors">使用条款</a>
            <span className="w-px h-4 bg-white/20"></span>
            <a href="#" className="hover:text-white transition-colors">销售政策</a>
          </div>
        </div>
      </div>
    </footer>
  );
};

const HomePage = () => (
  <main>
    <Hero />
    <Features />
    <Subscription />
    <CreatorCenter />
  </main>
);

export default function App() {
  return (
    <CartProvider>
      <BrowserRouter>
        <ScrollToTop />
        <div className="min-h-screen bg-[#000] text-white font-sans selection:bg-[#00c6ff]/30">
          <Navbar />
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/purchase" element={<PurchasePage />} />
            <Route path="/cart" element={<Cart />} />
            <Route path="/checkout" element={<Checkout />} />
            <Route path="/payment" element={<Payment />} />
            <Route path="/login" element={<Login />} />
            <Route path="/register" element={<Register />} />
            <Route path="/orders" element={<Orders />} />
            <Route path="/order/:id" element={<OrderDetail />} />
          </Routes>
          <Footer />
        </div>
      </BrowserRouter>
    </CartProvider>
  );
}
