package com.ghq.backend.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * mock 开通请求。
 */
@Data
public class MockActivateKeyRequest {

    private static final String DEFAULT_PROVIDER_API_KEY_ENV = "VORTEX_OPENAI_API_KEY";

    @NotBlank(message = "apiKey不能为空")
    private String apiKey;

//    @NotBlank(message = "gatewayToken不能为空")
    private String gatewayToken = "123456";  // 实际上Gateway token在openclaw侧是写死的

    @NotBlank(message = "llmModel不能为空")
    private String llmModel;

    /**
     * 可空；为空时复用 llmModel，便于逐步从旧字段迁移。
     */
    private String chatModel;

    /**
     * 可空；用于图像理解。
     */
    private String imageModel;

    /**
     * 可空；用于文生图/图生图。
     */
    private String imageGenerationModel;

    /**
     * 可空；用于文生视频/图生视频。
     */
    private String videoGenerationModel;

    /**
     * OpenAI 兼容网关基础地址，例如 https://your-gateway.example.com/v1 。
     */
    private String providerBaseUrl;

    /**
     * 可空；为空时默认复用 apiKey。
     */
    private String providerApiKey;

    /**
     * 可空；为空时默认使用历史兼容值。
     */
    private String providerApiKeyEnv = DEFAULT_PROVIDER_API_KEY_ENV;

    /**
     * 可空；默认为 OpenAI 兼容，MiniMax Anthropic-compatible 可传 anthropic-messages。
     */
    private String providerApiType = "openai-completions";
}
