import React, { useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';

type DelayedLoginLinkProps = {
  to: string;
  className?: string;
  loadingClassName?: string;
  delayMs?: number;
  onBeforeNavigate?: () => void;
  children: React.ReactNode;
  loadingText?: string;
};

export default function DelayedLoginLink({
  to,
  className = '',
  loadingClassName,
  delayMs = 700,
  onBeforeNavigate,
  children,
  loadingText = '加载中...',
}: DelayedLoginLinkProps) {
  const navigate = useNavigate();
  const [pending, setPending] = useState(false);
  const timerRef = useRef<number | null>(null);

  const handleClick = (e: React.MouseEvent<HTMLElement>) => {
    e.preventDefault();
    if (pending) return;
    setPending(true);
    onBeforeNavigate?.();
    timerRef.current = window.setTimeout(() => {
      try {
        navigate(to);
      } catch {
        window.location.assign(to);
      }
    }, delayMs);
  };

  React.useEffect(() => {
    if (!pending) return;
    const watchdog = window.setTimeout(() => {
      // 跳转异常时避免按钮一直停在「加载中」状态
      setPending(false);
    }, delayMs + 1500);
    return () => window.clearTimeout(watchdog);
  }, [pending, delayMs]);

  return (
    <button
      type="button"
      onClick={handleClick}
      disabled={pending}
      className={pending && loadingClassName ? loadingClassName : className}
    >
      {pending ? loadingText : children}
    </button>
  );
}
