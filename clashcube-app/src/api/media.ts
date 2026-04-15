import { getApiBaseUrl } from '@/config/api';
import { getStoredBearerToken } from '@/utils/authToken';
import { request } from '@/utils/request';

interface UploadInitData {
  mediaId?: string;
  media_id?: string;
  previewUrl?: string;
  preview_url?: string;
}

function pickMediaId(data: UploadInitData | null | undefined): string {
  return String(data?.mediaId || data?.media_id || '').trim();
}

export async function mediaUploadInit(args: {
  deviceUuid: string;
  sessionId?: string;
  mediaType?: 'image';
  originName: string;
  fileSize: number;
}) {
  const raw = await request<UploadInitData>({
    path: '/api/media/upload-init',
    method: 'POST',
    data: {
      deviceUuid: args.deviceUuid,
      sessionId: args.sessionId || null,
      mediaType: args.mediaType || 'image',
      originName: args.originName,
      fileSize: args.fileSize,
    },
  });
  const mediaId = pickMediaId(raw);
  if (!mediaId) throw new Error('upload-init 未返回 mediaId');
  return {
    mediaId,
    previewUrl: String(raw.previewUrl || raw.preview_url || '').trim(),
  };
}

export async function mediaUploadFile(args: {
  mediaId: string;
  filePath: string;
  fileName?: string;
}) {
  const token = getStoredBearerToken();
  const url = `${getApiBaseUrl()}/api/media/upload-file`;
  let statusCode = 0;
  let rawBody = '';

  const useFetchFormData = typeof fetch === 'function' && typeof FormData !== 'undefined';
  if (useFetchFormData) {
    // H5 对齐联调面板：fetch + FormData + file/blob 上传
    const r = await fetch(args.filePath);
    if (!r.ok) throw new Error(`读取图片失败 HTTP ${r.status}`);
    const blob = await r.blob();
    const ext = (blob.type || '').toLowerCase().includes('png') ? '.png' : '.jpg';
    const fileName = (args.fileName || '').trim() || `upload_${Date.now()}${ext}`;
    const formData = new FormData();
    formData.append('mediaId', args.mediaId);
    formData.append('file', blob, fileName);
    const resp = await fetch(url, {
      method: 'POST',
      headers: token ? { Authorization: `Bearer ${token}` } : undefined,
      body: formData,
    });
    statusCode = resp.status;
    rawBody = await resp.text();
  } else {
    const uploadRes = await new Promise<UniApp.UploadFileSuccessCallbackResult>((resolve, reject) => {
      uni.uploadFile({
        url,
        filePath: args.filePath,
        name: 'file',
        formData: { mediaId: args.mediaId },
        header: token ? { Authorization: `Bearer ${token}` } : undefined,
        success: resolve,
        fail: (e) => reject(new Error(e.errMsg || '上传图片失败')),
      });
    });
    statusCode = uploadRes.statusCode ?? 0;
    rawBody = typeof uploadRes.data === 'string' ? uploadRes.data : String(uploadRes.data || '');
  }

  if (statusCode < 200 || statusCode >= 300) {
    throw new Error(`上传图片失败 HTTP ${statusCode}`);
  }
  let parsed: unknown = null;
  if (rawBody) {
    try {
      parsed = JSON.parse(rawBody);
    } catch {
      parsed = rawBody;
    }
  }
  if (parsed && typeof parsed === 'object' && 'code' in (parsed as Record<string, unknown>)) {
    const body = parsed as Record<string, unknown>;
    const code = Number(body.code);
    if (Number.isFinite(code) && code !== 200) {
      const msg = String(body.message || '上传图片失败').trim();
      throw new Error(msg || '上传图片失败');
    }
    const data = body.data;
    if (data && typeof data === 'object') {
      const d = data as Record<string, unknown>;
      return {
        previewUrl: String(d.previewUrl || d.preview_url || '').trim(),
      };
    }
  }
  return { previewUrl: '' };
}
