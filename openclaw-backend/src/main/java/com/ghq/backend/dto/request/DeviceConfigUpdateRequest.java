package com.ghq.backend.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 设备配置更新请求。
 */
@Data
public class DeviceConfigUpdateRequest {

    @NotBlank(message = "deviceUuid不能为空")
    private String deviceUuid;

    @NotBlank(message = "apiKey不能为空")
    private String apiKey;

    private String gatewayToken;

    private String cloudWsUrl;

    private String llmModel;

    private String systemPrompt;
}
