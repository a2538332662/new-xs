package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ghq.backend.context.AuthContext;
import com.ghq.backend.entity.AccountCapability;
import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.request.DeviceConfigUpdateRequest;
import com.ghq.backend.dto.response.DeviceConfigResponse;
import com.ghq.backend.entity.DeviceConfig;
import com.ghq.backend.entity.DeviceInfo;
import com.ghq.backend.entity.UserDeviceBind;
import com.ghq.backend.enums.BindStatusEnum;
import com.ghq.backend.enums.DeviceStatusEnum;
import com.ghq.backend.enums.OpenClawDeliveryModeEnum;
import com.ghq.backend.enums.OpenClawNativeApplyStatusEnum;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.mapper.DeviceConfigMapper;
import com.ghq.backend.mapper.DeviceInfoMapper;
import com.ghq.backend.mapper.UserDeviceBindMapper;
import com.ghq.backend.redis.RedisPublisher;
import com.ghq.backend.redis.model.SysConfigAckPayload;
import com.ghq.backend.util.AesCipherUtil;
import com.ghq.backend.util.MaskUtil;
import com.ghq.backend.util.ModelRefUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 设备配置服务。
 */
@Slf4j
@Service
public class DeviceConfigService {

    private final DeviceConfigMapper deviceConfigMapper;
    private final DeviceInfoMapper deviceInfoMapper;
    private final UserDeviceBindMapper userDeviceBindMapper;
    private final AesCipherUtil aesCipherUtil;
    private final RedisPublisher redisPublisher;

    public DeviceConfigService(DeviceConfigMapper deviceConfigMapper,
                               DeviceInfoMapper deviceInfoMapper,
                               UserDeviceBindMapper userDeviceBindMapper,
                               AesCipherUtil aesCipherUtil,
                               RedisPublisher redisPublisher) {
        this.deviceConfigMapper = deviceConfigMapper;
        this.deviceInfoMapper = deviceInfoMapper;
        this.userDeviceBindMapper = userDeviceBindMapper;
        this.aesCipherUtil = aesCipherUtil;
        this.redisPublisher = redisPublisher;
    }

    /**
     * 查询设备配置。
     *
     * @param deviceUuid 设备 UUID
     * @return 配置结果
     */
    public DeviceConfigResponse getConfig(String deviceUuid) {
        DeviceInfo deviceInfo = getBoundDevice(deviceUuid, AuthContext.getUserId());
        DeviceConfig deviceConfig = deviceConfigMapper.selectOne(new LambdaQueryWrapper<DeviceConfig>()
                .eq(DeviceConfig::getDeviceId, deviceInfo.getId())
                .last("limit 1"));
        if (deviceConfig == null) {
            throw new BusinessException(404, "设备尚未配置");
        }
        return buildResponse(deviceInfo.getDeviceUuid(), deviceConfig);
    }

    /**
     * 更新设备配置并下发。
     *
     * @param request 请求
     * @return 配置结果
     */
    @Transactional(rollbackFor = Exception.class)
    public DeviceConfigResponse updateConfig(DeviceConfigUpdateRequest request) {
        throw new BusinessException(410, "该接口已废弃，请使用 /api/account/mock/activate-key 或账号能力接口");
    }

    /**
     * 设备上线回补最新配置。
     *
     * @param deviceUuid 设备 UUID
     */
    public void replayLatestConfig(String deviceUuid) {
        DeviceInfo deviceInfo = getDeviceInfoByUuid(deviceUuid);
        DeviceConfig deviceConfig = deviceConfigMapper.selectOne(new LambdaQueryWrapper<DeviceConfig>()
                .eq(DeviceConfig::getDeviceId, deviceInfo.getId())
                .last("limit 1"));
        if (deviceConfig == null || deviceConfig.getApiKeyCiphertext() == null) {
            return;
        }
        publishConfig(deviceInfo, deviceConfig, aesCipherUtil.decrypt(deviceConfig.getApiKeyCiphertext()));
        log.info("replay latest config success, deviceUuid={}, version={}", deviceUuid, deviceConfig.getConfigVersion());
    }

    /**
     * 将账号能力投影为设备配置；设备在线时立即下发。
     *
     * @param deviceInfo      设备
     * @param capability      账号能力
     * @param publishIfOnline 设备在线时是否立即下发
     * @return 是否已触发下发
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean projectCapabilityToDevice(DeviceInfo deviceInfo, AccountCapability capability, boolean publishIfOnline) {
        DeviceConfig deviceConfig = deviceConfigMapper.selectOne(new LambdaQueryWrapper<DeviceConfig>()
                .eq(DeviceConfig::getDeviceId, deviceInfo.getId())
                .last("limit 1"));
        if (deviceConfig == null) {
            deviceConfig = new DeviceConfig();
            deviceConfig.setDeviceId(deviceInfo.getId());
            deviceConfig.setConfigVersion(1L);
        } else {
            deviceConfig.setConfigVersion(deviceConfig.getConfigVersion() == null ? 1L : deviceConfig.getConfigVersion() + 1);
        }

        deviceConfig.setApiKeyCiphertext(capability.getApiKeyCiphertext());
        deviceConfig.setApiKeyMasked(capability.getApiKeyMasked());
        deviceConfig.setGatewayTokenCiphertext(capability.getGatewayTokenCiphertext());
        deviceConfig.setGatewayTokenMasked(capability.getGatewayTokenMasked());
        deviceConfig.setLlmModel(ModelRefUtil.normalizeModelRef(capability.getLlmModel()));
        deviceConfig.setImageModel(capability.getImageModel());
        deviceConfig.setImageGenerationModel(capability.getImageGenerationModel());
        deviceConfig.setVideoGenerationModel(capability.getVideoGenerationModel());
        deviceConfig.setProviderApiKeyEnv(capability.getProviderApiKeyEnv());
        deviceConfig.setProviderBaseUrl(capability.getProviderBaseUrl());
        deviceConfig.setProviderApiType(capability.getProviderApiType());
        deviceConfig.setProviderApiKeyCiphertext(capability.getProviderApiKeyCiphertext());
        deviceConfig.setProviderApiKeyMasked(capability.getProviderApiKeyMasked());
        deviceConfig.setLastPushTime(LocalDateTime.now());
        if (deviceConfig.getId() == null) {
            deviceConfigMapper.insert(deviceConfig);
        } else {
            deviceConfigMapper.updateById(deviceConfig);
        }

        boolean pushed = publishIfOnline && DeviceStatusEnum.ONLINE.name().equals(deviceInfo.getStatus());
        if (pushed) {
            publishConfig(deviceInfo, deviceConfig, aesCipherUtil.decrypt(capability.getApiKeyCiphertext()));
        }
        return pushed;
    }

    /**
     * 处理配置回执。
     *
     * @param deviceUuid 设备 UUID
     * @param payload    回执
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleConfigAck(String deviceUuid, SysConfigAckPayload payload) {
        DeviceInfo deviceInfo = getDeviceInfoByUuid(deviceUuid);
        DeviceConfig deviceConfig = deviceConfigMapper.selectOne(new LambdaQueryWrapper<DeviceConfig>()
                .eq(DeviceConfig::getDeviceId, deviceInfo.getId())
                .last("limit 1"));
        if (deviceConfig == null) {
            return;
        }
        deviceConfig.setLastAckStatus(payload.getStatus());
        deviceConfig.setLastAckMessage(payload.getMessage());
        deviceConfigMapper.updateById(deviceConfig);
        log.info("receive config ack, deviceUuid={}, version={}, status={}",
                deviceUuid, payload.getConfigVersion(), payload.getStatus());
    }

    private DeviceConfigResponse buildResponse(String deviceUuid, DeviceConfig deviceConfig) {
        return DeviceConfigResponse.builder()
                .deviceUuid(deviceUuid)
                .apiKeyMasked(deviceConfig.getApiKeyMasked())
                .gatewayTokenMasked(deviceConfig.getGatewayTokenMasked())
                .cloudWsUrl(deviceConfig.getCloudWsUrl())
                .llmModel(deviceConfig.getLlmModel())
                .chatModel(deviceConfig.getLlmModel())
                .imageModel(deviceConfig.getImageModel())
                .imageGenerationModel(deviceConfig.getImageGenerationModel())
                .videoGenerationModel(deviceConfig.getVideoGenerationModel())
                .providerApiKeyEnv(deviceConfig.getProviderApiKeyEnv())
                .providerBaseUrl(deviceConfig.getProviderBaseUrl())
                .providerApiType(deviceConfig.getProviderApiType())
                .providerApiKeyMasked(deviceConfig.getProviderApiKeyMasked())
                .systemPrompt(deviceConfig.getSystemPrompt())
                .configVersion(deviceConfig.getConfigVersion())
                .deliveryMode(defaultIfBlank(deviceConfig.getDeliveryMode(), OpenClawDeliveryModeEnum.ENV_ONLY.name()))
                .effectiveDeliveryMode(defaultIfBlank(deviceConfig.getEffectiveDeliveryMode(), OpenClawDeliveryModeEnum.ENV_ONLY.name()))
                .nativeConfigVersion(deviceConfig.getNativeConfigVersion())
                .nativeLastAppliedVersion(deviceConfig.getNativeLastAppliedVersion())
                .nativeRolloutId(deviceConfig.getNativeRolloutId())
                .nativeApplyStatus(defaultIfBlank(deviceConfig.getNativeApplyStatus(), OpenClawNativeApplyStatusEnum.IDLE.name()))
                .nativeApplyMessage(deviceConfig.getNativeApplyMessage())
                .nativeLastAppliedTime(deviceConfig.getNativeLastAppliedTime())
                .nativeLastCommandId(deviceConfig.getNativeLastCommandId())
                .nativeLastRestartCommandId(deviceConfig.getNativeLastRestartCommandId())
                .nativeLastProbeCommandId(deviceConfig.getNativeLastProbeCommandId())
                .lastPushTime(deviceConfig.getLastPushTime())
                .lastAckStatus(deviceConfig.getLastAckStatus())
                .lastAckMessage(deviceConfig.getLastAckMessage())
                .build();
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private void publishConfig(DeviceInfo deviceInfo, DeviceConfig deviceConfig, String apiKey) {
        Map<String, String> config = new HashMap<>();
        config.put("API_KEY", apiKey);
        if (StringUtils.hasText(deviceConfig.getGatewayTokenCiphertext())) {
            config.put("OPENCLAW_GATEWAY_TOKEN", aesCipherUtil.decrypt(deviceConfig.getGatewayTokenCiphertext()));
        }
        if (StringUtils.hasText(deviceConfig.getCloudWsUrl())) {
            config.put("CLOUD_WS_URL", deviceConfig.getCloudWsUrl());
        }
        if (deviceConfig.getLlmModel() != null) {
            config.put("LLM_MODEL", ModelRefUtil.normalizeModelRef(deviceConfig.getLlmModel()));
            config.put("CHAT_MODEL", ModelRefUtil.normalizeModelRef(deviceConfig.getLlmModel()));
        }
        if (StringUtils.hasText(deviceConfig.getImageModel())) {
            config.put("IMAGE_MODEL", deviceConfig.getImageModel());
        }
        if (StringUtils.hasText(deviceConfig.getImageGenerationModel())) {
            config.put("IMAGE_GENERATION_MODEL", deviceConfig.getImageGenerationModel());
        }
        if (StringUtils.hasText(deviceConfig.getVideoGenerationModel())) {
            config.put("VIDEO_GENERATION_MODEL", deviceConfig.getVideoGenerationModel());
        }
        if (StringUtils.hasText(deviceConfig.getProviderApiKeyEnv())) {
            config.put("PROVIDER_API_KEY_ENV", deviceConfig.getProviderApiKeyEnv());
        }
        if (StringUtils.hasText(deviceConfig.getProviderBaseUrl())) {
            config.put("PROVIDER_BASE_URL", deviceConfig.getProviderBaseUrl());
        }
        if (StringUtils.hasText(deviceConfig.getProviderApiType())) {
            config.put("PROVIDER_API_TYPE", deviceConfig.getProviderApiType());
        }
        if (StringUtils.hasText(deviceConfig.getProviderApiKeyEnv())
                && StringUtils.hasText(deviceConfig.getProviderApiKeyCiphertext())) {
            config.put(deviceConfig.getProviderApiKeyEnv(), aesCipherUtil.decrypt(deviceConfig.getProviderApiKeyCiphertext()));
        }
        if (deviceConfig.getSystemPrompt() != null) {
            config.put("SYSTEM_PROMPT", deviceConfig.getSystemPrompt());
        }
        redisPublisher.publishSysConfig(deviceInfo.getDeviceUuid(), deviceConfig.getConfigVersion(), config);
    }

    private DeviceInfo getBoundDevice(String deviceUuid, Long userId) {
        DeviceInfo deviceInfo = getDeviceInfoByUuid(deviceUuid);
        Long count = userDeviceBindMapper.selectCount(new LambdaQueryWrapper<UserDeviceBind>()
                .eq(UserDeviceBind::getUserId, userId)
                .eq(UserDeviceBind::getDeviceId, deviceInfo.getId())
                .eq(UserDeviceBind::getBindStatus, BindStatusEnum.BOUND.name()));
        if (count == null || count == 0) {
            throw new BusinessException(403, "当前用户未绑定该设备");
        }
        return deviceInfo;
    }

    private DeviceInfo getDeviceInfoByUuid(String deviceUuid) {
        DeviceInfo deviceInfo = deviceInfoMapper.selectOne(new LambdaQueryWrapper<DeviceInfo>()
                .eq(DeviceInfo::getDeviceUuid, deviceUuid)
                .last("limit 1"));
        if (deviceInfo == null) {
            throw new BusinessException(404, "设备不存在");
        }
        return deviceInfo;
    }
}
