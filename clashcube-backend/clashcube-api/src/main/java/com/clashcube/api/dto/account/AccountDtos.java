package com.clashcube.api.dto.account;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public class AccountDtos {
  public record CapabilityResponse(
      @JsonProperty("capabilityStatus") String capabilityStatus,
      @JsonProperty("chatEnabled") boolean chatEnabled,
      @JsonProperty("apiKeyMasked") String apiKeyMasked,
      @JsonProperty("gatewayTokenMasked") String gatewayTokenMasked,
      @JsonProperty("llmModel") String llmModel,
      @JsonProperty("chatModel") String chatModel,
      @JsonProperty("imageModel") String imageModel,
      @JsonProperty("imageGenerationModel") String imageGenerationModel,
      @JsonProperty("videoGenerationModel") String videoGenerationModel,
      @JsonProperty("providerBaseUrl") String providerBaseUrl,
      @JsonProperty("providerApiType") String providerApiType,
      @JsonProperty("providerApiKeyEnv") String providerApiKeyEnv,
      @JsonProperty("providerApiKeyMasked") String providerApiKeyMasked,
      @JsonProperty("configVersion") Integer configVersion,
      @JsonProperty("lastActivatedTime") Instant lastActivatedTime
  ) {}

  /**
   * 与联调面板 index.html、MockActivateKeyRequest 字段对齐。
   */
  public record MockActivateRequest(
      @NotBlank String apiKey,
      @NotBlank String llmModel,
      @JsonProperty("gatewayToken") String gatewayToken,
      @JsonProperty("chatModel") String chatModel,
      @JsonProperty("imageModel") String imageModel,
      @JsonProperty("imageGenerationModel") String imageGenerationModel,
      @JsonProperty("videoGenerationModel") String videoGenerationModel,
      @JsonProperty("providerBaseUrl") String providerBaseUrl,
      @JsonProperty("providerApiType") String providerApiType,
      @JsonProperty("providerApiKey") String providerApiKey,
      @JsonProperty("providerApiKeyEnv") String providerApiKeyEnv
  ) {}

  public record MockActivateResponse(
      CapabilityResponse capability,
      @JsonProperty("syncedDeviceCount") int syncedDeviceCount,
      @JsonProperty("pushedDeviceCount") int pushedDeviceCount
  ) {}
}
