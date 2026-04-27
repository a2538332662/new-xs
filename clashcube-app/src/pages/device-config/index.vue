<template>
  <view class="page">
    <view class="header">
      <view class="icon_btn" @click="back"><text>‹</text></view>
      <text class="head_title font-headline">{{ t('dc.title') }}</text>
      <view class="icon_btn" />
    </view>

    <view class="content">
      <view v-if="loadErr" class="banner_err">
        <text>{{ loadErr }}</text>
      </view>

      <view v-if="alreadyActivated && !loadErr" class="banner_ok">
        <text class="banner_ok_title">{{ t('dc.banner_ok_title') }}</text>
        <text class="banner_ok_sub">{{ t('dc.banner_ok_sub') }}</text>
      </view>

      <view class="card">
        <text class="title">{{ t('dc.section_capability') }}</text>
        <text class="hint card_hint">{{ t('dc.card_hint') }}</text>
        <text class="mono">{{ t('dc.status_label') }}{{ capabilityStatus }}</text>
        <text class="mono">{{ t('dc.chat_label') }}{{ chatEnabled ? t('dc.chat_on') : t('dc.chat_off') }}</text>
        <text v-if="masked" class="masked">{{ t('dc.masked_prefix') }}{{ masked }}</text>
        <text v-if="llmDisplay" class="masked">llmModel：{{ llmDisplay }}</text>
        <text v-if="chatModelDisplay" class="mono">chatModel：{{ chatModelDisplay }}</text>
        <text v-if="imageModelDisplay" class="mono">imageModel：{{ imageModelDisplay }}</text>
        <text v-if="imageGenDisplay" class="mono">imageGenerationModel：{{ imageGenDisplay }}</text>
        <text v-if="videoGenDisplay" class="mono">videoGenerationModel：{{ videoGenDisplay }}</text>
        <text v-if="baseUrlDisplay" class="mono">providerBaseUrl：{{ baseUrlDisplay }}</text>
        <text v-if="apiTypeDisplay" class="mono">providerApiType：{{ apiTypeDisplay }}</text>
        <text v-if="providerEnvDisplay" class="mono">providerApiKeyEnv：{{ providerEnvDisplay }}</text>
      </view>

      <view class="card">
        <text class="title">{{ t('dc.section_device') }}</text>
        <text class="mono">{{ deviceUuid || t('dc.no_device') }}</text>
      </view>

      <view class="card">
        <view class="collapse_head" @click="toggleMiniMax">
          <text class="title">MiniMax</text>
          <text class="collapse_icon" :class="{ open: miniMaxOpen }">{{ miniMaxOpen ? '▾' : '▸' }}</text>
        </view>
        <view class="collapse_body" :class="{ open: miniMaxOpen }">
          <view class="collapse_inner">
        <view class="field_plain">
          <text class="lbl">mockApiKey</text>
          <view class="field field_tight">
            <input v-model="miniMaxApiKeyInput" class="inp" :password="!miniMaxShowKey" placeholder="请输入API" />
            <view class="eye" @click="miniMaxShowKey = !miniMaxShowKey"><text>{{ miniMaxShowKey ? '🙈' : '👁' }}</text></view>
          </view>
        </view>
        <view class="btn_primary" @click="activateProvider('minimax')">
          <text>{{ saving ? t('dc.saving') : activateBtnLabel }}</text>
        </view>
          </view>
        </view>
      </view>

      <view class="card">
        <view class="collapse_head" @click="toggleKimi">
          <text class="title">Kimi</text>
          <text class="collapse_icon" :class="{ open: kimiOpen }">{{ kimiOpen ? '▾' : '▸' }}</text>
        </view>
        <view class="collapse_body" :class="{ open: kimiOpen }">
          <view class="collapse_inner">
        <view class="field_plain">
          <text class="lbl">mockApiKey</text>
          <view class="field field_tight">
            <input v-model="kimiApiKeyInput" class="inp" :password="!kimiShowKey" placeholder="请输入API" />
            <view class="eye" @click="kimiShowKey = !kimiShowKey"><text>{{ kimiShowKey ? '🙈' : '👁' }}</text></view>
          </view>
        </view>
        <view class="btn_primary" @click="activateProvider('kimi')">
          <text>{{ saving ? t('dc.saving') : activateBtnLabel }}</text>
        </view>
          </view>
        </view>
      </view>

      <view class="btn_row">
        <view class="btn_secondary" @click="load"><text>{{ t('dc.query') }}</text></view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { locale, t } from '@/locale/appLocale';
import { onShow } from '@dcloudio/uni-app';
import {
  getAccountCapability,
  postMockActivateKey,
  type AccountCapability,
  type MockActivateKeyBody,
} from '@/api/account';
import { getChatSession } from '@/api/chat';
import { getCurrentDeviceUuid } from '@/api/device';
import { MOCK_CAPABILITY_DEFAULTS } from '@/constants/mockCapabilityDefaults';
import { isMockAuthEnabled } from '@/config/api';
import { ApiError, formatApiFailure } from '@/utils/ApiError';
import { getStoredBearerToken } from '@/utils/authToken';
import { chatSessionStorageKey } from '@/utils/chatSessionStorage';

type ProviderKind = 'minimax' | 'kimi';

const mockApiKeyCacheStorageKey = 'dc_mock_api_key_by_account_provider_v2';
const legacyMockApiKeyCacheStorageKey = 'dc_mock_api_key_by_account_v1';
const authScopeStorageKey = 'cc_auth_scope_v1';

const PROVIDER_PRESETS: Record<
  ProviderKind,
  {
    llmModel: string;
    chatModel: string;
    providerBaseUrl: string;
    providerApiType: string;
  }
> = {
  minimax: {
    llmModel: 'minimax/MiniMax-M2.7',
    chatModel: 'minimax/MiniMax-M2.7',
    providerBaseUrl: '',
    providerApiType: '',
  },
  kimi: {
    llmModel: 'moonshot/kimi-k2.5',
    chatModel: 'moonshot/kimi-k2.5',
    providerBaseUrl: 'https://api.moonshot.cn/v1',
    providerApiType: 'openai-completions',
  },
};

const deviceUuid = ref('');
const masked = ref('');
const llmDisplay = ref('');
const capabilityStatus = ref('—');
const chatEnabled = ref(false);
const miniMaxApiKeyInput = ref('');
const kimiApiKeyInput = ref('');
const gatewayToken = ref<string>(MOCK_CAPABILITY_DEFAULTS.mockGatewayToken);
const llmModel = ref<string>(MOCK_CAPABILITY_DEFAULTS.mockLlmModel);
const chatModel = ref<string>(MOCK_CAPABILITY_DEFAULTS.mockChatModel);
const imageModel = ref<string>(MOCK_CAPABILITY_DEFAULTS.mockImageModel);
const imageGenerationModel = ref<string>(MOCK_CAPABILITY_DEFAULTS.mockImageGenerationModel);
const providerBaseUrl = ref<string>(MOCK_CAPABILITY_DEFAULTS.mockProviderBaseUrl);
const providerApiType = ref<string>(MOCK_CAPABILITY_DEFAULTS.mockProviderApiType);
const providerApiKey = ref<string>(MOCK_CAPABILITY_DEFAULTS.mockProviderApiKey);
const providerApiKeyEnv = ref<string>(MOCK_CAPABILITY_DEFAULTS.mockProviderApiKeyEnv);
const miniMaxShowKey = ref(false);
const kimiShowKey = ref(false);
const baseUrlDisplay = ref('');
const chatModelDisplay = ref('');
const imageModelDisplay = ref('');
const imageGenDisplay = ref('');
const videoGenDisplay = ref('');
const apiTypeDisplay = ref('');
const providerEnvDisplay = ref('');
const loadErr = ref('');
const saving = ref(false);
const miniMaxOpen = ref(false);
const kimiOpen = ref(false);

/** 以后端 chatEnabled 为准，兼容不同 capabilityStatus 文案 */
const alreadyActivated = computed(() => !loadErr.value && chatEnabled.value);

const activateBtnLabel = computed(() => {
  void locale.value;
  return alreadyActivated.value ? t('dc.activate_update') : t('dc.activate_new');
});

function back() {
  uni.navigateBack({ delta: 1 });
}

function toggleMiniMax() {
  miniMaxOpen.value = !miniMaxOpen.value;
}

function toggleKimi() {
  kimiOpen.value = !kimiOpen.value;
}

function orNull(s: string): string | null {
  const t = s.trim();
  return t.length ? t : null;
}

function decodeBase64Url(input: string): string {
  const b64 = input.replace(/-/g, '+').replace(/_/g, '/');
  const padded = b64 + '='.repeat((4 - (b64.length % 4)) % 4);
  try {
    if (typeof atob === 'function') {
      return atob(padded);
    }
  } catch {
    /* ignore */
  }
  return '';
}

function currentAccountKey(): string {
  try {
    const scope = String(uni.getStorageSync(authScopeStorageKey) || '').trim();
    if (scope) return `scope:${scope}`;
  } catch {
    /* ignore */
  }
  const token = getStoredBearerToken();
  if (!token) return '';
  const parts = token.split('.');
  if (parts.length < 2) return '';
  const payloadRaw = decodeBase64Url(parts[1]);
  if (!payloadRaw) return '';
  try {
    const payload = JSON.parse(payloadRaw) as Record<string, unknown>;
    const sub = String(payload.sub || '').trim();
    if (sub) return `sub:${sub}`;
    const email = String(payload.email || '').trim();
    if (email) return `email:${email}`;
  } catch {
    return '';
  }
  return '';
}

function providerCacheKey(accountKey: string, provider: ProviderKind): string {
  return `${accountKey}::${provider}`;
}

function getMockApiKeyCache(): Record<string, string> {
  try {
    const raw = uni.getStorageSync(mockApiKeyCacheStorageKey);
    if (!raw) return {};
    if (typeof raw === 'string') {
      const obj = JSON.parse(raw) as Record<string, string>;
      return obj && typeof obj === 'object' ? obj : {};
    }
    if (typeof raw === 'object') {
      return raw as Record<string, string>;
    }
  } catch {
    /* ignore */
  }
  return {};
}

function getLegacyMockApiKeyCache(): Record<string, string> {
  try {
    const raw = uni.getStorageSync(legacyMockApiKeyCacheStorageKey);
    if (!raw) return {};
    if (typeof raw === 'string') {
      const obj = JSON.parse(raw) as Record<string, string>;
      return obj && typeof obj === 'object' ? obj : {};
    }
    if (typeof raw === 'object') {
      return raw as Record<string, string>;
    }
  } catch {
    /* ignore */
  }
  return {};
}

function setMockApiKeyCache(cache: Record<string, string>) {
  try {
    uni.setStorageSync(mockApiKeyCacheStorageKey, cache);
  } catch {
    /* ignore */
  }
}

function hydrateApiKeyForCurrentAccount() {
  const key = currentAccountKey();
  if (!key) {
    miniMaxApiKeyInput.value = '';
    kimiApiKeyInput.value = '';
    return;
  }
  const cache = getMockApiKeyCache();
  const legacyCache = getLegacyMockApiKeyCache();
  miniMaxApiKeyInput.value = (cache[providerCacheKey(key, 'minimax')] || legacyCache[key] || '').trim();
  kimiApiKeyInput.value = (cache[providerCacheKey(key, 'kimi')] || '').trim();
}

function persistApiKeyForCurrentAccount(provider: ProviderKind, apiKey: string) {
  const key = currentAccountKey();
  if (!key) return;
  const cache = getMockApiKeyCache();
  cache[providerCacheKey(key, provider)] = apiKey;
  setMockApiKeyCache(cache);
}

function getProviderApiKeyInput(provider: ProviderKind): string {
  return (provider === 'minimax' ? miniMaxApiKeyInput.value : kimiApiKeyInput.value).trim();
}

function applyProviderPreset(provider: ProviderKind) {
  const preset = PROVIDER_PRESETS[provider];
  llmModel.value = preset.llmModel;
  chatModel.value = preset.chatModel;
  providerBaseUrl.value = preset.providerBaseUrl;
  providerApiType.value = preset.providerApiType;
  providerApiKeyEnv.value = '';
}

function applyCapabilityToForm(cap: AccountCapability) {
  masked.value = cap.apiKeyMasked || '';
  llmDisplay.value = cap.llmModel || '';
  chatModelDisplay.value = (cap.chatModel || '').trim();
  imageModelDisplay.value = (cap.imageModel || '').trim();
  imageGenDisplay.value = (cap.imageGenerationModel || '').trim();
  videoGenDisplay.value = (cap.videoGenerationModel || '').trim();
  baseUrlDisplay.value = (cap.providerBaseUrl || '').trim();
  apiTypeDisplay.value = (cap.providerApiType || '').trim();
  providerEnvDisplay.value = (cap.providerApiKeyEnv || '').trim();
  if (baseUrlDisplay.value) providerBaseUrl.value = baseUrlDisplay.value;
  if (chatModelDisplay.value) chatModel.value = chatModelDisplay.value;
  else if (llmDisplay.value) chatModel.value = llmDisplay.value;
  if (imageModelDisplay.value) imageModel.value = imageModelDisplay.value;
  if (imageGenDisplay.value) imageGenerationModel.value = imageGenDisplay.value;
  if (apiTypeDisplay.value) providerApiType.value = apiTypeDisplay.value;
  if (providerEnvDisplay.value) providerApiKeyEnv.value = providerEnvDisplay.value;
}

async function load() {
  loadErr.value = '';
  deviceUuid.value = getCurrentDeviceUuid();
  hydrateApiKeyForCurrentAccount();
  if (isMockAuthEnabled()) {
    capabilityStatus.value = 'MOCK';
    chatEnabled.value = true;
    baseUrlDisplay.value = '';
    chatModelDisplay.value = '';
    imageModelDisplay.value = '';
    imageGenDisplay.value = '';
    videoGenDisplay.value = '';
    apiTypeDisplay.value = '';
    providerEnvDisplay.value = '';
    loadErr.value = '';
    return;
  }
  try {
    const cap = await getAccountCapability();
    capabilityStatus.value = String(cap.capabilityStatus || '—');
    chatEnabled.value = !!cap.chatEnabled;
    applyCapabilityToForm(cap);
  } catch (e) {
    loadErr.value = e instanceof ApiError ? e.message : t('dc.load_fail');
    capabilityStatus.value = '—';
    chatEnabled.value = false;
    baseUrlDisplay.value = '';
    chatModelDisplay.value = '';
    imageModelDisplay.value = '';
    imageGenDisplay.value = '';
    videoGenDisplay.value = '';
    apiTypeDisplay.value = '';
    providerEnvDisplay.value = '';
  }
}

async function activateProvider(provider: ProviderKind) {
  const apiKey = getProviderApiKeyInput(provider);
  if (!apiKey) {
    uni.showToast({ title: t('dc.toast_need_key'), icon: 'none' });
    return;
  }
  applyProviderPreset(provider);
  if (!llmModel.value.trim()) {
    uni.showToast({ title: t('dc.toast_need_llm'), icon: 'none' });
    return;
  }
  saving.value = true;
  try {
    const body: MockActivateKeyBody = {
      apiKey,
      llmModel: llmModel.value.trim(),
      gatewayToken: orNull(gatewayToken.value),
      chatModel: orNull(chatModel.value),
      imageModel: orNull(imageModel.value),
      imageGenerationModel: orNull(imageGenerationModel.value),
      videoGenerationModel: orNull(videoGenDisplay.value),
      providerBaseUrl: orNull(providerBaseUrl.value),
      providerApiType: orNull(providerApiType.value),
      providerApiKey: apiKey,
      providerApiKeyEnv: orNull(providerApiKeyEnv.value),
    };
    const res = await postMockActivateKey(body);
    const cap = res.capability;
    capabilityStatus.value = String(cap.capabilityStatus || '—');
    chatEnabled.value = !!cap.chatEnabled;
    applyCapabilityToForm(cap);
    persistApiKeyForCurrentAccount(provider, apiKey);
    providerApiKey.value = '';
    deviceUuid.value = getCurrentDeviceUuid();
    const dev = deviceUuid.value.trim();
    let sessionSuffix = '';
    if (dev && !isMockAuthEnabled()) {
      try {
        const sess = await getChatSession(dev);
        const sid = (sess.sessionId || '').trim();
        if (sid) {
          uni.setStorageSync(chatSessionStorageKey(dev), sid);
          sessionSuffix = t('dc.session_ready');
        }
      } catch {
        sessionSuffix = t('dc.session_fail');
      }
    }
    uni.showToast({
      title: `${t('dc.activate_ok', { count: String(res.syncedDeviceCount ?? 0) })}${sessionSuffix}`,
      icon: 'none',
      duration: sessionSuffix ? 2500 : 2000,
    });
  } catch (e) {
    uni.showToast({
      title: formatApiFailure(e, t('dc.activate_fail')),
      icon: 'none',
    });
  } finally {
    saving.value = false;
  }
}

onMounted(() => {
  load();
});

onShow(() => {
  load();
});
</script>

<style scoped>
.page {
  min-height: 100vh;
  background: var(--background);
  padding-bottom: 40px;
}
.header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  max-width: 512px;
  margin: 0 auto;
  height: 56px;
  padding: 0 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  z-index: 40;
  background: #fff;
  border-bottom: 1px solid rgba(241, 245, 249, 0.95);
}
.icon_btn {
  width: 36px;
  height: 36px;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--onSurfaceVariant);
}
.head_title {
  font-weight: 800;
  font-size: 16px;
  color: #0f172a;
}
.content {
  padding-top: 72px;
  padding-left: 16px;
  padding-right: 16px;
  max-width: 512px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.banner_err {
  padding: 12px 14px;
  border-radius: 12px;
  background: #fef2f2;
  color: #b91c1c;
  font-size: 13px;
}
.banner_ok {
  padding: 12px 14px;
  border-radius: 12px;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
}
.banner_ok_title {
  display: block;
  font-size: 13px;
  font-weight: 800;
  color: #065f46;
}
.banner_ok_sub {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: #047857;
  line-height: 1.45;
}
.card {
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  border: 1px solid rgba(241, 245, 249, 0.95);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}
.title {
  display: block;
  font-size: 15px;
  font-weight: 700;
  color: #0f172a;
}
.collapse_head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.collapse_icon {
  font-size: 16px;
  color: #64748b;
  font-weight: 700;
  transition: transform 0.22s ease;
}
.collapse_icon.open {
  transform: rotate(90deg);
}
.collapse_body {
  max-height: 0;
  opacity: 0;
  overflow: hidden;
  transition: max-height 0.28s ease, opacity 0.2s ease;
}
.collapse_body.open {
  max-height: 980px;
  opacity: 1;
  margin-top: 6px;
}
.collapse_inner {
  padding-top: 2px;
}
.mono {
  display: block;
  margin-top: 0;
  font-size: 12px;
  color: #64748b;
  word-break: break-all;
}
.hint {
  display: block;
  margin-top: 8px;
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.4;
}
.card_hint {
  margin-top: 0;
  margin-bottom: 4px;
}
.masked {
  display: block;
  margin-top: 8px;
  font-size: 13px;
  color: #334155;
}
.field {
  position: relative;
  margin-top: 12px;
  background: var(--surfaceLow);
  border-radius: 12px;
  padding: 12px 40px 12px 14px;
}
.field_tight {
  margin-top: 8px;
}
.field_plain {
  margin-top: 12px;
}
.lbl {
  display: block;
  font-size: 11px;
  font-weight: 700;
  color: #94a3b8;
  margin-bottom: 6px;
}
.inp {
  font-size: 14px;
  color: var(--onSurface);
}
.inp_plain {
  width: 100%;
  padding: 12px 14px;
  background: var(--surfaceLow);
  border-radius: 12px;
  font-size: 14px;
}
.inp_readonly {
  color: #64748b;
  font-size: 13px;
  font-weight: 600;
}
.eye {
  position: absolute;
  right: 12px;
  top: 12px;
  opacity: 0.55;
}
.btn_row {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 8px;
  align-items: stretch;
}
.btn_secondary {
  width: 100%;
  box-sizing: border-box;
  border-radius: 16px;
  padding: 14px 16px;
  text-align: center;
  border: 1px solid #e2e8f0;
  background: #fff;
  color: #334155;
  font-weight: 800;
  font-size: 14px;
}
.btn_primary {
  margin-top: 8px;
  border-radius: 16px;
  padding: 16px;
  text-align: center;
  background: linear-gradient(135deg, var(--primary), var(--primaryContainer));
  color: var(--onPrimary);
  font-weight: 800;
  font-size: 15px;
}
.btn_primary_inline {
  flex: 1;
  margin-top: 0;
}
</style>
