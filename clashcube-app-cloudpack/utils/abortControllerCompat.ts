type AbortListener = () => void;

export interface AbortSignalLike {
  aborted: boolean;
  addEventListener?: (type: 'abort', listener: AbortListener) => void;
  removeEventListener?: (type: 'abort', listener: AbortListener) => void;
}

export interface AbortControllerLike {
  signal: AbortSignalLike;
  abort: () => void;
}

class CompatAbortSignal implements AbortSignalLike {
  aborted = false;
  private listeners = new Set<AbortListener>();

  addEventListener(type: 'abort', listener: AbortListener) {
    if (type !== 'abort') return;
    this.listeners.add(listener);
  }

  removeEventListener(type: 'abort', listener: AbortListener) {
    if (type !== 'abort') return;
    this.listeners.delete(listener);
  }

  triggerAbort() {
    if (this.aborted) return;
    this.aborted = true;
    for (const fn of this.listeners) {
      try {
        fn();
      } catch {
        /* ignore listener error */
      }
    }
    this.listeners.clear();
  }
}

class CompatAbortController implements AbortControllerLike {
  signal = new CompatAbortSignal();
  abort() {
    this.signal.triggerAbort();
  }
}

export function createAbortController(): AbortControllerLike {
  const NativeAbortController = (globalThis as unknown as { AbortController?: new () => AbortControllerLike }).AbortController;
  if (typeof NativeAbortController === 'function') {
    return new NativeAbortController();
  }
  return new CompatAbortController();
}
