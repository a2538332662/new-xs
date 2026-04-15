package com.ghq.backend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 设备配置表。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("device_config")
public class DeviceConfig extends BaseEntity {

    @TableField("device_id")
    private Long deviceId;

    @TableField("cloud_ws_url")
    private String cloudWsUrl;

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

    @TableField("delivery_mode")
    private String deliveryMode;

    @TableField("effective_delivery_mode")
    private String effectiveDeliveryMode;

    @TableField("native_config_version")
    private Long nativeConfigVersion;

    @TableField("native_last_applied_version")
    private Long nativeLastAppliedVersion;

    @TableField("native_rollout_id")
    private String nativeRolloutId;

    @TableField("native_config_json")
    private String nativeConfigJson;

    @TableField("native_apply_status")
    private String nativeApplyStatus;

    @TableField("native_apply_message")
    private String nativeApplyMessage;

    @TableField("native_last_applied_time")
    private LocalDateTime nativeLastAppliedTime;

    @TableField("native_last_command_id")
    private String nativeLastCommandId;

    @TableField("native_last_restart_command_id")
    private String nativeLastRestartCommandId;

    @TableField("native_last_probe_command_id")
    private String nativeLastProbeCommandId;

    @TableField("system_prompt")
    private String systemPrompt;

    @TableField("config_version")
    private Long configVersion;

    @TableField("last_push_time")
    private LocalDateTime lastPushTime;

    @TableField("last_ack_status")
    private String lastAckStatus;

    @TableField("last_ack_message")
    private String lastAckMessage;
}
