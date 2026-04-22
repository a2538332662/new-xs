import { getApiBaseUrl } from '@/config/api';
import { getStoredBearerToken } from '@/utils/authToken';
import type { AbortSignalLike } from '@/utils/abortControllerCompat';

/** 小龙虾等多模态回复里的附件 */
export interface ChatAttachmentPayload {
  media_id?: string;
  media_type?: string;
  mime_type?: string;
  preview_url?: string;
  thumbnail_url?: string | null;
  local_path?: string | null;
  file_size?: number;
  error_code?: string | null;
  error_message?: string | null;
}

/** SSE `chat_reply` 归一化后的载荷（内部统一用 snake_case 与文档一致） */
export interface ChatReplyPayload {
  session_id?: string;
  role?: string;
  name?: string;
  text?: string;
  msg_id?: string;
  request_msg_id?: string;
  chunk_seq?: number;
  is_final?: boolean;
  is_end?: boolean;
  finish_reason?: string | null;
  error_code?: string | null;
  error_message?: string | null;
  attachments?: ChatAttachmentPayload[] | null;
}

/** 与联调面板一致：长连接上多轮对话；短连接仅收一轮（本地 mock / 小程序整包） */
export interface ChatStreamOptions {
  longLived?: boolean;
  /** 每轮 `data:done`（一轮 assistant 回复结束） */
  onRoundDone?: () => void;
  /** 首包 `data:connected` */
  onConnected?: () => void;
  /** Debug hook: raw SSE line */
  onRawLine?: (line: string) => void;
  /** Debug hook: transport path */
  onTransport?: (transport: 'fetch' | 'app-plus-xhr' | 'uni-request') => void;
}

interface LineHooks {
  onPayload: (p: ChatReplyPayload) => void;
  onRoundDone?: () => void;
  onConnected?: () => void;
  onRawLine?: (line: string) => void;
}

interface ParseCtx {
  longLived: boolean;
  stopAfterRound: { v: boolean };
  lastEvent: string;
}

function createParseCtx(longLived: boolean): ParseCtx {
  return { longLived, stopAfterRound: { v: false }, lastEvent: '' };
}

function processSseTextChunk(
  chunk: string,
  hooks: LineHooks,
  ctx: ParseCtx,
  state: { buf: string }
) {
  if (!chunk) return;
  state.buf += chunk;
  const parts = state.buf.split(/\r?\n/);
  state.buf = parts.pop() || '';
  for (const line of parts) {
    processLine(line, hooks, ctx);
    if (!ctx.longLived && ctx.stopAfterRound.v) break;
  }
}

function trimLine(line: string): string {
  return line.replace(/^\uFEFF/, '').trimEnd();
}

function parseDataPayload(line: string): string | null {
  const t = trimLine(line);
  if (!t.startsWith('data:')) return null;
  return t.slice(5).trimStart();
}

function pickStr(o: Record<string, unknown>, ...keys: string[]): string | undefined {
  for (const k of keys) {
    const v = o[k];
    if (typeof v === 'string' && v.length) return v;
  }
  return undefined;
}

function pickNum(o: Record<string, unknown>, ...keys: string[]): number | undefined {
  for (const k of keys) {
    const v = o[k];
    if (typeof v === 'number' && Number.isFinite(v)) return v;
    if (typeof v === 'string' && v.trim() !== '') {
      const n = Number(v);
      if (Number.isFinite(n)) return n;
    }
  }
  return undefined;
}

function pickBool(o: Record<string, unknown>, ...keys: string[]): boolean | undefined {
  for (const k of keys) {
    const v = o[k];
    if (typeof v === 'boolean') return v;
    if (typeof v === 'string') {
      const s = v.trim().toLowerCase();
      if (s === 'true') return true;
      if (s === 'false') return false;
    }
  }
  return undefined;
}

function normalizeAttachments(raw: Record<string, unknown>): ChatAttachmentPayload[] | undefined {
  const a = raw.attachments;
  if (a == null) return undefined;
  if (!Array.isArray(a)) return undefined;
  const out: ChatAttachmentPayload[] = [];
  for (const item of a) {
    if (!item || typeof item !== 'object') continue;
    const o = item as Record<string, unknown>;
    out.push({
      media_id: pickStr(o, 'media_id', 'mediaId'),
      media_type: pickStr(o, 'media_type', 'mediaType'),
      mime_type: pickStr(o, 'mime_type', 'mimeType'),
      preview_url: pickStr(o, 'preview_url', 'previewUrl'),
      thumbnail_url: (pickStr(o, 'thumbnail_url', 'thumbnailUrl') ?? null) as string | null,
      local_path: (pickStr(o, 'local_path', 'localPath') ?? null) as string | null,
      file_size: pickNum(o, 'file_size', 'fileSize'),
      error_code: pickStr(o, 'error_code', 'errorCode') ?? null,
      error_message: pickStr(o, 'error_message', 'errorMessage') ?? null,
    });
  }
  return out.length ? out : undefined;
}

/** 兼容文档 snake_case、部分后端的 camelCase，以及常见别名 `content` */
function normalizeSsePayload(raw: Record<string, unknown>): ChatReplyPayload {
  let text =
    pickStr(raw, 'text', 'content', 'message') ||
    (raw.delta && typeof raw.delta === 'object'
      ? pickStr(raw.delta as Record<string, unknown>, 'content', 'text')
      : undefined);
  // Some gateways put the whole payload JSON into `text` as a string.
  // If that happens, unwrap once so UI renders assistant text only.
  if (text && text.trim().startsWith('{')) {
    try {
      const nested = JSON.parse(text) as Record<string, unknown>;
      if (nested && typeof nested === 'object') {
        const nestedText = pickStr(nested, 'text', 'content', 'message');
        if (nestedText) text = nestedText;
      }
    } catch {
      /* keep original text */
    }
  }
  return {
    session_id: pickStr(raw, 'session_id', 'sessionId'),
    role: pickStr(raw, 'role'),
    name: pickStr(raw, 'name', 'assistant_name', 'assistantName'),
    text,
    msg_id: pickStr(raw, 'msg_id', 'msgId'),
    request_msg_id: pickStr(raw, 'request_msg_id', 'requestMsgId'),
    chunk_seq: pickNum(raw, 'chunk_seq', 'chunkSeq'),
    is_final: pickBool(raw, 'is_final', 'isFinal'),
    is_end: pickBool(raw, 'is_end', 'isEnd'),
    finish_reason: pickStr(raw, 'finish_reason', 'finishReason') ?? null,
    error_code: pickStr(raw, 'error_code', 'errorCode') ?? null,
    error_message: pickStr(raw, 'error_message', 'errorMessage') ?? null,
    attachments: normalizeAttachments(raw) ?? null,
  };
}

/** 与 POST `/chat/send` 返回的 `msgId` 对齐：同一轮 SSE 上可能出现的候选 id（request 语义优先） */
export function collectSseCorrelationIds(pl: ChatReplyPayload): string[] {
  const a = (pl.request_msg_id || '').trim();
  const b = (pl.msg_id || '').trim();
  const out: string[] = [];
  if (a) out.push(a);
  if (b && b !== a) out.push(b);
  return out;
}

export function primarySseCorrelationId(pl: ChatReplyPayload): string {
  return collectSseCorrelationIds(pl)[0] || '';
}

/** `sentMsgId` 为空时不校验（兼容无 id 的旧流） */
export function ssePayloadMatchesSentMsgId(pl: ChatReplyPayload, sentMsgId: string): boolean {
  const c = sentMsgId.trim();
  if (!c) return true;
  return collectSseCorrelationIds(pl).includes(c);
}

function isSseTerminalData(dataStr: string): boolean {
  const s = dataStr.trim();
  return s === 'done' || s === '[DONE]' || s === '"done"';
}

/**
 * OpenClaw / 小龙虾：本轮结束常为 JSON，如 `{"done":true,"request_msg_id":"..."}`，
 * 而不是纯文本 `data:done`。若不识别，`onRoundDone` 不会触发，前端会一直卡在 streaming。
 */
function isJsonRoundDoneEnvelope(dataStr: string): boolean {
  const t = dataStr.trim();
  if (!t.startsWith('{')) return false;
  try {
    const o = JSON.parse(t) as Record<string, unknown>;
    if (o.done === true) return true;
    if (o.type === 'done' || o.event === 'done') return true;
    const st = o.status;
    if (typeof st === 'string' && st.toLowerCase() === 'done') return true;
  } catch {
    return false;
  }
  return false;
}

function maybeRoundDoneFromPayload(
  pl: ChatReplyPayload,
  hooks: LineHooks,
  ctx: { longLived: boolean; stopAfterRound: { v: boolean } }
): void {
  if (pl.is_end === true) {
    hooks.onRoundDone?.();
    if (!ctx.longLived) ctx.stopAfterRound.v = true;
    return;
  }
  if (pl.is_final === true && (pl.finish_reason === 'stop' || pl.finish_reason == null)) {
    hooks.onRoundDone?.();
    if (!ctx.longLived) ctx.stopAfterRound.v = true;
  }
}

function isSseConnectedData(dataStr: string): boolean {
  const s = dataStr.trim();
  return s === 'connected' || s === '"connected"';
}

function isSseHeartbeatEvent(evt: string): boolean {
  return evt === 'ping' || evt === 'pong' || evt === 'heartbeat' || evt === 'keepalive';
}

/** 纯文本 `data:ping` 等心跳；勿当作文本块拼进助手气泡 */
function isSseHeartbeatPlainData(dataStr: string): boolean {
  const s = dataStr.trim().toLowerCase();
  return s === 'ping' || s === 'pong' || s === 'heartbeat';
}

function tryParseChatPayload(dataStr: string, hooks: LineHooks, ctx: ParseCtx): void {
  if (dataStr === '[DONE]' || dataStr === '') return;
  if (dataStr === 'connected' || dataStr === 'done') return;
  const t = dataStr.trim();
  if (isSseHeartbeatPlainData(dataStr)) return;
  let obj: unknown;
  try {
    obj = JSON.parse(dataStr);
  } catch {
    // Fallback: malformed JSON chunk should still be surfaced as plain assistant text.
    if (t && !isSseHeartbeatPlainData(t)) {
      hooks.onPayload({
        role: 'assistant',
        text: t,
        is_final: false,
        is_end: false,
      });
    }
    return;
  }
  if (typeof obj === 'string') {
    try {
      obj = JSON.parse(obj);
    } catch {
      return;
    }
  }
  if (!obj || typeof obj !== 'object') return;
  const o = obj as Record<string, unknown>;
  if (o.payload && typeof o.payload === 'object') {
    const pl = normalizeSsePayload(o.payload as Record<string, unknown>);
    hooks.onPayload(pl);
    maybeRoundDoneFromPayload(pl, hooks, ctx);
    return;
  }
  if (
    'text' in o ||
    'content' in o ||
    'message' in o ||
    'role' in o ||
    'chunk_seq' in o ||
    'chunkSeq' in o ||
    'is_final' in o ||
    'isFinal' in o ||
    'is_end' in o ||
    'isEnd' in o ||
    'finish_reason' in o ||
    'finishReason' in o ||
    'error_code' in o ||
    'errorCode' in o ||
    'error_message' in o ||
    'errorMessage' in o ||
    'attachments' in o ||
    'msg_id' in o ||
    'msgId' in o ||
    'request_msg_id' in o ||
    'requestMsgId' in o ||
    o.delta
  ) {
    const pl = normalizeSsePayload(o);
    hooks.onPayload(pl);
    maybeRoundDoneFromPayload(pl, hooks, ctx);
  }
  const mayBeJson = t.startsWith('{') || t.startsWith('[') || t.startsWith('"');
  if (!mayBeJson && t && !isSseHeartbeatPlainData(t)) {
    // Some gateways send plain text chunks instead of JSON payloads.
    hooks.onPayload({
      role: 'assistant',
      text: t,
      is_final: false,
      is_end: false,
    });
  }
}

function processLine(line: string, hooks: LineHooks, ctx: ParseCtx) {
  hooks.onRawLine?.(line);
  const t = trimLine(line).trim();
  if (!t) return;
  if (t.startsWith('event:')) {
    ctx.lastEvent = t.slice(6).trim().toLowerCase();
    return;
  }
  const dataStr = parseDataPayload(line);
  if (dataStr == null) return;
  const evt = ctx.lastEvent;
  ctx.lastEvent = '';
  if (evt === 'connected' || evt === 'open') {
    hooks.onConnected?.();
    return;
  }
  if (evt === 'done' || evt === 'end' || evt === 'message_end' || evt === 'round_done') {
    hooks.onRoundDone?.();
    if (!ctx.longLived) ctx.stopAfterRound.v = true;
    return;
  }
  if (isSseConnectedData(dataStr)) {
    hooks.onConnected?.();
    return;
  }
  if (isSseTerminalData(dataStr)) {
    hooks.onRoundDone?.();
    if (!ctx.longLived) ctx.stopAfterRound.v = true;
    return;
  }
  if (isJsonRoundDoneEnvelope(dataStr)) {
    hooks.onRoundDone?.();
    if (!ctx.longLived) ctx.stopAfterRound.v = true;
    return;
  }
  if (evt === 'device_offline') {
    const msg = dataStr.trim();
    hooks.onPayload({
      role: 'assistant',
      error_code: 'DEVICE_OFFLINE',
      error_message: msg || undefined,
      is_final: true,
      is_end: true,
    });
    hooks.onRoundDone?.();
    if (!ctx.longLived) ctx.stopAfterRound.v = true;
    return;
  }
  if (isSseHeartbeatEvent(evt)) {
    return;
  }
  if (isSseHeartbeatPlainData(dataStr)) {
    return;
  }
  tryParseChatPayload(dataStr, hooks, ctx);
}

function dispatchBuffer(
  text: string,
  hooks: LineHooks,
  ctx: ParseCtx
) {
  for (const line of text.split(/\r?\n/)) {
    processLine(line, hooks, ctx);
    if (!ctx.longLived && ctx.stopAfterRound.v) break;
  }
}

async function consumeWithFetch(
  url: string,
  token: string,
  hooks: LineHooks,
  signal: AbortSignalLike,
  longLived: boolean
): Promise<void> {
  const res = await fetch(url, {
    method: 'GET',
    headers: {
      Accept: 'text/event-stream',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    signal,
  });
  if (!res.ok) throw new Error(`stream ${res.status}`);
  const reader = res.body?.getReader();
  if (!reader) throw new Error('no stream body');
  const dec = new TextDecoder();
  let buf = '';
  const ctx: ParseCtx = { longLived, stopAfterRound: { v: false }, lastEvent: '' };
  while (!signal.aborted && !ctx.stopAfterRound.v) {
    const { done, value } = await reader.read();
    if (done) break;
    buf += dec.decode(value, { stream: true });
    const parts = buf.split(/\r?\n/);
    buf = parts.pop() || '';
    for (const line of parts) {
      processLine(line, hooks, ctx);
      if (!longLived && ctx.stopAfterRound.v) break;
    }
    // 短连接一轮结束后 processLine 已置 stopAfterRound，勿再阻塞在下一轮 read
    if (!longLived && ctx.stopAfterRound.v) break;
  }
  buf += dec.decode();
  dispatchBuffer(buf, hooks, ctx);
  if (!longLived && ctx.stopAfterRound.v) {
    try {
      await reader.cancel();
    } catch {
      /* ignore */
    }
  }
}

/** 小程序等端拉 SSE 耗时长，避免默认 60s 超时整段失败。 */
const STREAM_REQUEST_DEFAULT_MS = 30 * 60 * 1000;
const STREAM_REQUEST_MIN_MS = 60 * 1000;

function resolveStreamRequestTimeoutMs(): number {
  const raw = String(import.meta.env.VITE_CHAT_STREAM_REQUEST_MS || '').trim();
  if (!raw) return STREAM_REQUEST_DEFAULT_MS;
  const n = Number(raw);
  if (!Number.isFinite(n)) return STREAM_REQUEST_DEFAULT_MS;
  return Math.max(STREAM_REQUEST_MIN_MS, Math.floor(n));
}

const STREAM_REQUEST_MS = resolveStreamRequestTimeoutMs();

function consumeWithUniRequest(
  url: string,
  token: string,
  hooks: LineHooks,
  signal: AbortSignalLike,
  longLived: boolean
): Promise<void> {
  return new Promise((resolve, reject) => {
    const ctx: ParseCtx = createParseCtx(longLived);
    const hasTextDecoder = typeof TextDecoder !== 'undefined';
    const decoder = hasTextDecoder ? new TextDecoder() : null;
    const textState = { buf: '' };
    let settled = false;
    let reqRef: { abort?: () => void; onChunkReceived?: (cb: (res: { data: ArrayBuffer }) => void) => void } | null = null;

    const settleOnce = (fn: () => void) => {
      if (settled) return;
      settled = true;
      fn();
    };

    const utf8DecodeFallback = (buf: Uint8Array): string => {
      let out = '';
      let i = 0;
      while (i < buf.length) {
        const c = buf[i++];
        if (c < 0x80) {
          out += String.fromCharCode(c);
          continue;
        }
        if (c >= 0xc0 && c < 0xe0) {
          const c2 = buf[i++] & 0x3f;
          out += String.fromCharCode(((c & 0x1f) << 6) | c2);
          continue;
        }
        if (c >= 0xe0 && c < 0xf0) {
          const c2 = buf[i++] & 0x3f;
          const c3 = buf[i++] & 0x3f;
          out += String.fromCharCode(((c & 0x0f) << 12) | (c2 << 6) | c3);
          continue;
        }
        const c2 = buf[i++] & 0x3f;
        const c3 = buf[i++] & 0x3f;
        const c4 = buf[i++] & 0x3f;
        let codepoint = ((c & 0x07) << 18) | (c2 << 12) | (c3 << 6) | c4;
        codepoint -= 0x10000;
        out += String.fromCharCode(0xd800 + ((codepoint >> 10) & 0x3ff));
        out += String.fromCharCode(0xdc00 + (codepoint & 0x3ff));
      }
      return out;
    };

    const onRoundDone = () => {
      hooks.onRoundDone?.();
      if (!longLived) {
        ctx.stopAfterRound.v = true;
        try {
          reqRef?.abort?.();
        } catch {
          /* ignore */
        }
        settleOnce(() => resolve());
      }
    };

    const wrappedHooks: LineHooks = {
      onPayload: hooks.onPayload,
      onConnected: hooks.onConnected,
      onRawLine: hooks.onRawLine,
      onRoundDone,
    };

    const req = uni.request({
      url,
      method: 'GET',
      header: {
        Accept: 'text/event-stream',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      responseType: 'text',
      enableChunked: true,
      timeout: STREAM_REQUEST_MS,
      success(res) {
        if (settled) return;
        if (signal.aborted) {
          settleOnce(() => resolve());
          return;
        }
        const sc = res.statusCode ?? 0;
        if (sc < 200 || sc >= 300) {
          settleOnce(() => reject(new Error(`stream HTTP ${sc}`)));
          return;
        }
        const text = typeof res.data === 'string' ? res.data : String(res.data ?? '');
        dispatchBuffer(text, wrappedHooks, ctx);
        if (!longLived || ctx.stopAfterRound.v) {
          settleOnce(() => resolve());
        }
      },
      fail(err) {
        if (settled) return;
        if (signal.aborted) {
          settleOnce(() => resolve());
          return;
        }
        settleOnce(() => reject(new Error(err.errMsg || 'stream request failed')));
      },
    });
    reqRef = req as {
      abort?: () => void;
      onChunkReceived?: (cb: (res: { data: ArrayBuffer }) => void) => void;
    };

    try {
      reqRef.onChunkReceived?.((res) => {
        if (settled || signal.aborted) return;
        const bytes = new Uint8Array(res.data);
        const chunk = decoder
          ? decoder.decode(bytes, { stream: true })
          : utf8DecodeFallback(bytes);
        if (!chunk) return;
        processSseTextChunk(chunk, wrappedHooks, ctx, textState);
        if (!longLived && ctx.stopAfterRound.v) {
          settleOnce(() => resolve());
        }
      });
    } catch {
      /* ignore, fallback to success full-body mode */
    }

    signal.addEventListener('abort', () => {
      try {
        reqRef?.abort?.();
      } catch {
        /* ignore */
      }
      settleOnce(() => resolve());
    });
  });
}

function consumeWithAppPlusXhr(
  url: string,
  token: string,
  hooks: LineHooks,
  signal: AbortSignalLike,
  longLived: boolean
): Promise<void> {
  return new Promise((resolve, reject) => {
    const plusRef = (globalThis as unknown as { plus?: unknown }).plus as
      | { net?: { XMLHttpRequest?: new () => XMLHttpRequest } }
      | undefined;
    const XHR = plusRef?.net?.XMLHttpRequest;
    if (!XHR) {
      reject(new Error('APP-PLUS XHR unavailable'));
      return;
    }
    const xhr = new XHR();
    const ctx = createParseCtx(longLived);
    const textState = { buf: '' };
    let settled = false;
    let lastLen = 0;
    let pollTimer: ReturnType<typeof setInterval> | null = null;
    const settle = (fn: () => void) => {
      if (settled) return;
      settled = true;
      if (pollTimer != null) {
        clearInterval(pollTimer);
        pollTimer = null;
      }
      fn();
    };
    const wrappedHooks: LineHooks = {
      onPayload: hooks.onPayload,
      onConnected: hooks.onConnected,
      onRawLine: hooks.onRawLine,
      onRoundDone: () => {
        hooks.onRoundDone?.();
        if (!longLived) {
          ctx.stopAfterRound.v = true;
          try {
            xhr.abort();
          } catch {
            /* ignore */
          }
          settle(() => resolve());
        }
      },
    };
    const consumeNewResponseText = () => {
      const all = String(xhr.responseText || '');
      if (all.length <= lastLen) return;
      const chunk = all.slice(lastLen);
      lastLen = all.length;
      processSseTextChunk(chunk, wrappedHooks, ctx, textState);
    };

    xhr.onreadystatechange = () => {
      if (settled || signal.aborted) return;
      if (xhr.readyState === 3 || xhr.readyState === 4) {
        consumeNewResponseText();
      }
      if (xhr.readyState === 4 && !settled) {
        if (xhr.status >= 200 && xhr.status < 300) settle(() => resolve());
        else settle(() => reject(new Error(`stream HTTP ${xhr.status || 0}`)));
      }
    };
    xhr.onprogress = () => {
      if (settled || signal.aborted) return;
      consumeNewResponseText();
      if (!longLived && ctx.stopAfterRound.v) {
        settle(() => resolve());
      }
    };
    xhr.onerror = () => {
      if (settled || signal.aborted) return;
      settle(() => reject(new Error('stream xhr error')));
    };
    xhr.onabort = () => {
      if (settled) return;
      settle(() => resolve());
    };
    xhr.open('GET', url, true);
    try {
      xhr.responseType = 'text';
    } catch {
      /* ignore */
    }
    xhr.setRequestHeader('Accept', 'text/event-stream');
    if (token) xhr.setRequestHeader('Authorization', `Bearer ${token}`);
    xhr.send();
    // Some Android WebView runtimes don't emit onprogress/readyState=3 reliably.
    // Poll responseText length as a fallback to ensure SSE chunks are consumed.
    pollTimer = setInterval(() => {
      if (settled || signal.aborted) return;
      consumeNewResponseText();
      if (!longLived && ctx.stopAfterRound.v) {
        settle(() => resolve());
      }
    }, 220);

    signal.addEventListener?.('abort', () => {
      try {
        xhr.abort();
      } catch {
        /* ignore */
      }
      settle(() => resolve());
    });
  });
}

function shouldUseFetchForSse(): boolean {
  if (typeof fetch !== 'function') return false;
  if (typeof ReadableStream === 'undefined') return false;
  const platform = detectRuntimePlatform();
  if (platform === 'h5' || platform === 'web') return true;
  // APP-PLUS uses plus.net.XMLHttpRequest streaming path for reliability.
  if (platform === 'app' || platform === 'app-plus' || platform.startsWith('app-')) return false;
  if (platform.startsWith('mp-')) return false;
  return false;
}

function detectRuntimePlatform(): string {
  const envPlatform = String(import.meta.env.UNI_PLATFORM || '').trim().toLowerCase();
  if (envPlatform) return envPlatform;
  try {
    const uniRef = (globalThis as unknown as {
      uni?: { getSystemInfoSync?: () => { uniPlatform?: string; platform?: string } };
    }).uni;
    if (uniRef?.getSystemInfoSync) {
      const info = uniRef.getSystemInfoSync();
      const up = String(info?.uniPlatform || '').trim().toLowerCase();
      if (up === 'web') return 'h5';
      const p = String(info?.platform || '').trim().toLowerCase();
      if (p === 'devtools') return 'h5';
    }
  } catch {
    /* ignore */
  }
  if (typeof window !== 'undefined' && typeof document !== 'undefined') return 'h5';
  return '';
}

/** Android 上 plus.net.XMLHttpRequest 往往无法增量读 responseText，SSE 会永远进不了 processLine */
function isAndroidAppPlatform(): boolean {
  try {
    const uniRef = (globalThis as unknown as { uni?: { getSystemInfoSync?: () => { platform?: string; osName?: string } } }).uni;
    if (uniRef && typeof uniRef.getSystemInfoSync === 'function') {
      const info = uniRef.getSystemInfoSync();
      const p = String(info?.platform || '').toLowerCase();
      if (p === 'android') return true;
      const osName = String(info?.osName || '').toLowerCase();
      if (osName === 'android') return true;
    }
  } catch {
    /* fall through */
  }
  try {
    const plusRef = (globalThis as unknown as { plus?: { android?: unknown } }).plus;
    if (plusRef?.android != null) return true;
  } catch {
    /* ignore */
  }
  return false;
}

/**
 * Android App 云打包里 `uni.request` + onChunkReceived 常完全不回调，长连接 SSE 会一直无数据直到超时。
 * 同进程 WebView 的 fetch + ReadableStream 在多数机型上可真实分块读，故优先尝试。
 *
 * 注意：勿再用编译期 `import.meta.env.UNI_PLATFORM` 做门禁——云打包/Vite 下常为 `unknown`，
 * 会导致此处恒为 false，实际永远走 uni-request（与线上 SSE Debug 仍显示 uni-request 的现象一致）。
 */
function canUseFetchSseOnAndroidApp(): boolean {
  if (!isAndroidAppPlatform()) return false;
  if (typeof fetch !== 'function') return false;
  if (typeof ReadableStream === 'undefined') return false;
  return true;
}

export function supportsLongLivedChatSse(): boolean {
  return shouldUseFetchForSse();
}

/**
 * 消费聊天 SSE：浏览器内用 fetch 真流式；小程序等用 `uni.request` 收整包后解析。
 * `longLived: true` 时不在首轮 `data:done` 关闭连接（与 OpenClaw 联调面板「一条 SSE 多轮 send」一致）。
 */
export async function consumeChatStream(
  deviceUuid: string,
  sessionId: string,
  onPayload: (p: ChatReplyPayload) => void,
  signal: AbortSignalLike,
  options?: ChatStreamOptions
): Promise<void> {
  if (!sessionId?.trim()) {
    throw new Error('缺少 sessionId，无法建立聊天流');
  }
  const token = getStoredBearerToken();
  const base = getApiBaseUrl();
  const sid = encodeURIComponent(sessionId);
  const path = `/api/chat/stream/${encodeURIComponent(deviceUuid)}?sessionId=${sid}&session_id=${sid}`;
  const url = base ? `${base}${path}` : path;
  const platform = detectRuntimePlatform();
  const isAppPlusRuntime =
    typeof (globalThis as unknown as { plus?: { net?: { XMLHttpRequest?: unknown } } }).plus?.net
      ?.XMLHttpRequest === 'function';
  const androidApp = isAndroidAppPlatform();
  const longLived = !!options?.longLived;
  const hooks: LineHooks = {
    onPayload,
    onRoundDone: options?.onRoundDone,
    onConnected: options?.onConnected,
    onRawLine: options?.onRawLine,
  };
  if (shouldUseFetchForSse()) {
    options?.onTransport?.('fetch');
    await consumeWithFetch(url, token, hooks, signal, longLived);
    return;
  }
  if (isAppPlusRuntime || platform === 'app' || platform === 'app-plus' || platform.startsWith('app-')) {
    // Android：云打包上 uni.request 的 onChunkReceived 常完全不回调（success 要等断连），会表现为 raw/payload 全 0。
    // 顺序：WebView fetch 流式 → plus.net.XHR（轮询 responseText）→ uni.request 最后兜底。
    if (androidApp) {
      if (canUseFetchSseOnAndroidApp()) {
        try {
          options?.onTransport?.('fetch');
          await consumeWithFetch(url, token, hooks, signal, longLived);
          return;
        } catch {
          /* body 为空等，降级 */
        }
      }
      try {
        options?.onTransport?.('app-plus-xhr');
        await consumeWithAppPlusXhr(url, token, hooks, signal, longLived);
        return;
      } catch {
        /* XHR 不可用 */
      }
      options?.onTransport?.('uni-request');
      await consumeWithUniRequest(url, token, hooks, signal, longLived);
      return;
    }
    try {
      options?.onTransport?.('app-plus-xhr');
      await consumeWithAppPlusXhr(url, token, hooks, signal, longLived);
      return;
    } catch {
      /* fallback uni.request */
    }
    options?.onTransport?.('uni-request');
    await consumeWithUniRequest(url, token, hooks, signal, longLived);
    return;
  }
  options?.onTransport?.('uni-request');
  await consumeWithUniRequest(url, token, hooks, signal, longLived);
}
