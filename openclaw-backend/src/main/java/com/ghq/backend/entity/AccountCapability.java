package com.ghq.backend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 账号能力配置表。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("account_capability")
public class AccountCapability extends BaseEntity {

    @TableField("user_id")
    private Long userId;

    @TableField("capability_status")
    private String capabilityStatus;

    @TableField("api_key_ciphertext")
    private String apiKeyCiphertext;

    @TableField("api_key_masked")
    private String apiKeyMasked;

    @TableField("gateway_token_ciphertext")
    private String gatewayTokenCiphertext;

    @TableField("gateway_token_masked")
    private String gatewayTokenMasked;

    @TableField("llm_model")
    private String llmModel;

    @TableField("image_model")
    private String imageModel;

    @TableField("image_generation_model")
    private String imageGenerationModel;

    @TableField("video_generation_model")
    private String videoGenerationModel;

    @TableField("provider_api_key_env")
    private String providerApiKeyEnv;

    @TableField("provider_base_url")
    private String providerBaseUrl;

    @TableField("provider_api_type")
    private String providerApiType;

    @TableField("provider_api_key_ciphertext")
    private String providerApiKeyCiphertext;

    @TableField("provider_api_key_masked")
    private String providerApiKeyMasked;

    @TableField("config_version")
    private Long configVersion;

    @TableField("last_activated_time")
    private LocalDateTime lastActivatedTime;
}
