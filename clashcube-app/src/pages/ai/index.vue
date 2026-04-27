<template>
  <view class="page">
    <view class="header">
      <view class="header_left">
        <view class="icon_btn icon_back" @click="goDashboard">
          <CcIcon name="arrow-left" :size="20" color="#475569" />
        </view>
        <view class="ai_badge">
          <view class="ai_icon">
            <CcIcon name="sparkles" :size="16" color="var(--primary)" />
          </view>
          <view>
            <text class="title font-headline">ClawOS AI</text>
            <text class="status">{{ headerStatusLabel }}</text>
          </view>
        </view>
      </view>
      <view class="icon_btn" @click="openMenu">
        <CcIcon name="more-horizontal" :size="20" color="#94a3b8" />
      </view>
    </view>

    <scroll-view class="chat" scroll-y scroll-with-animation :scroll-into-view="scrollIntoId">
      <view class="chat_inner" :class="enterClass">
        <view v-for="m in messages" :key="m.id" :id="m.id" :class="['row', m.role === 'user' ? 'row_user' : 'row_model']">
          <view v-if="m.role === 'model'" class="avatar avatar_ai">
            <image
              v-if="!modelAvatarLoadFailed"
              class="avatar_fill"
              :src="AI_CHAT_AVATAR_SRC"
              mode="aspectFill"
              @error="onModelAvatarError"
            />
            <text v-else class="avatar_user_letter">AI</text>
          </view>
          <view class="bubble_wrap">
            <view :class="['bubble', m.role === 'user' ? 'bubble_user' : 'bubble_model']">
              <video
                v-if="m.video"
                class="img"
                :src="m.video"
                controls
                show-center-play-btn
                show-fullscreen-btn
                @click.stop="previewVideo(m.video)"
              />
              <image v-else-if="m.image" class="img" :src="m.image" mode="widthFix" />
              <template v-if="m.role === 'model'">
                <view v-if="isAssistantStreamingEmpty(m)" class="dots" aria-hidden="true">
                  <view class="dot" />
                  <view class="dot dot2" />
                  <view class="dot dot3" />
                </view>
                <template v-else>
                  <!-- #ifdef APP-PLUS -->
                  <text v-if="m.text.trim()" class="txt">{{ m.text }}</text>
                  <!-- #endif -->
                  <!-- #ifndef APP-PLUS -->
                  <ChatMarkdown v-if="m.text.trim()" :text="m.text" />
                  <!-- #endif -->
                  <view v-for="(att, ai) in (m.attachments || [])" :key="ai" class="att_slot">
                    <video
                      v-if="isVideoAtt(att) && att.preview_url"
                      class="att_video"
                      :src="att.preview_url"
                      controls
                    />
                    <image
                      v-else-if="isImageAtt(att) && (att.preview_url || att.thumbnail_url)"
                      class="att_img"
                      :src="att.preview_url || att.thumbnail_url || ''"
                      mode="widthFix"
                    />
                    <view
                      v-else-if="att.preview_url"
                      class="att_link"
                      @click="openPreviewUrl(att.preview_url)"
                    >
                      <text>{{ t('ai.view_attachment') }}</text>
                    </view>
                  </view>
                </template>
              </template>
              <text v-else class="txt">{{ m.text }}</text>
            </view>
            <text class="time">{{ formatTime(m.ts) }}</text>
          </view>
          <view v-if="m.role === 'user'" class="avatar avatar_user">
            <image
              v-if="showUserAvatarImage"
              class="avatar_fill avatar_fill_user"
              :src="userAvatarSrc"
              mode="aspectFill"
              @error="onUserAvatarError"
            />
            <text v-else class="avatar_user_letter">{{ userInitialLetter }}</text>
          </view>
        </view>

        <view :id="endId" />
      </view>
    </scroll-view>

    <view class="input_wrap">
      <view v-if="selectedImage" class="preview">
        <image
          v-if="selectedIsVideo && selectedVideoPoster"
          class="preview_img"
          :src="selectedVideoPoster"
          mode="aspectFill"
        />
        <video
          v-else-if="selectedIsVideo"
          class="preview_video"
          :src="selectedImage || referencePreviewUrl || ''"
          :poster="selectedVideoPoster || ''"
          controls
          show-center-play-btn
          show-fullscreen-btn
        />
        <view
          v-if="selectedIsVideo && (selectedImage || referencePreviewUrl)"
          class="preview_btn"
          @click="previewVideo(selectedImage || referencePreviewUrl || '')"
        >
          <text>{{ t('ai.view_attachment') }}</text>
        </view>
        <image v-else class="preview_img" :src="selectedImage" mode="aspectFill" />
        <text v-if="uploadingReference" class="preview_tip">{{ selectedIsVideo ? t('ai.uploading_ref_video') : t('ai.uploading_ref') }}</text>
        <text v-else-if="referenceMediaId" class="preview_tip">{{ selectedIsVideo ? t('ai.ref_uploaded_video') : t('ai.ref_uploaded') }}</text>
        <view class="preview_x" @click="clearSelectedImage()">
          <view class="preview_x_icon">
            <CcIcon name="plus" :size="14" color="#fff" />
          </view>
        </view>
      </view>

      <view class="chips">
        <view
          :class="['chip', 'chip_row', !statusChipEnabled ? 'chip_dis' : '']"
          @click="onStatusChip"
        >
          <CcIcon name="info" :size="14" color="var(--primary)" />
          <text>{{ t('ai.chip_status') }}</text>
        </view>
        <view class="chip chip_row">
          <CcIcon name="brain" :size="14" color="var(--primary)" />
          <text>{{ t('ai.chip_think') }}</text>
        </view>
        <view :class="['chip', 'chip_row', !streaming ? 'chip_dis' : '']" @click="stop">
          <CcIcon name="square" :size="12" color="#ef4444" :filled="true" />
          <text>{{ t('ai.chip_stop') }}</text>
        </view>
        <view
          :class="['chip', 'chip_row', !sseStopEnabled ? 'chip_dis' : '']"
          @click="stopSseOnly"
        >
          <CcIcon name="log-out" :size="12" color="#64748b" />
          <text>{{ t('ai.chip_stop_sse') }}</text>
        </view>
      </view>

      <view class="composer">
        <view class="plus" @click="pickImage">
          <CcIcon name="plus" :size="20" color="#94a3b8" />
        </view>
        <view class="field">
          <input
            v-model="input"
            class="inp"
            :disabled="inputDisabled"
            :placeholder="inputPlaceholder"
            confirm-type="done"
            @keydown.enter.prevent="onComposerEnterKey"
          />
        </view>
        <view :class="['send', sendVisualActive ? 'send_on' : '']" @click="send">
          <text :class="['send_txt', sendVisualActive ? 'send_txt_on' : '']">↑</text>
        </view>
      </view>
    </view>

    <view v-if="showMenu" class="menu_mask" @click="closeMenu">
      <view class="menu_sheet" @click.stop>
        <view class="menu_card">
          <view class="menu_head">
            <text class="menu_session">{{ headerDeviceLabel }}</text>
            <text class="menu_title">{{ t('ai.menu_session_local') }}</text>
            <text class="menu_sub">{{ t('ai.menu_sub') }}</text>
          </view>
          <view class="menu_danger" @click="clearHistory">{{ t('ai.menu_clear') }}</view>
        </view>
        <view class="menu_btn" @click="closeMenu">{{ t('ai.menu_cancel') }}</view>
      </view>
    </view>
    <view v-if="showSseDebugPanel" class="dbg_panel">
      <text class="dbg_title">SSE Debug</text>
      <text class="dbg_line">build: dbg-2026-04-06-23:30</text>
      <text class="dbg_line">platform: {{ debugPlatform }}</text>
      <text class="dbg_line">branch: {{ debugBranch }}</text>
      <text class="dbg_line">streaming: {{ String(streaming) }} target: {{ sseTargetAssistantId || '-' }}</text>
      <text class="dbg_line">payloadCount: {{ debugPayloadCount }} rawCount: {{ debugRawCount }}</text>
      <text class="dbg_line">lastEvent: {{ debugLastEvent || '-' }}</text>
      <text class="dbg_line">lastText: {{ debugLastText || '-' }}</text>
      <scroll-view class="dbg_log_box" scroll-y>
        <text v-for="(item, i) in debugLines" :key="i" class="dbg_log_item">{{ item }}</text>
      </scroll-view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue';
import { onHide, onShow } from '@dcloudio/uni-app';
import { getAccountCapability } from '@/api/account';
import { chatSend, getChatSession } from '@/api/chat';
import { getCurrentDeviceUuid } from '@/api/device';
import { mediaUploadFile, mediaUploadInit } from '@/api/media';
import ChatMarkdown from '@/components/chat/ChatMarkdown.vue';
import CcIcon from '@/components/cc/CcIcon.vue';
import { useAuthProfile } from '@/composables/useAuthProfile';
import { useTabPageEnter } from '@/composables/useTabPageEnter';
import { AI_CHAT_AVATAR_SRC } from '@/constants/aiAvatar';
import { isChatCapabilityCheckSkipped, isMockAuthEnabled, TOKEN_KEY } from '@/config/api';
import { formatApiFailure, formatSseChatReplyError } from '@/utils/ApiError';
import { createAbortController, type AbortControllerLike } from '@/utils/abortControllerCompat';
import { readAuthScope } from '@/utils/authScope';
import { chatSessionStorageKey } from '@/utils/chatSessionStorage';
import {
  collectSseCorrelationIds,
  consumeChatStream,
  primarySseCorrelationId,
  ssePayloadMatchesSentMsgId,
  supportsLongLivedChatSse,
  type ChatAttachmentPayload,
  type ChatReplyPayload,
} from '@/utils/chatStream';
import { locale, syncTabBarTexts, t } from '@/locale/appLocale';

const enterClass = useTabPageEnter();
const { avatarSrc: userAvatarSrc, initialLetter: userInitialLetter, refreshAuthProfile } = useAuthProfile();
const userAvatarLoadFailed = ref(false);
const modelAvatarLoadFailed = ref(false);
const showUserAvatarImage = computed(() => !!userAvatarSrc.value && !userAvatarLoadFailed.value);

watch(userAvatarSrc, () => {
  userAvatarLoadFailed.value = false;
});

function onUserAvatarError() {
  userAvatarLoadFailed.value = true;
}

function onModelAvatarError() {
  modelAvatarLoadFailed.value = true;
}

const rawHeaderDevice = ref('');
const chatEnabled = ref(true);

const headerDeviceLabel = computed(() => {
  void locale.value;
  const d = rawHeaderDevice.value.trim();
  return d || t('ai.headerNoDevice');
});

const headerStatusLabel = computed(() => {
  void locale.value;
  void chatEnabled.value;
  void rawHeaderDevice.value;
  if (!rawHeaderDevice.value.trim()) return t('ai.statusUnbound');
  if (!chatEnabled.value) return t('ai.statusNoChat');
  return t('ai.statusReady');
});

const inputDisabled = computed(() => streaming.value || !chatEnabled.value);
const inputPlaceholder = computed(() => {
  void locale.value;
  if (!chatEnabled.value) return t('ai.placeholder_no_key');
  return t('ai.placeholder_input');
});

async function refreshCapability() {
  if (isMockAuthEnabled() || isChatCapabilityCheckSkipped()) {
    chatEnabled.value = true;
    return;
  }
  try {
    const c = await getAccountCapability();
    chatEnabled.value = !!c.chatEnabled;
  } catch {
    chatEnabled.value = false;
  }
}

onShow(() => {
  syncTabBarTexts();
  pushDebug('onShow');
  switchChatHistoryScopeIfNeeded();
  void closeLongLivedSseIfStorageOutOfSync();
  void refreshAuthProfile();
  rawHeaderDevice.value = getCurrentDeviceUuid() || '';
  void (async () => {
    await refreshCapability();
    rawHeaderDevice.value = getCurrentDeviceUuid() || '';
  })();
  scrollChatToBottom();
  setTimeout(() => scrollChatToBottom(), 120);
});

/** 离开 AI tab 且当前无在途回复时断开长连接，避免与再次拉会话/刷新叠多条订阅导致收不到回复 */
onHide(() => {
  if (streaming.value) return;
  void forceCloseLongLivedSseConnection();
});

type Role = 'user' | 'model';
type Msg = {
  id: string;
  role: Role;
  text: string;
  ts: number;
  image?: string;
  video?: string;
  /** 与后端 msg_id 对齐，用于 is_end 之后仍可能晚到的分片 */
  serverMsgId?: string;
  /** 按 chunk_seq 合并正文，避免乱序或终包先到丢首包 */
  chunkTexts?: Record<number, string>;
  /** 最近一次写入片段签名，避免同一 payload 被重复追加 */
  lastChunkSignature?: string;
  attachments?: ChatAttachmentPayload[];
};

const CHAT_HISTORY_PREFIX = 'clawos_chat_history_v2:';
const endId = 'chat_end';
const scrollIntoId = ref('');
const chatHistoryStorageKey = ref(resolveChatHistoryStorageKey());

function hashTokenScope(s: string): string {
  let h = 2166136261;
  for (let i = 0; i < s.length; i += 1) {
    h ^= s.charCodeAt(i);
    h += (h << 1) + (h << 4) + (h << 7) + (h << 8) + (h << 24);
  }
  return (h >>> 0).toString(16).padStart(8, '0');
}

function resolveChatHistoryStorageKey(): string {
  const scope = readAuthScope();
  if (!scope) return `${CHAT_HISTORY_PREFIX}guest`;
  return `${CHAT_HISTORY_PREFIX}${hashTokenScope(scope)}`;
}

/** 进入页 / 新消息时滚到列表底部；先清空再指向锚点，避免 scroll-into-view 值不变时不触发 */
function scrollChatToBottom() {
  scrollIntoId.value = '';
  nextTick(() => {
    nextTick(() => {
      scrollIntoId.value = endId;
    });
  });
}

const input = ref('');
const selectedImage = ref('');
const selectedImageName = ref('');
const selectedImageSize = ref<number | undefined>(undefined);
const selectedMediaKind = ref<'image' | 'video'>('image');
const selectedVideoPoster = ref('');
const referenceMediaId = ref('');
const referencePreviewUrl = ref('');
const uploadingReference = ref(false);
const showMenu = ref(false);
const streamCtrl = ref<AbortControllerLike | null>(null);
/** 当前长连接对应的 device::session，会话不变则复用同一条 SSE（与联调面板一致） */
const longStreamKey = ref('');
const streaming = ref(false);
/** 本轮 SSE 文本写入哪条 assistant 气泡 */
const sseTargetAssistantId = ref<string | null>(null);
/** 仅在当前轮真正发起 send 后才接收 SSE payload，避免复用长连接时吃到上一轮残留分片 */
const roundPayloadArmed = ref(false);
/** 本轮是否已收到结构化 payload；一旦收到，raw 行解析仅保留调试用途，不再二次渲染 */
const roundStructuredPayloadSeen = ref(false);
/** 当前轮允许通过的 request_msg_id（兼容后端以 msg_id 回传） */
const currentRoundRequestMsgId = ref('');
/** 发送入口单飞锁：拦截极短时间内的双击/重复触发 */
const sendStartLock = ref(false);
/** 当前轮是否为 `/status` 请求（用于清洗混入的历史对话文本） */
const currentRoundIsStatus = ref(false);
const useLongLivedSse = supportsLongLivedChatSse();
let lastSseEventType = '';
let lastRawMsgKey = '';
const debugPlatform = (() => {
  const envP = String(import.meta.env.UNI_PLATFORM || '').trim();
  if (envP) return envP;
  const g = globalThis as unknown as { plus?: unknown; wx?: unknown; my?: unknown };
  if (g.plus) return 'app-plus-runtime';
  if (g.wx) return 'mp-weixin-runtime';
  if (g.my) return 'mp-alipay-runtime';
  return 'unknown';
})();
const showSseDebugPanel = false;
const debugBranch = ref<string>(useLongLivedSse ? 'long-lived-fetch' : 'pending');
const debugLines = ref<string[]>([]);
const debugPayloadCount = ref(0);
const debugRawCount = ref(0);
const debugLastEvent = ref('');
const debugLastText = ref('');

function pushDebug(line: string) {
  if (!showSseDebugPanel) return;
  const t = new Date();
  const ts = `${String(t.getHours()).padStart(2, '0')}:${String(t.getMinutes()).padStart(2, '0')}:${String(t.getSeconds()).padStart(2, '0')}`;
  debugLines.value.push(`[${ts}] ${line}`);
  if (debugLines.value.length > 40) {
    debugLines.value = debugLines.value.slice(-40);
  }
}

/** 助手气泡尚无正文、正在等首包 / 流式片段时显示加载动画 */
function isAssistantStreamingEmpty(m: Msg): boolean {
  return (
    m.role === 'model'
    && streaming.value
    && sseTargetAssistantId.value === m.id
    && !m.text.trim()
    && !(m.attachments && m.attachments.length > 0)
  );
}

function maybeRenderFromRawSseLine(line: string) {
  if (roundStructuredPayloadSeen.value) return;
  debugRawCount.value += 1;
  pushDebug(`raw ${line.slice(0, 120)}`);
  const t = line.trim();
  if (!t) return;
  if (t.startsWith('event:')) {
    lastSseEventType = t.slice(6).trim().toLowerCase();
    debugLastEvent.value = lastSseEventType;
    return;
  }
  if (!t.startsWith('data:')) return;
  const payload = t.slice(5).trim();
  if (!payload || payload === 'connected' || payload === 'ping' || payload === 'done') return;
  if (lastSseEventType !== 'chat_reply') return;
  try {
    const obj = JSON.parse(payload) as Record<string, unknown>;
    const text = typeof obj.text === 'string' ? obj.text : '';
    const msgId = typeof obj.msg_id === 'string' ? obj.msg_id : '';
    const reqId = typeof obj.request_msg_id === 'string' ? obj.request_msg_id : '';
    const key = collectSseCorrelationIds({
      msg_id: msgId || undefined,
      request_msg_id: reqId || undefined,
    })
      .slice()
      .sort()
      .join('|');
    if (!text.trim()) return;
    if (key && key === lastRawMsgKey) return;
    lastRawMsgKey = key;
    debugLastText.value = text.slice(0, 120);
    pushDebug(`raw-hit key=${key || '-'} text=${text.slice(0, 48)}`);
    deliverSsePayload({
      role: 'assistant',
      text,
      msg_id: msgId || undefined,
      request_msg_id: reqId || undefined,
      chunk_seq: typeof obj.chunk_seq === 'number' ? obj.chunk_seq : undefined,
      is_end: obj.is_end === true,
      is_final: obj.is_final === true,
      finish_reason: typeof obj.finish_reason === 'string' ? obj.finish_reason : null,
    }, 'raw');
  } catch {
    /* ignore raw parse fallback failure */
  }
}

/** 当前气泡或已绑定 serverMsgId 的气泡，避免 is_end 清空 target 后晚到 chunk 丢失 */
function resolveAssistantRowIndex(pl: ChatReplyPayload): number {
  const tid = sseTargetAssistantId.value;
  const ids = collectSseCorrelationIds(pl);
  if (tid) {
    const i = messages.value.findIndex((m) => m.id === tid);
    if (i >= 0) return i;
  }
  if (ids.length) {
    const j = messages.value.findIndex(
      (m) => m.role === 'model' && !!(m.serverMsgId && ids.includes(m.serverMsgId)),
    );
    // 有消息键但未命中时，宁可丢弃迟到分片，也不要串到下一轮气泡
    if (j >= 0) return j;
    return -1;
  }
  // 无 msg 键时仅允许命中当前 target，避免跨轮串台
  return -1;
}

function bindAssistantRequestMsgId(assistantId: string, requestMsgId: string) {
  const id = requestMsgId.trim();
  if (!id) return;
  const idx = messages.value.findIndex((m) => m.id === assistantId);
  if (idx < 0) return;
  const row = messages.value[idx];
  if (row.role !== 'model') return;
  if (!row.serverMsgId) row.serverMsgId = id;
}

function mergeAssistantPayload(row: Msg, pl: ChatReplyPayload) {
  const idsJoined = collectSseCorrelationIds(pl).slice().sort().join(',');
  const chunkSig = `${idsJoined}|${String(pl.chunk_seq ?? 'na')}|${String(pl.name || '')}|${String(pl.text || '')}`;
  if (row.lastChunkSignature === chunkSig) {
    return;
  }
  row.lastChunkSignature = chunkSig;

  const cleanedText = sanitizeAssistantText(String(pl.text || ''));
  const namedText = withAssistantNamePrefix(row, pl, cleanedText);
  const seq = pl.chunk_seq;
  if (typeof seq === 'number' && Number.isFinite(seq)) {
    if (!row.chunkTexts) row.chunkTexts = {};
    if (namedText.length) {
      row.chunkTexts[seq] = namedText;
    }
    const keys = Object.keys(row.chunkTexts)
      .map((k) => Number(k))
      .filter((n) => Number.isFinite(n))
      .sort((a, b) => a - b);
    if (keys.length > 0) {
      row.text = keys.map((k) => row.chunkTexts![k]).join('\n\n');
    }
  } else if (namedText.length) {
    const incoming = namedText;
    // 无 chunk_seq 时，部分网关会重复下发整段文本；优先“去重/覆盖”，最后才回退为追加。
    if (!row.text) {
      row.text = incoming;
    } else if (row.text === incoming) {
      // exact duplicate, ignore
    } else if (incoming.length > row.text.length && incoming.includes(row.text)) {
      // incoming is a fuller snapshot
      row.text = incoming;
    } else if (row.text.length > incoming.length && row.text.includes(incoming)) {
      // already contains incoming snapshot
    } else {
      row.text += incoming;
    }
  } else if (typeof pl.text === 'string' && !row.text) {
    // keep explicit empty text so markdown renderer state is stable
    row.text = withAssistantNamePrefix(row, pl, sanitizeAssistantText(pl.text));
  }

  const atts = pl.attachments;
  if (atts && Array.isArray(atts) && atts.length) {
    if (!row.attachments) row.attachments = [];
    for (const raw of atts) {
      if (!raw || typeof raw !== 'object') continue;
      const url = (raw.preview_url || '').trim();
      const id = (raw.media_id || '').trim();
      if (!url && !id) continue;
      const dup = row.attachments.some(
        (x) => (id && x.media_id === id) || (url && x.preview_url === url)
      );
      if (!dup) row.attachments.push({ ...raw });
    }
  }

  if (currentRoundIsStatus.value && row.text) {
    row.text = sanitizeStatusReplyText(row.text);
  }
}

function sanitizeStatusReplyText(raw: string): string {
  const src = String(raw || '').replace(/\r\n/g, '\n');
  if (!src.trim()) return src;
  const lines = src.split('\n');
  const markerIdx = lines.findIndex((line) => {
    const t = line.trim();
    return (
      t.includes('OpenClaw')
      || t.startsWith('Model:')
      || t.startsWith('Tokens:')
      || t.startsWith('Cache:')
      || t.startsWith('Context:')
      || t.startsWith('Session:')
      || t.startsWith('Runtime:')
      || t.startsWith('Queue:')
    );
  });
  const kept = markerIdx >= 0 ? lines.slice(markerIdx).join('\n').trim() : src.trim();
  if (!kept) return kept;
  const blocks = kept.split(/\n{2,}/).map((b) => b.trim()).filter(Boolean);
  if (blocks.length <= 1) return kept;
  const deduped: string[] = [];
  for (const b of blocks) {
    if (deduped.length > 0 && deduped[deduped.length - 1] === b) continue;
    deduped.push(b);
  }
  return deduped.join('\n\n');
}

function sanitizeAssistantText(raw: string): string {
  return String(raw || '')
    .replace(/<\/?final>/gi, '')
    // Global cleanup: remove all markdown bold markers `**` from assistant replies.
    .replace(/\*\*/g, '')
    // Some weather templates escape markdown bold as \*\*18°C\*\*; unwrap to plain temperature text.
    .replace(/\\\*\\\*([^\\\n]*°\s*[CFcf][^\\\n]*)\\\*\\\*/g, '$1')
    // Also unwrap non-escaped bold around temperature (e.g. **18°C**).
    .replace(/\*\*([^\n*]*°\s*[CFcf][^\n*]*)\*\*/g, '$1');
}

function withAssistantNamePrefix(row: Msg, pl: ChatReplyPayload, text: string): string {
  const name = String(pl.name || '').trim();
  if (!name) return text;
  const existsInRow =
    row.text.includes(name)
    || !!(row.chunkTexts && Object.values(row.chunkTexts).some((v) => String(v || '').includes(name)));
  if (existsInRow) return text;
  if (!text) return name;
  return `${name} ${text}`;
}

function isVideoAtt(att: ChatAttachmentPayload): boolean {
  const t = (att.media_type || '').toLowerCase();
  const m = (att.mime_type || '').toLowerCase();
  return t === 'video' || m.startsWith('video/');
}

function isImageAtt(att: ChatAttachmentPayload): boolean {
  const t = (att.media_type || '').toLowerCase();
  const m = (att.mime_type || '').toLowerCase();
  return t === 'image' || m.startsWith('image/');
}

function openPreviewUrl(url: string) {
  const u = url.trim();
  if (!u) return;
  if (typeof window !== 'undefined' && typeof window.open === 'function') {
    window.open(u, '_blank', 'noopener,noreferrer');
    return;
  }
  uni.setClipboardData({
    data: u,
    success: () => uni.showToast({ title: t('ai.toast_link_copied'), icon: 'none' }),
  });
}

function previewVideo(rawUrl: string) {
  const url = String(rawUrl || '').trim();
  if (!url) {
    uni.showToast({ title: t('ai.toast_ref_incomplete'), icon: 'none' });
    return;
  }
  const u = uni as unknown as {
    previewMedia?: (opt: {
      sources: Array<{ url: string; type: 'video'; poster?: string }>;
      current?: number;
      fail?: () => void;
    }) => void;
  };
  if (typeof u.previewMedia === 'function') {
    u.previewMedia({
      sources: [
        {
          url,
          type: 'video',
          ...(selectedVideoPoster.value ? { poster: selectedVideoPoster.value } : {}),
        },
      ],
      current: 0,
      fail: () => uni.showToast({ title: t('ai.toast_ref_fail'), icon: 'none' }),
    });
    return;
  }
  openPreviewUrl(url);
}

/** 仅允许点击发送按钮；回车 / 键盘「完成」不触发发送（配合 confirm-type=done） */
function onComposerEnterKey() {}

let roundDoneNotifier: (() => void) | null = null;
let rejectRoundWait: ((reason?: unknown) => void) | null = null;

const MAX_SSE_RECONNECT = 12;
/** 用户主动停止 SSE 后不再自动重连，直至再次发消息 */
const sseManualStop = ref(false);
const activeSseContext = ref<{ device: string; sessionId: string } | null>(null);
const sseReconnectAttempt = ref(0);
let sseReconnectTimer: ReturnType<typeof setTimeout> | null = null;
/** 已调度断线重连、尚未再次连上 */
const sseReconnectPending = ref(false);

/** 每开一路新 SSE 递增；旧连接上迟到的 payload / done 一律忽略，防止双连接串台 */
let chatSseEpoch = 0;
/** 上一路 consume 完全结束（abort / 断线）后再 accept 新连接，避免两路 fetch 并存 */
let chatSseTeardown: Promise<void> = Promise.resolve();

function clearSseReconnectTimer() {
  if (sseReconnectTimer != null) {
    clearTimeout(sseReconnectTimer);
    sseReconnectTimer = null;
  }
  sseReconnectPending.value = false;
}

function readStoredChatSession(device: string): string {
  try {
    return String(uni.getStorageSync(chatSessionStorageKey(device)) || '').trim();
  } catch {
    return '';
  }
}

/** 强制关掉长连接并等上一路流收尾；用于会话漂移、切 tab、重登前清理 */
async function forceCloseLongLivedSseConnection() {
  clearSseReconnectTimer();
  chatSseEpoch++;
  streamCtrl.value?.abort();
  streamCtrl.value = null;
  longStreamKey.value = '';
  await chatSseTeardown;
}

/** 本地缓存的 sessionId 与当前 SSE 订阅不一致时（mock 下发/他页拉会话后）必须拆掉旧连接 */
async function closeLongLivedSseIfStorageOutOfSync() {
  const device = getCurrentDeviceUuid()?.trim();
  if (!device || !longStreamKey.value) return;
  const stored = readStoredChatSession(device);
  const sep = longStreamKey.value.indexOf('::');
  if (sep < 0) {
    await forceCloseLongLivedSseConnection();
    return;
  }
  const kd = longStreamKey.value.slice(0, sep);
  const ks = longStreamKey.value.slice(sep + 2);
  if (kd !== device || !stored || ks !== stored) {
    await forceCloseLongLivedSseConnection();
  }
}

/** 即将用于收包的目标 device::session 与当前长连不一致时，先关掉旧连 */
async function closeLongLivedSseIfKeyMismatch(device: string, sessionId: string) {
  const expected = `${device}::${sessionId}`;
  if (!longStreamKey.value || longStreamKey.value === expected) return;
  await forceCloseLongLivedSseConnection();
}

const messages = ref<Msg[]>([]);

function deliverSsePayload(pl: ChatReplyPayload, source: 'normal' | 'raw' = 'normal') {
  if (streaming.value && !roundPayloadArmed.value) {
    return;
  }
  const expected = currentRoundRequestMsgId.value.trim();
  const incomingPrimary = primarySseCorrelationId(pl);
  const hasCurrentTarget = !!sseTargetAssistantId.value;
  if (streaming.value) {
    if (expected) {
      if (incomingPrimary && !ssePayloadMatchesSentMsgId(pl, expected)) {
        if (!hasCurrentTarget) return;
        currentRoundRequestMsgId.value = incomingPrimary;
        pushDebug(`payload-rebind expected=${expected} got=${incomingPrimary}`);
      }
    } else if (incomingPrimary) {
      // 优先用首个有效 payload 的消息键锁定当前轮，防止后续串台。
      currentRoundRequestMsgId.value = incomingPrimary;
    }
  }
  if (source === 'normal') {
    roundStructuredPayloadSeen.value = true;
  }
  debugPayloadCount.value += 1;
  debugLastText.value = (pl.text || '').slice(0, 120);
  pushDebug(`payload key=${collectSseCorrelationIds(pl).join('/') || '-'} text=${(pl.text || '').slice(0, 48)}`);
  const idx = resolveAssistantRowIndex(pl);
  if (idx < 0) {
    const t = (pl.text || '').trim();
    if (t) {
      messages.value.push({ id: nowId(), role: 'model', text: t, ts: Date.now() });
    }
    return;
  }
  const row = messages.value[idx];
  if (row.role !== 'model') return;
  const isCurrentTarget = !!(sseTargetAssistantId.value && row.id === sseTargetAssistantId.value);
  const ids = collectSseCorrelationIds(pl);
  if (ids.length) {
    if (!row.serverMsgId) {
      row.serverMsgId = primarySseCorrelationId(pl);
    } else if (!ids.includes(row.serverMsgId) && !isCurrentTarget) {
      return;
    } else if (!ids.includes(row.serverMsgId) && isCurrentTarget) {
      row.serverMsgId = primarySseCorrelationId(pl);
    }
  }
  const errLine = formatSseChatReplyError(pl);
  if (errLine) {
    row.text += (row.text ? '\n' : '') + errLine;
    messages.value = messages.value.slice();
    return;
  }
  mergeAssistantPayload(row, pl);
  messages.value = messages.value.slice();
}

const canSend = computed(
  () =>
    chatEnabled.value
    && (!!input.value.trim() || !!selectedImage.value)
    && !uploadingReference.value
    && !streaming.value
);
/** 仅控制发送按钮视觉高亮：有输入或已选媒体就亮起 */
const sendVisualActive = computed(() => !!input.value.trim() || !!selectedImage.value);

const selectedIsVideo = computed(() => {
  if (selectedMediaKind.value === 'video') return true;
  const n = String(selectedImageName.value || '').toLowerCase();
  if (/\.(mp4|mov|m4v|webm)(\?|#|$)/.test(n)) return true;
  const p = String(selectedImage.value || referencePreviewUrl.value || '').toLowerCase();
  return /\.(mp4|mov|m4v|webm)(\?|#|$)/.test(p);
});

/** 长连接 SSE 是否仍由当前 AbortController 持有（用于「停止SSE」） */
const sseConnected = computed(() => {
  const c = streamCtrl.value;
  return !!(c && !c.signal.aborted);
});

const sseStopEnabled = computed(() => sseConnected.value || sseReconnectPending.value);

const statusChipEnabled = computed(() => chatEnabled.value && !streaming.value);

function nowId() {
  return `m_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
}

function seed() {
  return [
    {
      id: nowId(),
      role: 'model',
      text: t('ai.welcome'),
      ts: Date.now(),
    },
  ] as Msg[];
}

function load() {
  try {
    const raw = uni.getStorageSync(chatHistoryStorageKey.value);
    if (!raw) return seed();
    const parsed = JSON.parse(String(raw));
    if (!Array.isArray(parsed) || parsed.length === 0) return seed();
    return parsed as Msg[];
  } catch {
    return seed();
  }
}

function persist() {
  uni.setStorageSync(chatHistoryStorageKey.value, JSON.stringify(messages.value));
}

function switchChatHistoryScopeIfNeeded() {
  const nextKey = resolveChatHistoryStorageKey();
  if (nextKey === chatHistoryStorageKey.value) return;
  sseManualStop.value = true;
  chatSseEpoch++;
  clearSseReconnectTimer();
  activeSseContext.value = null;
  sseReconnectAttempt.value = 0;
  streamCtrl.value?.abort();
  streamCtrl.value = null;
  longStreamKey.value = '';
  streaming.value = false;
  roundPayloadArmed.value = false;
  roundStructuredPayloadSeen.value = false;
  currentRoundRequestMsgId.value = '';
  sseTargetAssistantId.value = null;
  sendStartLock.value = false;
  chatHistoryStorageKey.value = nextKey;
  messages.value = load();
  scrollChatToBottom();
}

onMounted(() => {
  messages.value = load();
  scrollChatToBottom();
  setTimeout(() => scrollChatToBottom(), 120);
});

watch(messages, () => {
  persist();
  scrollChatToBottom();
}, { deep: true });

function formatTime(ts: number) {
  const d = new Date(ts);
  const hh = String(d.getHours()).padStart(2, '0');
  const mm = String(d.getMinutes()).padStart(2, '0');
  return `${hh}:${mm}`;
}

function goDashboard() {
  uni.switchTab({ url: '/pages/dashboard/index' });
}

function openMenu() { showMenu.value = true; }
function closeMenu() { showMenu.value = false; }

function clearHistory() {
  sseManualStop.value = true;
  chatSseEpoch++;
  clearSseReconnectTimer();
  activeSseContext.value = null;
  sseReconnectAttempt.value = 0;
  streamCtrl.value?.abort();
  streamCtrl.value = null;
  longStreamKey.value = '';
  const d = getCurrentDeviceUuid();
  if (d) {
    try {
      uni.removeStorageSync(chatSessionStorageKey(d));
    } catch {
      /* ignore */
    }
  }
  try {
    uni.removeStorageSync(chatHistoryStorageKey.value);
  } catch {
    /* ignore */
  }
  messages.value = seed();
  closeMenu();
}

function pickImage() {
  const chooseMedia = (uni as unknown as { chooseMedia?: Function }).chooseMedia;
  if (typeof chooseMedia === 'function') {
    chooseMedia({
      count: 1,
      mediaType: ['image', 'video'],
      async success(res: { tempFiles?: Array<{ tempFilePath?: string; fileType?: string; type?: string; duration?: number; size?: number; thumbTempFilePath?: string }>; tempFilePaths?: string[] }) {
        const f = Array.isArray(res.tempFiles) ? res.tempFiles[0] : undefined;
        const path = (f?.tempFilePath || res.tempFilePaths?.[0] || '').trim();
        if (!path) return;
        let kind = resolvePickedMediaKind(f, path);
        let poster = kind === 'video' ? String(f?.thumbTempFilePath || '').trim() : '';
        // H5 某些环境会把视频文件标成 image/blob；抽帧成功则强制纠正为 video
        if (kind === 'image' && !poster) {
          const probed = await tryGenerateVideoPoster(path);
          if (probed) {
            kind = 'video';
            poster = probed;
          }
        } else if (kind === 'video' && !poster) {
          poster = await tryGenerateVideoPoster(path);
        }
        selectedMediaKind.value = kind;
        selectedVideoPoster.value = poster;
        selectedImage.value = path;
        selectedImageName.value = inferImageName(path);
        selectedImageSize.value = typeof f?.size === 'number' ? f.size : undefined;
        try {
          await uploadReferenceFromSelectedMedia(path, kind);
          uni.showToast({ title: refDoneToast(kind), icon: 'none' });
        } catch (e) {
          clearSelectedImage();
          uni.showToast({ title: e instanceof Error ? e.message : t('ai.toast_ref_fail'), icon: 'none' });
        } finally {
          uploadingReference.value = false;
        }
      },
    });
    return;
  }
  uni.chooseImage({
    count: 1,
    async success(res) {
      const path = res.tempFilePaths?.[0];
      if (!path) return;
      const files = Array.isArray(res.tempFiles) ? res.tempFiles : [];
      const f = (files[0] || undefined) as { name?: string; size?: number; type?: string } | undefined;
      const resolvedName = f?.name || inferImageName(path);
      let kind = resolvePickedMediaKind(
        f ? { type: f.type } : undefined,
        path,
        resolvedName,
      );
      let poster = kind === 'video' ? await tryGenerateVideoPoster(path) : '';
      // 兜底：某些端 chooseImage 会错误返回 image 类型，但文件实际是视频。
      if (kind === 'image' && !poster) {
        const probed = await tryGenerateVideoPoster(path);
        if (probed) {
          kind = 'video';
          poster = probed;
        }
      }
      selectedMediaKind.value = kind;
      selectedVideoPoster.value = poster;
      selectedImage.value = path;
      selectedImageName.value = resolvedName;
      selectedImageSize.value = typeof f?.size === 'number' ? f.size : undefined;
      try {
        await uploadReferenceFromSelectedMedia(path, kind);
        uni.showToast({ title: refDoneToast(kind), icon: 'none' });
      } catch (e) {
        clearSelectedImage();
        uni.showToast({ title: e instanceof Error ? e.message : t('ai.toast_ref_fail'), icon: 'none' });
      } finally {
        uploadingReference.value = false;
      }
    },
  });
}

function clearSelectedImage() {
  selectedImage.value = '';
  selectedImageName.value = '';
  selectedImageSize.value = undefined;
  selectedMediaKind.value = 'image';
  selectedVideoPoster.value = '';
  referenceMediaId.value = '';
  referencePreviewUrl.value = '';
  uploadingReference.value = false;
}

function looksLikeImageUrl(url: string): boolean {
  const u = String(url || '').trim().toLowerCase();
  return /\.(png|jpe?g|webp|gif|bmp)(\?|#|$)/.test(u);
}

function resolvePickedMediaKind(
  file: { fileType?: string; type?: string; duration?: number } | undefined,
  path: string,
  fallbackName?: string,
): 'image' | 'video' {
  const fileType = String(file?.fileType || '').trim().toLowerCase();
  if (fileType === 'video') return 'video';
  if (fileType === 'image') return 'image';
  const mime = String(file?.type || '').trim().toLowerCase();
  if (mime.startsWith('video/')) return 'video';
  if (mime.startsWith('image/')) return 'image';
  if (typeof file?.duration === 'number' && file.duration > 0) return 'video';
  const byPath = String(path || '').trim();
  if (/\.(mp4|mov|m4v|webm)(\?|#|$)/i.test(byPath)) return 'video';
  const byName = String(fallbackName || '').trim();
  return /\.(mp4|mov|m4v|webm)(\?|#|$)/i.test(byName) ? 'video' : 'image';
}

function refDoneToast(mediaType: 'image' | 'video'): string {
  return t('ai.toast_ref_done');
}

async function tryGenerateVideoPoster(path: string): Promise<string> {
  if (typeof document === 'undefined' || typeof window === 'undefined') return '';
  return await new Promise<string>((resolve) => {
    const video = document.createElement('video');
    video.src = path;
    video.preload = 'auto';
    video.muted = true;
    video.playsInline = true;
    video.crossOrigin = 'anonymous';
    let settled = false;
    const done = (v: string) => resolve(v || '');
    const finish = (v: string) => {
      if (settled) return;
      settled = true;
      window.clearTimeout(timer);
      done(v);
    };
    const timer = window.setTimeout(() => finish(''), 3000);
    const onErr = () => {
      finish('');
    };
    const drawFrame = () => {
      try {
        const w = Math.max(1, video.videoWidth || 160);
        const h = Math.max(1, video.videoHeight || 90);
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          finish('');
          return;
        }
        ctx.drawImage(video, 0, 0, w, h);
        const data = canvas.toDataURL('image/jpeg', 0.78);
        finish(data);
      } catch {
        finish('');
      }
    };
    const onReady = () => {
      try {
        const d = Number(video.duration);
        if (!Number.isFinite(d) || d <= 0.06) {
          drawFrame();
          return;
        }
        // 避开 0 秒首帧黑屏，优先截取中前段画面。
        const target = Math.max(0.06, Math.min(0.8, d * 0.35));
        video.addEventListener('seeked', drawFrame, { once: true });
        video.currentTime = target;
      } catch {
        drawFrame();
      }
    };
    video.addEventListener('error', onErr, { once: true });
    video.addEventListener('loadedmetadata', onReady, { once: true });
  });
}

function inferImageName(path: string): string {
  const pure = (path.split('?')[0] || '').trim();
  const idx = pure.lastIndexOf('/');
  const n = (idx >= 0 ? pure.slice(idx + 1) : pure).trim();
  return n || `image_${Date.now()}.jpg`;
}

async function resolveImageSize(path: string): Promise<number> {
  if (typeof selectedImageSize.value === 'number' && selectedImageSize.value > 0) {
    return selectedImageSize.value;
  }
  try {
    const info = await new Promise<{ size?: number }>((resolve, reject) => {
      uni.getFileInfo({
        filePath: path,
        success: resolve,
        fail: reject,
      });
    });
    if (typeof info.size === 'number' && info.size > 0) return info.size;
  } catch {
    /* keep fallback */
  }
  if (typeof fetch === 'function') {
    try {
      const resp = await fetch(path);
      if (resp.ok) {
        const blob = await resp.blob();
        if (blob.size > 0) return blob.size;
      }
    } catch {
      /* ignore */
    }
  }
  throw new Error('fileSize不能为空（无法读取图片大小）');
}

async function ensureChatSessionId(device: string): Promise<string> {
  let storedSession = '';
  try {
    storedSession = String(uni.getStorageSync(chatSessionStorageKey(device)) || '');
  } catch {
    storedSession = '';
  }
  const sid = storedSession.trim();
  if (sid) return sid;
  const sess = await getChatSession(device);
  const resolved = (sess.sessionId || '').trim();
  if (!resolved) throw new Error(t('ai.err_session'));
  try {
    uni.setStorageSync(chatSessionStorageKey(device), resolved);
  } catch {
    /* ignore */
  }
  return resolved;
}

async function uploadReferenceFromSelectedMedia(path: string, mediaType: 'image' | 'video'): Promise<void> {
  selectedMediaKind.value = mediaType;
  const device = getCurrentDeviceUuid();
  if (!device) throw new Error(t('ai.err_need_device'));
  const imageName = selectedImageName.value || inferImageName(path);
  const imageSize = await resolveImageSize(path);
  const sessionId = await ensureChatSessionId(device);
  uploadingReference.value = true;
  referenceMediaId.value = '';
  referencePreviewUrl.value = '';
  const init = await mediaUploadInit({
    deviceUuid: device,
    sessionId,
    mediaType,
    originName: imageName,
    fileSize: imageSize,
  });
  const uploadDone = await mediaUploadFile({
    mediaId: init.mediaId,
    filePath: path,
    fileName: imageName,
    uploadUrl: init.uploadUrl,
    uploadHeaders: init.uploadHeaders,
  });
  referenceMediaId.value = init.mediaId;
  referencePreviewUrl.value = uploadDone.previewUrl || init.previewUrl || '';
  if (mediaType === 'video' && !selectedVideoPoster.value && looksLikeImageUrl(referencePreviewUrl.value)) {
    selectedVideoPoster.value = referencePreviewUrl.value;
  }
}

function stop() {
  if (!streaming.value) return;
  try {
    rejectRoundWait?.(new Error('stopped'));
  } catch {
    /* ignore */
  }
  rejectRoundWait = null;
  roundDoneNotifier = null;
  sseManualStop.value = true;
  chatSseEpoch++;
  clearSseReconnectTimer();
  activeSseContext.value = null;
  streamCtrl.value?.abort();
  streamCtrl.value = null;
  longStreamKey.value = '';
  streaming.value = false;
  roundPayloadArmed.value = false;
  roundStructuredPayloadSeen.value = false;
  currentRoundRequestMsgId.value = '';
  sseTargetAssistantId.value = null;
  messages.value.push({ id: nowId(), role: 'model', text: t('ai.stopped_text'), ts: Date.now() });
}

/** 仅断开长连接 SSE，不删会话；下一条消息会重新建连。会结束当前「等待回复」状态。 */
function stopSseOnly() {
  if (!sseStopEnabled.value) {
    uni.showToast({ title: t('ai.toast_no_sse'), icon: 'none' });
    return;
  }
  sseManualStop.value = true;
  chatSseEpoch++;
  clearSseReconnectTimer();
  activeSseContext.value = null;
  try {
    rejectRoundWait?.(new Error('SSE 已断开'));
  } catch {
    /* ignore */
  }
  rejectRoundWait = null;
  roundDoneNotifier = null;
  streamCtrl.value?.abort();
  streamCtrl.value = null;
  longStreamKey.value = '';
  streaming.value = false;
  roundPayloadArmed.value = false;
  roundStructuredPayloadSeen.value = false;
  currentRoundRequestMsgId.value = '';
  sseTargetAssistantId.value = null;
  uni.showToast({ title: t('ai.toast_sse_stopped'), icon: 'none' });
}

function onStatusChip() {
  if (streaming.value || sendStartLock.value) {
    uni.showToast({ title: t('ai.toast_wait_reply'), icon: 'none' });
    return;
  }
  if (!chatEnabled.value) {
    uni.showToast({ title: t('ai.toast_need_api'), icon: 'none' });
    return;
  }
  const device = getCurrentDeviceUuid();
  if (!device) {
    uni.showToast({ title: t('ai.err_need_device'), icon: 'none' });
    return;
  }
  void send('/status');
}

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

/** 模板里 @click="send" 会把事件对象当第一个参数传入，必须过滤掉 */
function parseSendPreset(raw?: unknown): string | undefined {
  if (typeof raw !== 'string') return undefined;
  const t = raw.trim();
  return t.length > 0 ? t : undefined;
}

/**
 * @param presetOrIgnored 仅当为**非空字符串**时视为快捷文案（如 `/status`）；事件对象等一律忽略
 */
async function send(presetOrIgnored?: unknown) {
  if (sendStartLock.value) return;
  const preset = parseSendPreset(presetOrIgnored);
  const text = (preset ?? input.value).trim();
  const displayText =
    text === '/status'
      ? (t('ai.display_status') || '查询状态')
      : text;
  currentRoundIsStatus.value = text === '/status';
  const fromInput = preset === undefined;
  if (fromInput && !canSend.value) return;
  if (!fromInput) {
    if (streaming.value) {
      uni.showToast({ title: t('ai.toast_wait_reply'), icon: 'none' });
      return;
    }
    if (!chatEnabled.value) {
      uni.showToast({ title: t('ai.toast_need_api'), icon: 'none' });
      return;
    }
  }
  const img = selectedImage.value;
  const selectedKind = selectedMediaKind.value;
  const refMediaId = referenceMediaId.value.trim();
  const refPreviewForSend = referencePreviewUrl.value.trim();
  if (!text && !img) return;
  if (img && uploadingReference.value) {
    uni.showToast({ title: t('ai.toast_ref_uploading'), icon: 'none' });
    return;
  }
  if (img && !refMediaId) {
    uni.showToast({ title: t('ai.toast_ref_incomplete'), icon: 'none' });
    return;
  }

  const device = getCurrentDeviceUuid();
  if (!device) {
    uni.showToast({ title: t('ai.err_need_device'), icon: 'none' });
    return;
  }
  if (!chatEnabled.value) {
    uni.showToast({ title: t('ai.toast_need_api'), icon: 'none' });
    return;
  }
  sendStartLock.value = true;

  if (fromInput) {
    input.value = '';
    clearSelectedImage();
  }

  streaming.value = true;
  roundPayloadArmed.value = false;
  roundStructuredPayloadSeen.value = false;
  currentRoundRequestMsgId.value = '';

  messages.value.push({
    id: nowId(),
    role: 'user',
    text: displayText,
    image: selectedKind === 'image' ? (img || undefined) : undefined,
    video: selectedKind === 'video' ? (img || undefined) : undefined,
    ts: Date.now(),
  });

  const assistantId = nowId();
  messages.value.push({ id: assistantId, role: 'model', text: '', ts: Date.now() });

  /**
   * 与 OpenClaw 联调面板一致：先确保有 session → 连 SSE（或复用连接）→ POST send → 等本轮 done。
   * H5 用 fetch 真流式；小程序等整包收 SSE，仍按同一顺序调用接口。
   */
  try {
    if (currentRoundIsStatus.value) {
      // 让“查询状态”有短暂思考感，并避免极端情况下过早触发导致首包时序异常。
      await sleep(650);
    }
    const streamSessionId = await ensureChatSessionId(device);

    const roundWait = new Promise<void>((resolve, reject) => {
      rejectRoundWait = reject;
      roundDoneNotifier = () => {
        resolve();
        roundDoneNotifier = null;
        rejectRoundWait = null;
      };
    });

    try {
      const inputAttachments =
        img && selectedKind === 'image'
          ? [
              {
                mediaId: refMediaId,
                role: 'reference' as const,
                ...(refPreviewForSend ? { previewUrl: refPreviewForSend } : {}),
              },
            ]
          : undefined;
      /** 设备侧若未消费 input_attachments，至少在 text 中带可访问的媒体链，便于多模态/联网模型理解 */
      const textForApi =
        img && refPreviewForSend
          ? selectedKind === 'video'
            ? `${text}\n\n（用户参考视频直链，请下载该 MP4 用于发布等操作，勿当作静态图）\n${refPreviewForSend}`
            : `${text}\n\n（用户参考图 URL，请结合画面理解）\n${refPreviewForSend}`
          : text;

      if (useLongLivedSse) {
        await ensureLongLivedChatStream(device, streamSessionId);
        sseTargetAssistantId.value = assistantId;
        roundPayloadArmed.value = true;
        await chatSend({
          deviceUuid: device,
          sessionId: streamSessionId,
          text: textForApi,
          stream: true,
          inputAttachments,
        }).then((sent) => {
          const sentMsgId = String(sent.msgId || '').trim();
          if (sentMsgId) {
            currentRoundRequestMsgId.value = sentMsgId;
            bindAssistantRequestMsgId(assistantId, sentMsgId);
          }
          const sid = (sent.sessionId || '').trim();
          if (sid) {
            try {
              uni.setStorageSync(chatSessionStorageKey(device), sid);
            } catch {
              /* ignore */
            }
          }
          return sent;
        });
      } else {
        // App / mini-program: per-round stream, but still subscribe first to avoid losing early chunks.
        await forceCloseLongLivedSseConnection();
        const canonicalSession = streamSessionId;
        const ac = createAbortController();
        streamCtrl.value = ac;
        sseTargetAssistantId.value = assistantId;
        const streamTask = consumeChatStream(
          device,
          canonicalSession,
          (pl) => {
            deliverSsePayload(pl);
          },
          ac.signal,
          {
            longLived: false,
            onRoundDone: () => {
              roundDoneNotifier?.();
            },
            onRawLine: (line) => {
              maybeRenderFromRawSseLine(line);
            },
            onTransport: (t) => {
              debugBranch.value = t;
              pushDebug(`transport=${t}`);
            },
          }
        )
          .then(() => {
            // Some servers close after a full answer without explicit done event.
            roundDoneNotifier?.();
          })
          .catch((err) => {
            rejectRoundWait?.(new Error(`SSE 失败: ${String((err as Error)?.message || err)}`));
            throw err;
          })
          .finally(() => {
            if (streamCtrl.value === ac) streamCtrl.value = null;
          });
        void streamTask;
        roundPayloadArmed.value = true;
        await chatSend({
          deviceUuid: device,
          sessionId: canonicalSession,
          text: textForApi,
          stream: true,
          inputAttachments,
        }).then((sent) => {
          const sentMsgId = String(sent.msgId || '').trim();
          if (sentMsgId) {
            currentRoundRequestMsgId.value = sentMsgId;
            bindAssistantRequestMsgId(assistantId, sentMsgId);
          }
          const sid = (sent.sessionId || canonicalSession).trim();
          if (sid) {
            try {
              uni.setStorageSync(chatSessionStorageKey(device), sid);
            } catch {
              /* ignore */
            }
          }
          return sent;
        });
      }

      await Promise.race([
        roundWait,
        new Promise<void>((_, rej) =>
          setTimeout(() => rej(new Error(t('ai.err_timeout'))), 300_000)
        ),
      ]);
    } catch (e) {
      roundDoneNotifier = null;
      rejectRoundWait = null;
      throw e;
    }
  } catch (e) {
    if (
      e instanceof Error &&
      (e.message === 'stopped' || e.message === 'SSE 已断开')
    ) {
      return;
    }
    const idx = messages.value.findIndex((m) => m.id === assistantId);
    if (idx >= 0) {
      const row = messages.value[idx];
      row.text = formatApiFailure(e, e instanceof Error ? e.message : t('ai.err_request'));
      pushDebug(`error ${row.text.slice(0, 120)}`);
    }
  } finally {
    sendStartLock.value = false;
    streaming.value = false;
    roundPayloadArmed.value = false;
    roundStructuredPayloadSeen.value = false;
    currentRoundRequestMsgId.value = '';
    currentRoundIsStatus.value = false;
    sseTargetAssistantId.value = null;
    roundDoneNotifier = null;
    rejectRoundWait = null;
  }
}

/**
 * 同一会话复用 GET stream（OpenClaw 长连接）。
 * 异常断线时在 `catch` 里按指数退避自动重连；用户点「停止SSE」或「停止」则不再重连。
 */
async function ensureLongLivedChatStream(device: string, sessionId: string) {
  sseManualStop.value = false;
  activeSseContext.value = { device, sessionId };
  clearSseReconnectTimer();
  sseReconnectAttempt.value = 0;

  await closeLongLivedSseIfKeyMismatch(device, sessionId);

  const key = `${device}::${sessionId}`;
  if (longStreamKey.value === key && streamCtrl.value && !streamCtrl.value.signal.aborted) {
    return;
  }
  await tryOpenLongLivedSse(device, sessionId);
}

function scheduleSseReconnect(device: string, sessionId: string) {
  if (sseManualStop.value) return;
  if (activeSseContext.value?.device !== device || activeSseContext.value?.sessionId !== sessionId) {
    return;
  }
  if (sseReconnectAttempt.value >= MAX_SSE_RECONNECT) {
    uni.showToast({ title: t('ai.toast_sse_retry'), icon: 'none' });
    return;
  }
  const attempt = sseReconnectAttempt.value;
  const delay = Math.min(30_000, 1000 * Math.pow(2, Math.min(attempt, 5)));
  sseReconnectAttempt.value = attempt + 1;
  clearSseReconnectTimer();
  sseReconnectPending.value = true;
  sseReconnectTimer = setTimeout(() => {
    sseReconnectTimer = null;
    sseReconnectPending.value = false;
    void tryOpenLongLivedSse(device, sessionId);
  }, delay);
}

function handleSseStreamError(ac: AbortControllerLike, device: string, sessionId: string) {
  if (streamCtrl.value !== ac) return;
  if (ac.signal.aborted) return;
  if (sseManualStop.value) return;
  if (activeSseContext.value?.device !== device || activeSseContext.value?.sessionId !== sessionId) {
    return;
  }
  scheduleSseReconnect(device, sessionId);
}

async function tryOpenLongLivedSse(device: string, sessionId: string) {
  if (sseManualStop.value) return;
  if (activeSseContext.value?.device !== device || activeSseContext.value?.sessionId !== sessionId) {
    return;
  }

  streamCtrl.value?.abort();
  await chatSseTeardown;

  if (sseManualStop.value) return;
  if (activeSseContext.value?.device !== device || activeSseContext.value?.sessionId !== sessionId) {
    return;
  }

  clearSseReconnectTimer();

  const myEpoch = ++chatSseEpoch;
  const ac = createAbortController();
  streamCtrl.value = ac;
  longStreamKey.value = `${device}::${sessionId}`;

  let resolveTeardown!: () => void;
  chatSseTeardown = new Promise<void>((resolve) => {
    resolveTeardown = resolve;
  });
  let teardownOnce = false;
  const markTeardown = () => {
    if (teardownOnce) return;
    teardownOnce = true;
    resolveTeardown();
  };

  let sawConnected = false;
  let resolvePrimed!: () => void;
  const primed = new Promise<void>((resolve) => {
    resolvePrimed = resolve;
    setTimeout(() => {
      if (!sawConnected) resolve();
    }, 12_000);
  });

  void consumeChatStream(
    device,
    sessionId,
    (pl) => {
      if (myEpoch !== chatSseEpoch) return;
      deliverSsePayload(pl);
    },
    ac.signal,
    {
      longLived: true,
      onRawLine: (line) => {
        if (myEpoch !== chatSseEpoch) return;
        maybeRenderFromRawSseLine(line);
      },
      onTransport: (t) => {
        if (myEpoch !== chatSseEpoch) return;
        debugBranch.value = t;
        pushDebug(`transport=${t}`);
      },
      onConnected: () => {
        if (myEpoch !== chatSseEpoch) return;
        if (sawConnected) return;
        sawConnected = true;
        sseReconnectAttempt.value = 0;
        sseReconnectPending.value = false;
        resolvePrimed();
      },
      onRoundDone: () => {
        if (myEpoch !== chatSseEpoch) return;
        roundDoneNotifier?.();
      },
    }
  )
    .catch(() => {
      if (myEpoch !== chatSseEpoch) return;
      handleSseStreamError(ac, device, sessionId);
    })
    .finally(() => {
      markTeardown();
      if (streamCtrl.value !== ac) return;
      streamCtrl.value = null;
      longStreamKey.value = '';
    });

  await primed;
}
</script>

<style scoped>
.page{min-height:100vh;background:var(--background);padding-bottom:calc(50px + env(safe-area-inset-bottom, 0px) + 70px);}
.header{
  position:fixed;left:0;right:0;top:var(--status-bar-height, 0px);z-index:40;
  max-width:512px;margin:0 auto;height:64px;padding:0 24px;
  display:flex;align-items:center;justify-content:space-between;
  background:rgba(255,255,255,.72);backdrop-filter:blur(18px);
  border-bottom:1px solid rgba(226,232,240,.55);
}
.header_left{display:flex;align-items:center;gap:10px;}
.icon_btn{width:40px;height:40px;border-radius:999px;display:flex;align-items:center;justify-content:center;}
.icon_back{margin-left:-8px;}
.ai_badge{display:flex;align-items:center;gap:10px;}
.ai_icon{width:32px;height:32px;border-radius:10px;background:rgba(0,89,187,.10);display:flex;align-items:center;justify-content:center;color:var(--primary);}
.title{display:block;font-size:13px;font-weight:800;color:var(--onSurface);line-height:14px;}
.status{display:block;margin-top:2px;font-size:10px;color:#22C55E;font-weight:700;}
.chat{
  position:fixed;left:0;right:0;top:calc(64px + var(--status-bar-height, 0px));
  bottom:calc(50px + env(safe-area-inset-bottom, 0px) + 118px);
  max-width:512px;margin:0 auto;
  padding-left:max(16px, env(safe-area-inset-left, 0px));
  padding-right:max(16px, env(safe-area-inset-right, 0px));
  box-sizing:border-box;
}
.chat_inner{padding:16px 0;}
.row{display:flex;gap:8px;align-items:flex-end;margin-bottom:14px;}
.row_user{
  justify-content:flex-end;
  width:100%;
  max-width:100%;
  box-sizing:border-box;
}
.avatar{
  width:32px;height:32px;min-width:32px;flex-shrink:0;border-radius:999px;
  background:#fff;border:1px solid rgba(226,232,240,.8);
  display:flex;align-items:center;justify-content:center;color:var(--primary);
  overflow:hidden;
}
.avatar_ai{
  border-color:rgba(226,232,240,.95);
  background:#0f172a;
}
.avatar_fill{
  width:100%;
  height:100%;
  display:block;
  border-radius:999px;
}
.avatar_ai .avatar_fill{
  image-rendering:pixelated;
  image-rendering:crisp-edges;
}
.avatar_fill_user{
  image-rendering:auto;
}
.avatar_user{background:rgba(0,89,187,.08);border-color:rgba(0,89,187,.12);color:var(--primary);font-weight:800;font-size:11px;}
.avatar_user_letter{
  font-weight:800;
  font-size:12px;
  line-height:1;
}
.bubble_wrap{max-width:75%;}
/** 气泡 +「我」头像 + gap 须落在屏内：限制用户气泡宽度 */
.row_user .bubble_wrap{
  max-width:min(75%, calc(100% - 44px));
  flex-shrink:1;
  min-width:72px;
}
.bubble{padding:14px 14px;border-radius:18px;box-shadow:0 1px 2px rgba(15,23,42,.05);}
.bubble_user{
  /* 小程序端强制高对比：避免变量/渐变异常时“有气泡无文字” */
  background:#e8f1ff !important;
  color:#0f172a !important;
  border:1px solid #3b82f6;
  border-bottom-right-radius:6px;
}
.row_user .txt{color:inherit !important;font-weight:600;}
.bubble_model{background:#fff;color:var(--onSurface);border:1px solid rgba(226,232,240,.6);border-bottom-left-radius:6px;min-width:0;}
.row_model .bubble_wrap{min-width:0;}
.txt{font-size:13px;line-height:18px;white-space:pre-wrap;}
.time{display:block;margin-top:4px;font-size:9px;color:#94A3B8;padding:0 6px;}
.img{max-width:100%;border-radius:10px;margin-bottom:8px;}
.att_slot{margin-top:10px;}
.att_slot:first-child{margin-top:0;}
.att_video{width:100%;max-width:100%;border-radius:12px;background:#0f172a;}
.att_img{max-width:100%;border-radius:12px;display:block;}
.att_link{padding:8px 0;font-size:12px;font-weight:700;color:var(--primary);}
.dots{display:flex;align-items:center;gap:6px;min-height:20px;padding:2px 0;}
.dot{width:6px;height:6px;border-radius:999px;background:rgba(0,89,187,.35);animation: cc_pulse 1s infinite;}
.dot2{animation-delay:.2s;}
.dot3{animation-delay:.4s;}
@keyframes cc_pulse{0%,100%{transform:scale(1)}50%{transform:scale(1.25)}}

.input_wrap{
  position:fixed;left:0;right:0;
  bottom:calc(50px + env(safe-area-inset-bottom, 0px) + 6px);
  z-index:45;
  max-width:512px;margin:0 auto;padding:0 14px;
}
.preview{padding:10px 14px;background:rgba(255,255,255,.86);border:1px solid rgba(226,232,240,.7);border-radius:22px;margin-bottom:10px;position:relative;}
.preview_img{width:80px;height:80px;border-radius:12px;}
.preview_video{
  width:100%;
  max-height:220px;
  border-radius:12px;
  background:#0f172a;
}
.preview_tip{display:block;margin-top:8px;font-size:11px;color:#475569;}
.preview_btn{
  margin-top:8px;
  padding:8px 10px;
  border-radius:10px;
  background:rgba(37,99,235,.1);
  color:#1d4ed8;
  font-size:12px;
  font-weight:700;
  display:inline-flex;
}
.preview_x{position:absolute;left:78px;top:4px;width:24px;height:24px;border-radius:999px;background:#ef4444;display:flex;align-items:center;justify-content:center;box-shadow:0 4px 12px rgba(239,68,68,.35);}
.preview_x_icon{transform:rotate(45deg);}
.chips{
  display:flex;flex-wrap:wrap;gap:8px;
  padding:8px 10px;
  margin-bottom:8px;
  border-radius:16px;
  background:rgba(255,255,255,.74);
  border:1px solid rgba(226,232,240,.72);
  backdrop-filter:blur(12px);
}
.chip{padding:6px 12px;border-radius:999px;background:#f8fafc;color:#475569;font-size:11px;font-weight:600;border:1px solid #e2e8f0;}
.chip_row{display:flex;align-items:center;gap:6px;}
.chip_dis{opacity:.5;}
.composer{
  display:flex;align-items:center;gap:8px;
  background:rgba(255,255,255,.92);
  backdrop-filter:blur(20px);
  border:1px solid rgba(226,232,240,.9);
  border-radius:24px;
  padding:8px 10px;
  box-shadow:0 10px 28px rgba(15,23,42,.10);
}
.plus{width:36px;height:36px;border-radius:999px;display:flex;align-items:center;justify-content:center;color:#94A3B8;}
.field{
  flex:1;
  background:#fff;
  border-radius:16px;
  padding:9px 12px;
  border:1px solid #e2e8f0;
}
.inp{font-size:13px;color:var(--onSurface);}
.send{width:36px;height:36px;border-radius:999px;display:flex;align-items:center;justify-content:center;background:#f1f5f9;color:#94a3b8;border:1px solid #e2e8f0;}
.send_on{
  background:#2563EB !important;
  background:var(--primary) !important;
  color:#fff;
  border-color:#1d4ed8;
  box-shadow:0 8px 16px rgba(0,89,187,.24);
}
.send_txt{
  color:#94a3b8;
  font-size:18px;
  line-height:1;
  font-weight:800;
}
.send_txt_on{
  color:#111111;
}

.menu_mask{position:fixed;inset:0;background:rgba(0,0,0,.40);z-index:60;display:flex;align-items:flex-end;justify-content:center;padding:0 12px 24px;}
.menu_sheet{width:100%;max-width:512px;}
.menu_card{background:rgba(255,255,255,.92);backdrop-filter:blur(12px);border-radius:24px;overflow:hidden;margin-bottom:10px;box-shadow:0 20px 40px rgba(15,23,42,.12);}
.menu_head{padding:20px 24px 18px;text-align:center;border-bottom:1px solid #f1f5f9;}
.menu_session{display:block;font-size:16px;font-weight:800;color:#64748b;margin-bottom:4px;}
.menu_title{display:block;font-size:14px;font-weight:600;color:#475569;margin-bottom:8px;}
.menu_sub{display:block;font-size:12px;color:#94a3b8;line-height:1.5;}
.menu_danger{padding:16px;text-align:center;font-size:18px;font-weight:800;color:#ef4444;}
.menu_danger:active{background:#f8fafc;}
.menu_btn{background:rgba(255,255,255,.92);backdrop-filter:blur(12px);border-radius:24px;padding:16px;text-align:center;font-size:18px;font-weight:800;color:#3b82f6;margin-bottom:10px;box-shadow:0 12px 28px rgba(15,23,42,.08);}
.dbg_panel{
  position:fixed;
  left:8px;
  right:8px;
  top:calc(var(--status-bar-height, 0px) + 68px);
  z-index:9999;
  background:rgba(185,28,28,.92);
  border-radius:10px;
  padding:8px;
  max-height:170px;
}
.dbg_title{display:block;color:#93c5fd;font-size:11px;font-weight:700;}
.dbg_line{display:block;color:#e2e8f0;font-size:10px;line-height:1.4;}
.dbg_log_box{margin-top:6px;max-height:86px;}
.dbg_log_item{display:block;color:#cbd5e1;font-size:9px;line-height:1.3;}

/* #ifdef MP-WEIXIN */
.header{
  /* 为微信胶囊按钮预留空间，避免右上角菜单被遮住 */
  padding-right:104px;
}
.header_left{
  max-width:calc(100% - 110px);
}
.chat{
  /* 微信原生 tabBar 已占位，不再额外 +50，避免输入区与底栏之间出现大空隙 */
  bottom:calc(env(safe-area-inset-bottom, 0px) + 126px);
  padding-left:12px;
  padding-right:12px;
}
.chat_inner{
  padding:14px 0;
}
.input_wrap{
  bottom:2px;
  padding:0 10px;
}
.chips{
  gap:10px;
  padding:10px 12px;
  margin-bottom:10px;
  border-radius:18px;
}
.chip{
  padding:8px 14px;
  font-size:12px;
}
.composer{
  border-radius:26px;
  padding:10px 12px;
}
.plus,.send{
  width:40px;
  height:40px;
}
.field{
  border-radius:18px;
  padding:10px 12px;
}
.inp{
  font-size:14px;
}
/* #endif */
</style>
