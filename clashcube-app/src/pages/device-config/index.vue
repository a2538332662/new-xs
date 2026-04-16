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
        <text class="title">{{ t('dc.section_activate') }}</text>
        <text class="hint">{{ t('dc.activate_hint') }}</text>
        <view class="field_plain">
          <text class="lbl">mockApiKey</text>
          <view class="field field_tight">
            <input v-model="apiKeyInput" class="inp" :password="!showKey" placeholder="sk-…" />
            <view class="eye" @click="showKey = !showKey"><text>{{ showKey ? '🙈' : '👁' }}</text></view>
          </view>
        </view>
        <view class="field_plain">
          <text class="lbl">mockGatewayToken</text>
          <input v-model="gatewayToken" class="inp_plain" placeholder="123456" />
        </view>
        <view class="field_plain">
          <text class="lbl">mockLlmModel</text>
          <input v-model="llmModel" class="inp_plain" placeholder="moonshot/kimi-k2.5" />
        </view>
        <view class="field_plain">
          <text class="lbl">mockChatModel</text>
          <input v-model="chatModel" class="inp_plain" :placeholder="t('dc.ph_chat_model')" />
        </view>
        <view class="field_plain">
          <text class="lbl">mockImageModel</text>
          <input v-model="imageModel" class="inp_plain" :placeholder="t('dc.ph_image_model')" />
        </view>
        <view class="field_plain">
          <text class="lbl">mockImageGenerationModel</text>
          <input v-model="imageGenerationModel" class="inp_plain" :placeholder="t('dc.ph_image_gen')" />
        </view>
        <view class="field_plain">
          <text class="lbl">mockVideoGenerationModel</text>
          <input v-model="videoGenerationModel" class="inp_plain" :placeholder="t('dc.ph_video')" />
        </view>
        <view class="field_plain">
          <text class="lbl">mockProviderBaseUrl</text>
          <input v-model="providerBaseUrl" class="inp_plain" placeholder="https://api.moonshot.cn/v1" />
        </view>
        <view class="field_plain">
          <text class="lbl">mockProviderApiType</text>
          <input v-model="providerApiType" class="inp_plain" :placeholder="t('dc.ph_api_type')" />
        </view>
        <view class="field_plain">
          <text class="lbl">mockProviderApiKey</text>
          <input v-model="providerApiKey" class="inp_plain" :placeholder="t('dc.ph_provider_key')" />
        </view>
        <view class="field_plain">
          <text class="lbl">mockProviderApiKeyEnv</text>
          <input v-model="providerApiKeyEnv" class="inp_plain" :placeholder="t('dc.ph_empty')" />
        </view>
      </view>

      <view class="btn_row">
        <view class="btn_secondary" @click="load"><text>{{ t('dc.query') }}</text></view>
        <view class="btn_primary btn_primary_inline" @click="activate">
          <text>{{ saving ? t('dc.saving') : activateBtnLabel }}</text>
        </view>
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
import { chatSessionStorageKey } from '@/utils/chatSessionStorage';

const deviceUuid = ref('');
const masked = ref('');
const llmDisplay = ref('');
const capabilityStatus = ref('—');
const chatEnabled = ref(false);
const apiKeyInput = ref(MOCK_CAPABILITY_DEFAULTS.mockApiKey);
const gatewayToken = ref(MOCK_CAPABILITY_DEFAULTS.mockGatewayToken);
const llmModel = ref(MOCK_CAPABILITY_DEFAULTS.mockLlmModel);
const chatModel = ref(MOCK_CAPABILITY_DEFAULTS.mockChatModel);
const imageModel = ref(MOCK_CAPABILITY_DEFAULTS.mockImageModel);
const imageGenerationModel = ref(MOCK_CAPABILITY_DEFAULTS.mockImageGenerationModel);
const videoGenerationModel = ref(MOCK_CAPABILITY_DEFAULTS.mockVideoGenerationModel);
const providerBaseUrl = ref(MOCK_CAPABILITY_DEFAULTS.mockProviderBaseUrl);
const providerApiType = ref(MOCK_CAPABILITY_DEFAULTS.mockProviderApiType);
const providerApiKey = ref(MOCK_CAPABILITY_DEFAULTS.mockProviderApiKey);
const providerApiKeyEnv = ref(MOCK_CAPABILITY_DEFAULTS.mockProviderApiKeyEnv);
const showKey = ref(false);
const baseUrlDisplay = ref('');
const chatModelDisplay = ref('');
const imageModelDisplay = ref('');
const imageGenDisplay = ref('');
const videoGenDisplay = ref('');
const apiTypeDisplay = ref('');
const providerEnvDisplay = ref('');
const loadErr = ref('');
const saving = ref(false);

/** 以后端 chatEnabled 为准，兼容不同 capabilityStatus 文案 */
const alreadyActivated = computed(() => !loadErr.value && chatEnabled.value);

const activateBtnLabel = computed(() => {
  void locale.value;
  return alreadyActivated.value ? t('dc.activate_update') : t('dc.activate_new');
});

function back() {
  uni.navigateBack({ delta: 1 });
}

function orNull(s: string): string | null {
  const t = s.trim();
  return t.length ? t : null;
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
  if (videoGenDisplay.value) videoGenerationModel.value = videoGenDisplay.value;
  if (apiTypeDisplay.value) providerApiType.value = apiTypeDisplay.value;
  if (providerEnvDisplay.value) providerApiKeyEnv.value = providerEnvDisplay.value;
}

async function load() {
  loadErr.value = '';
  deviceUuid.value = getCurrentDeviceUuid();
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

async function activate() {
  if (!apiKeyInput.value.trim()) {
    uni.showToast({ title: t('dc.toast_need_key'), icon: 'none' });
    return;
  }
  if (!llmModel.value.trim()) {
    uni.showToast({ title: t('dc.toast_need_llm'), icon: 'none' });
    return;
  }
  saving.value = true;
  try {
    const body: MockActivateKeyBody = {
      apiKey: apiKeyInput.value.trim(),
      llmModel: llmModel.value.trim(),
      gatewayToken: orNull(gatewayToken.value),
      chatModel: orNull(chatModel.value),
      imageModel: orNull(imageModel.value),
      imageGenerationModel: orNull(imageGenerationModel.value),
      videoGenerationModel: orNull(videoGenerationModel.value),
      providerBaseUrl: orNull(providerBaseUrl.value),
      providerApiType: orNull(providerApiType.value),
      providerApiKey: orNull(providerApiKey.value),
      providerApiKeyEnv: orNull(providerApiKeyEnv.value),
    };
    const res = await postMockActivateKey(body);
    const cap = res.capability;
    capabilityStatus.value = String(cap.capabilityStatus || '—');
    chatEnabled.value = !!cap.chatEnabled;
    applyCapabilityToForm(cap);
    apiKeyInput.value = '';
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
.mono {
  display: block;
  margin-top: 8px;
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
  flex-direction: row;
  gap: 10px;
  margin-top: 8px;
  align-items: stretch;
}
.btn_secondary {
  flex: 0 0 auto;
  min-width: 108px;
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
