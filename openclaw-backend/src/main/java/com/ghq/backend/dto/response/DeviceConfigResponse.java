package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备配置响应。
 */
@Data
@Builder
public class DeviceConfigResponse {

    private String deviceUuid;
    private String apiKeyMasked;
    private String gatewayTokenMasked;
    private String cloudWsUrl;
    private String llmModel;
    private String chatModel;
    private String imageModel;
    private String imageGenerationModel;
    private String videoGenerationModel;
    private String providerApiKeyEnv;
    private String providerBaseUrl;
    private String providerApiType;
    private String providerApiKeyMasked;
    private String systemPrompt;
    private Long configVersion;
    private String deliveryMode;
    private String effectiveDeliveryMode;
    private Long nativeConfigVersion;
    private Long nativeLastAppliedVersion;
    private String nativeRolloutId;
    private String nativeApplyStatus;
    private String nativeApplyMessage;
    private LocalDateTime nativeLastAppliedTime;
    private String nativeLastCommandId;
    private String nativeLastRestartCommandId;
    private String nativeLastProbeCommandId;
    private LocalDateTime lastPushTime;
    private String lastAckStatus;
    private String lastAckMessage;
}
