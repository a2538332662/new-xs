package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账号能力响应。
 */
@Data
@Builder
public class AccountCapabilityResponse {

    private String capabilityStatus;
    private Boolean chatEnabled;
    private String apiKeyMasked;
    private String gatewayTokenMasked;
    private String llmModel;
    private String chatModel;
    private String imageModel;
    private String imageGenerationModel;
    private String videoGenerationModel;
    private String providerApiKeyEnv;
    private String providerBaseUrl;
    private String providerApiType;
    private String providerApiKeyMasked;
    private Long configVersion;
    private LocalDateTime lastActivatedTime;
}
