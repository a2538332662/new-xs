import { request } from '@/utils/request';

export interface ChatSendBody {
  deviceUuid: string;
  text: string;
  sessionId?: string;
  stream: boolean;
  inputAttachments?: Array<{
    mediaId?: string;
    media_id?: string;
    previewUrl?: string;
    preview_url?: string;
    role?: string;
  }>;
}

export interface ChatSendResult {
  msgId: string;
  sessionId: string;
  deviceUuid: string;
}

function strField(o: Record<string, unknown>, ...keys: string[]): string {
  for (const k of keys) {
    const v = o[k];
    if (v != null && String(v).trim() !== '') return String(v).trim();
  }
  return '';
}

/** 兼容后端 camelCase / snake_case 字段名 */
function normalizeSendResult(data: unknown): ChatSendResult {
  const o = data && typeof data === 'object' ? (data as Record<string, unknown>) : {};
  return {
    msgId: strField(o, 'msgId', 'msg_id'),
    sessionId: strField(o, 'sessionId', 'session_id'),
    deviceUuid: strField(o, 'deviceUuid', 'device_uuid'),
  };
}

export async function chatSend(body: ChatSendBody): Promise<ChatSendResult> {
  const data: Record<string, unknown> = {
    deviceUuid: body.deviceUuid,
    device_uuid: body.deviceUuid,
    text: body.text,
    stream: body.stream,
  };
  const sid = body.sessionId?.trim();
  if (sid) {
    data.sessionId = sid;
    data.session_id = sid;
  }
  if (body.inputAttachments && body.inputAttachments.length) {
    const normalized = body.inputAttachments.map((a) => {
      const id = String(a.mediaId || a.media_id || '').trim();
      const preview = String(a.previewUrl || a.preview_url || '').trim();
      const row: Record<string, unknown> = {
        mediaId: id,
        media_id: id,
        role: a.role,
      };
      if (preview) {
        row.previewUrl = preview;
        row.preview_url = preview;
      }
      return row;
    });
    data.inputAttachments = normalized;
    data.input_attachments = normalized;
  }
  const raw = await request<unknown>({
    path: '/api/chat/send',
    method: 'POST',
    data,
  });
  return normalizeSendResult(raw);
}

/** 联调面板：GET /api/chat/session/{deviceUuid}，先拿 sessionId 再连 SSE、再 send */
export async function getChatSession(deviceUuid: string): Promise<ChatSendResult> {
  const raw = await request<unknown>({
    path: `/api/chat/session/${encodeURIComponent(deviceUuid)}`,
    method: 'GET',
  });
  return normalizeSendResult(raw);
}
