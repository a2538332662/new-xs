import { 
  ArrowLeft, 
  Send, 
  Sparkles,
  Plus,
  LayoutGrid,
  Bot,
  Settings as SettingsIcon,
  MoreHorizontal,
  Info,
  Brain,
  Square
} from 'lucide-react';
import { motion, AnimatePresence } from 'motion/react';
import { Screen } from '../types';
import { useState, useRef, useEffect, ChangeEvent } from 'react';
import { GoogleGenAI } from "@google/genai";

interface Message {
  role: 'user' | 'model';
  text: string;
  timestamp: Date;
  image?: string;
}

interface AIAssistantProps {
  onNavigate: (screen: Screen) => void;
}

export default function AIAssistant({ onNavigate }: AIAssistantProps) {
  const [messages, setMessages] = useState<Message[]>(() => {
    const saved = localStorage.getItem('clawos_chat_history');
    return saved ? JSON.parse(saved).map((m: any) => ({ ...m, timestamp: new Date(m.timestamp) })) : [
      { role: 'model', text: '你好！我是 ClawOS 智能助手。我可以帮您管理设备、解答疑问或进行创意协作。今天有什么可以帮您的吗？', timestamp: new Date() }
    ];
  });
  const [input, setInput] = useState('');
  const [isTyping, setIsTyping] = useState(false);
  const [selectedImage, setSelectedImage] = useState<string | null>(null);
  const [showMenu, setShowMenu] = useState(false);
  const chatEndRef = useRef<HTMLDivElement>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const abortControllerRef = useRef<AbortController | null>(null);

  useEffect(() => {
    localStorage.setItem('clawos_chat_history', JSON.stringify(messages));
  }, [messages]);

  const scrollToBottom = () => {
    chatEndRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const handleClearHistory = () => {
    const initialMessage: Message = { 
      role: 'model', 
      text: '你好！我是 ClawOS 智能助手。我可以帮您管理设备、解答疑问或进行创意协作。今天有什么可以帮您的吗？', 
      timestamp: new Date() 
    };
    setMessages([initialMessage]);
    setShowMenu(false);
  };

  const handleFileChange = (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      const reader = new FileReader();
      reader.onloadend = () => {
        setSelectedImage(reader.result as string);
      };
      reader.readAsDataURL(file);
    }
  };

  const handleStop = () => {
    if (abortControllerRef.current) {
      abortControllerRef.current.abort();
      setIsTyping(false);
      setMessages(prev => [...prev, { role: 'model', text: '已停止生成。', timestamp: new Date() }]);
    }
  };

  const handleSend = async () => {
    if ((!input.trim() && !selectedImage) || isTyping) return;

    const userMessage = input.trim();
    const currentImage = selectedImage;
    const now = new Date();
    
    setInput('');
    setSelectedImage(null);
    
    setMessages(prev => [...prev, { 
      role: 'user', 
      text: userMessage || (currentImage ? '[图片]' : ''), 
      timestamp: now,
      image: currentImage || undefined
    }]);
    setIsTyping(true);

    abortControllerRef.current = new AbortController();

    try {
      const ai = new GoogleGenAI({ apiKey: process.env.GEMINI_API_KEY });
      
      const parts: any[] = [];
      if (userMessage) parts.push({ text: userMessage });
      if (currentImage) {
        const base64Data = currentImage.split(',')[1];
        const mimeType = currentImage.split(';')[0].split(':')[1];
        parts.push({
          inlineData: {
            data: base64Data,
            mimeType: mimeType
          }
        });
      }

      const response = await ai.models.generateContent({
        model: "gemini-3-flash-preview",
        contents: [
          ...messages.map(m => ({
            role: m.role,
            parts: [{ text: m.text }]
          })),
          { role: 'user', parts: parts }
        ],
      });

      const aiText = response.text || "抱歉，我现在无法回答这个问题。";
      setMessages(prev => [...prev, { role: 'model', text: aiText, timestamp: new Date() }]);
    } catch (error: any) {
      if (error.name === 'AbortError') {
        console.log('Generation aborted');
      } else {
        console.error("AI Error:", error);
        setMessages(prev => [...prev, { role: 'model', text: "连接超时或发生错误，请检查网络后重试。", timestamp: new Date() }]);
      }
    } finally {
      setIsTyping(false);
      abortControllerRef.current = null;
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50/50">
      {/* Header */}
      <header className="fixed top-0 w-full z-50 bg-white/70 backdrop-blur-xl flex items-center justify-between px-6 h-16 max-w-lg mx-auto left-0 right-0 border-b border-slate-200/50">
        <div className="flex items-center gap-3">
          <button 
            onClick={() => onNavigate('dashboard')}
            className="p-2 -ml-2 hover:bg-slate-100 transition-colors active:scale-95 duration-200 rounded-full"
          >
            <ArrowLeft size={20} className="text-slate-600" />
          </button>
          <div className="flex items-center gap-2">
            <div className="w-8 h-8 rounded-lg bg-primary/10 flex items-center justify-center">
              <Sparkles size={16} className="text-primary" />
            </div>
            <div>
              <h1 className="font-headline font-bold text-sm text-on-surface leading-none">ClawOS AI</h1>
              <span className="text-[10px] text-green-500 font-medium">在线</span>
            </div>
          </div>
        </div>
        <button 
          onClick={() => setShowMenu(true)}
          className="p-2 hover:bg-slate-100 transition-colors rounded-full text-slate-400 active:scale-90"
        >
          <MoreHorizontal size={20} />
        </button>
      </header>

      {/* Chat Area */}
      <main className="flex-1 pt-20 pb-44 px-4 max-w-lg mx-auto w-full overflow-y-auto scrollbar-hide">
        <div className="space-y-6">
          <AnimatePresence initial={false}>
            {messages.map((msg, i) => (
              <motion.div
                key={i}
                initial={{ opacity: 0, y: 10, scale: 0.95 }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                className={`flex items-end gap-2 ${msg.role === 'user' ? 'flex-row-reverse' : 'flex-row'}`}
              >
                {msg.role === 'model' && (
                  <div className="w-8 h-8 rounded-full bg-white shadow-sm border border-slate-100 flex items-center justify-center flex-shrink-0 mb-1">
                    <Bot size={16} className="text-primary" />
                  </div>
                )}
                <div className={`max-w-[75%] space-y-1 ${msg.role === 'user' ? 'items-end' : 'items-start'}`}>
                  <div className={`p-4 rounded-2xl shadow-sm ${
                    msg.role === 'user' 
                      ? 'bg-gradient-to-br from-primary to-blue-600 text-white rounded-br-none' 
                      : 'bg-white text-on-surface rounded-bl-none border border-slate-200/50'
                  }`}>
                    {msg.image && (
                      <img 
                        src={msg.image} 
                        alt="Uploaded" 
                        className="max-w-full rounded-lg mb-2 border border-white/20" 
                        referrerPolicy="no-referrer"
                      />
                    )}
                    <p className="text-[13px] leading-relaxed whitespace-pre-wrap">{msg.text}</p>
                  </div>
                  <span className="text-[9px] text-slate-400 px-1">
                    {msg.timestamp.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                  </span>
                </div>
              </motion.div>
            ))}
          </AnimatePresence>

          {isTyping && (
            <motion.div 
              initial={{ opacity: 0, x: -10 }}
              animate={{ opacity: 1, x: 0 }}
              className="flex items-end gap-2"
            >
              <div className="w-8 h-8 rounded-full bg-white shadow-sm border border-slate-100 flex items-center justify-center flex-shrink-0 mb-1">
                <Bot size={16} className="text-primary" />
              </div>
              <div className="bg-white p-4 rounded-2xl rounded-bl-none border border-slate-200/50 shadow-sm">
                <div className="flex gap-1.5">
                  <motion.div 
                    animate={{ scale: [1, 1.2, 1] }} 
                    transition={{ repeat: Infinity, duration: 1 }}
                    className="w-1.5 h-1.5 bg-primary/40 rounded-full"
                  />
                  <motion.div 
                    animate={{ scale: [1, 1.2, 1] }} 
                    transition={{ repeat: Infinity, duration: 1, delay: 0.2 }}
                    className="w-1.5 h-1.5 bg-primary/40 rounded-full"
                  />
                  <motion.div 
                    animate={{ scale: [1, 1.2, 1] }} 
                    transition={{ repeat: Infinity, duration: 1, delay: 0.4 }}
                    className="w-1.5 h-1.5 bg-primary/40 rounded-full"
                  />
                </div>
              </div>
            </motion.div>
          )}
          <div ref={chatEndRef} />
        </div>
      </main>

      {/* Input Area */}
      <div className="fixed bottom-24 left-0 right-0 max-w-lg mx-auto px-4 z-50">
        <div className="bg-white/80 backdrop-blur-2xl rounded-[32px] shadow-2xl shadow-slate-200/50 border border-white p-2 flex flex-col gap-2">
          {/* Image Preview */}
          {selectedImage && (
            <div className="px-4 pt-2 relative">
              <div className="relative w-20 h-20 group">
                <img 
                  src={selectedImage} 
                  alt="Preview" 
                  className="w-full h-full object-cover rounded-xl border border-slate-200" 
                  referrerPolicy="no-referrer"
                />
                <button 
                  onClick={() => setSelectedImage(null)}
                  className="absolute -top-2 -right-2 w-6 h-6 bg-red-500 text-white rounded-full flex items-center justify-center shadow-lg active:scale-90 transition-transform"
                >
                  <Plus size={14} className="rotate-45" />
                </button>
              </div>
            </div>
          )}

          {/* Action Buttons */}
          <div className="flex gap-2 px-2 pt-1">
            <button className="flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-slate-100/50 text-slate-600 text-[11px] font-medium hover:bg-slate-200/50 transition-colors">
              <Info size={14} className="text-primary" />
              <span>状态</span>
            </button>
            <button className="flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-slate-100/50 text-slate-600 text-[11px] font-medium hover:bg-slate-200/50 transition-colors">
              <Brain size={14} className="text-primary" />
              <span>思考</span>
            </button>
            <button 
              onClick={handleStop}
              className={`flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-slate-100/50 text-slate-600 text-[11px] font-medium hover:bg-slate-200/50 transition-colors ${!isTyping && 'opacity-50 cursor-not-allowed'}`}
            >
              <Square size={12} className="text-red-500" fill="currentColor" />
              <span>停止</span>
            </button>
          </div>

          <div className="flex items-center gap-2">
            <input 
              type="file" 
              ref={fileInputRef} 
              onChange={handleFileChange} 
              accept="image/*" 
              className="hidden" 
            />
            <button 
              onClick={() => fileInputRef.current?.click()}
              className="w-10 h-10 rounded-full flex items-center justify-center text-slate-400 hover:bg-slate-100 transition-colors"
            >
              <Plus size={20} />
            </button>
            
            <div className="flex-1 bg-slate-100/50 rounded-2xl px-4 py-2.5">
              <input 
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyPress={(e) => e.key === 'Enter' && handleSend()}
                placeholder="问问 ClawOS..."
                className="w-full bg-transparent outline-none text-on-surface text-[13px] placeholder:text-slate-400"
              />
            </div>

            <button 
              onClick={handleSend}
              disabled={(!input.trim() && !selectedImage) || isTyping}
              className={`w-10 h-10 rounded-full flex items-center justify-center transition-all active:scale-90 ${
                (input.trim() || selectedImage) && !isTyping 
                  ? 'bg-primary text-white shadow-lg shadow-primary/30' 
                  : 'bg-slate-100 text-slate-300'
              }`}
            >
              <Send size={18} />
            </button>
          </div>
        </div>
      </div>

      {/* Bottom Nav */}
      <nav className="fixed bottom-0 left-0 right-0 max-w-lg mx-auto flex justify-around items-center px-4 pt-2 pb-6 bg-white/80 backdrop-blur-xl z-50 rounded-t-3xl shadow-[0_-4px_24px_-4px_rgba(15,23,42,0.06)] border-t border-slate-100">
        <button 
          onClick={() => onNavigate('dashboard')}
          className="flex flex-col items-center justify-center text-slate-400 px-5 py-1.5 hover:text-primary transition-colors active:scale-90 duration-200"
        >
          <LayoutGrid size={24} />
          <span className="font-sans text-[10px] font-medium tracking-wide">设备</span>
        </button>
        <button className="flex flex-col items-center justify-center bg-primary/10 text-primary rounded-2xl px-5 py-1.5 active:scale-90 transition-transform duration-200">
          <Bot size={24} fill="currentColor" />
          <span className="font-sans text-[10px] font-bold tracking-wide">AI助手</span>
        </button>
        <button 
          onClick={() => onNavigate('settings')}
          className="flex flex-col items-center justify-center text-slate-400 px-5 py-1.5 hover:text-primary transition-colors active:scale-90 duration-200"
        >
          <SettingsIcon size={24} />
          <span className="font-sans text-[10px] font-medium tracking-wide">设置</span>
        </button>
      </nav>

      {/* Bottom Sheet Menu */}
      <AnimatePresence>
        {showMenu && (
          <>
            <motion.div 
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => setShowMenu(false)}
              className="fixed inset-0 bg-black/40 z-[60] backdrop-blur-[2px]"
            />
            <motion.div 
              initial={{ y: "100%" }}
              animate={{ y: 0 }}
              exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 25, stiffness: 300 }}
              className="fixed bottom-0 left-0 right-0 max-w-lg mx-auto z-[70] px-4 pb-8"
            >
              <div className="space-y-2">
                <div className="bg-white/90 backdrop-blur-xl rounded-[24px] overflow-hidden shadow-2xl">
                  <div className="px-6 py-5 text-center border-b border-slate-100">
                    <h3 className="text-slate-500 font-bold text-base mb-1">OpenClaw-EE709A</h3>
                    <p className="text-slate-600 font-medium text-sm mb-2">本地会话操作</p>
                    <p className="text-slate-400 text-xs leading-relaxed">仅影响本机缓存，不会删除云端会话历史。</p>
                  </div>
                  <button 
                    onClick={handleClearHistory}
                    className="w-full py-4 text-red-500 font-bold text-lg hover:bg-slate-50 active:bg-slate-100 transition-colors"
                  >
                    删除本地聊天记录
                  </button>
                </div>
                <button 
                  onClick={() => setShowMenu(false)}
                  className="w-full bg-white/90 backdrop-blur-xl py-4 rounded-[24px] text-blue-500 font-bold text-lg shadow-xl active:scale-[0.98] transition-all"
                >
                  取消
                </button>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>
    </div>
  );
}
