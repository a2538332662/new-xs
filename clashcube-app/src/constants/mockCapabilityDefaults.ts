/**
 * 与桌面 index.html / MockActivateKeyRequest 联调面板默认参数一致。
 * 生产环境勿将真实 Key 提交仓库；可改为环境变量或留空由用户填写。
 */
const DEFAULT_MOCK_SK =
  'sk-api-NM_28GvqWYi_eYvxPk4BWcfB-XR5g-lj6gerZDAvcXejwmKc6wZ-2VDoqRXlhGqTb6pIr3MFIJc3jNwHxZ4M88dYsEmxQQh1xdB4sDN1idXJVAC_veJEpNo';

export const MOCK_CAPABILITY_DEFAULTS = {
  mockApiKey: DEFAULT_MOCK_SK,
  mockGatewayToken: '123456',
  mockLlmModel: 'minimax/MiniMax-M2.7',
  /** 可空；空则后端等同 llmModel */
  mockChatModel: 'moonshot/kimi-k2.5',
  mockImageModel: '',
  mockImageGenerationModel: '',
  mockVideoGenerationModel: '',
  mockProviderBaseUrl: 'https://api.moonshot.cn/v1',
  mockProviderApiType: 'openai-completions',
  mockProviderApiKey: DEFAULT_MOCK_SK,
  mockProviderApiKeyEnv: DEFAULT_MOCK_SK,
} as const;
