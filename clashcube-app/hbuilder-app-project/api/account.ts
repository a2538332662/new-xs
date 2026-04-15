import { request } from '@/utils/request';

export type CapabilityStatus = 'NO_KEY' | 'KEY_ACTIVE' | string;

export interface AccountCapability {
  capabilityStatus: CapabilityStatus;
  chatEnabled: boolean;
  apiKeyMasked?: string | null;
  gatewayTokenMasked?: string | null;
  llmModel?: string | null;
  chatModel?: string | null;
  imageModel?: string | null;
  imageGenerationModel?: string | null;
  videoGenerationModel?: string | null;
  providerBaseUrl?: string | null;
  providerApiType?: string | null;
  providerApiKeyEnv?: string | null;
  providerApiKeyMasked?: string | null;
  configVersion?: number | null;
  lastActivatedTime?: string | null;
}

export function getAccountCapability() {
  return request<AccountCapability>({ path: '/api/account/capability', method: 'GET' });
}

/** 与 index.html activateMockKey 请求体一致 */
export interface MockActivateKeyBody {
  apiKey: string;
  llmModel: string;
  gatewayToken?: string | null;
  chatModel?: string | null;
  imageModel?: string | null;
  imageGenerationModel?: string | null;
  videoGenerationModel?: string | null;
  providerBaseUrl?: string | null;
  providerApiType?: string | null;
  providerApiKey?: string | null;
  providerApiKeyEnv?: string | null;
}

export interface MockActivateKeyResult {
  capability: AccountCapability;
  syncedDeviceCount?: number;
  pushedDeviceCount?: number;
}

export function postMockActivateKey(body: MockActivateKeyBody) {
  return request<MockActivateKeyResult>({
    path: '/api/account/mock/activate-key',
    method: 'POST',
    data: body as unknown as Record<string, unknown>,
  });
}
