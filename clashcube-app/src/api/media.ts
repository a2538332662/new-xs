import { getApiBaseUrl, isH5BrowserRuntime } from '@/config/api';
import { getStoredBearerToken } from '@/utils/authToken';
import { request } from '@/utils/request';

interface UploadInitData {
  mediaId?: string;
  media_id?: string;
  previewUrl?: string;
  preview_url?: string;
  uploadUrl?: string;
  upload_url?: string;
  uploadHeaders?: Record<string, string>;
  upload_headers?: Record<string, string>;
}

function pickMediaId(data: UploadInitData | null | undefined): string {
  return String(data?.mediaId || data?.media_id || '').trim();
}

/** H5 开发：页面在 localhost，API 配成远端绝对地址时，fetch 易触发跨域预检失败；走同源 /api + Vite 代理更稳 */
function resolveMediaUploadApiRoot(): string {
  const base = getApiBaseUrl().trim().replace(/\/+$/, '');
  if (!isH5BrowserRuntime() || typeof window === 'undefined') return base;
  if (!base) return '';
  try {
    if (import.meta.env.DEV && new URL(base).origin !== window.location.origin) {
      return '';
    }
  } catch {
    return base;
  }
  return base;
}

export async function mediaUploadInit(args: {
  deviceUuid: string;
  sessionId?: string;
  mediaType?: 'image' | 'video';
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
    uploadUrl: String(raw.uploadUrl || raw.upload_url || '').trim(),
    uploadHeaders: (
      (raw.uploadHeaders && typeof raw.uploadHeaders === 'object' ? raw.uploadHeaders : null)
      || (raw.upload_headers && typeof raw.upload_headers === 'object' ? raw.upload_headers : null)
      || {}
    ) as Record<string, string>,
  };
}

export async function mediaUploadFile(args: {
  mediaId: string;
  filePath: string;
  fileName?: string;
  uploadUrl?: string;
  uploadHeaders?: Record<string, string>;
}) {
  const token = getStoredBearerToken();
  const root = resolveMediaUploadApiRoot();
  const url = root ? `${root}/api/media/upload-file` : '/api/media/upload-file';
  let statusCode = 0;
  let rawBody = '';

  /** 仅浏览器 H5 用 fetch(blob)；App/小程序等必须用 uni.uploadFile */
  const useFetchFormData =
    isH5BrowserRuntime()
    && typeof fetch === 'function'
    && typeof FormData !== 'undefined';
  if (useFetchFormData) {
    // H5 对齐联调面板：fetch + FormData + file/blob 上传
    const r = await fetch(args.filePath);
    if (!r.ok) throw new Error(`读取媒体失败 HTTP ${r.status}`);
    const blob = await r.blob();
    const putUrl = String(args.uploadUrl || '').trim();
    if (putUrl) {
      try {
        // 优先走 upload-init 返回的预签名直传，规避后端代理在大视频上的 500 问题。
        const putHeaders: Record<string, string> = { ...(args.uploadHeaders || {}) };
        if (!Object.keys(putHeaders).some((k) => k.toLowerCase() === 'content-type') && blob.type) {
          putHeaders['Content-Type'] = blob.type;
        }
        const putResp = await fetch(putUrl, {
          method: 'PUT',
          headers: Object.keys(putHeaders).length > 0 ? putHeaders : undefined,
          body: blob,
        });
        if (!putResp.ok) {
          throw new Error(`直传媒体失败 HTTP ${putResp.status}`);
        }
        const complete = await request<{ previewUrl?: string; preview_url?: string }>({
          path: '/api/media/upload-complete',
          method: 'POST',
          data: {
            mediaId: args.mediaId,
            mimeType: blob.type || null,
            fileSize: blob.size,
          },
        });
        return {
          previewUrl: String(complete.previewUrl || complete.preview_url || '').trim(),
        };
      } catch {
        // 某些环境下预签名跨域会报 failed to fetch，回退到后端代理上传。
      }
    }
    const mime = (blob.type || '').toLowerCase();
    const ext = mime.includes('png')
      ? '.png'
      : mime.includes('mp4')
        ? '.mp4'
        : mime.includes('webm')
          ? '.webm'
          : '.jpg';
    const fileName = (args.fileName || '').trim() || `upload_${Date.now()}${ext}`;
    const formData = new FormData();
    formData.append('mediaId', args.mediaId);
    formData.append('file', blob, fileName);
    const doUpload = async (targetUrl: string) =>
      fetch(targetUrl, {
        method: 'POST',
        headers: token ? { Authorization: `Bearer ${token}` } : undefined,
        body: formData,
      });

    const resp = await doUpload(url);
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
