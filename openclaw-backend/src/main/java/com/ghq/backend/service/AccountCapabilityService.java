package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.request.MockActivateKeyRequest;
import com.ghq.backend.dto.response.AccountCapabilityResponse;
import com.ghq.backend.dto.response.MockActivateKeyResponse;
import com.ghq.backend.entity.AccountCapability;
import com.ghq.backend.entity.DeviceInfo;
import com.ghq.backend.entity.UserDeviceBind;
import com.ghq.backend.enums.AccountCapabilityStatusEnum;
import com.ghq.backend.enums.BindStatusEnum;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.mapper.AccountCapabilityMapper;
import com.ghq.backend.mapper.DeviceInfoMapper;
import com.ghq.backend.mapper.UserDeviceBindMapper;
import com.ghq.backend.util.AesCipherUtil;
import com.ghq.backend.util.MaskUtil;
import com.ghq.backend.util.ModelRefUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 账号能力服务。
 */
@Slf4j
@Service
public class AccountCapabilityService {

    private static final String ACCOUNT_KEY_REQUIRED_MESSAGE = "请先购买并配置 API Key";
    private static final String ACCOUNT_KEY_REQUIRED_ERROR_CODE = "ACCOUNT_KEY_REQUIRED";
    private static final String PROVIDER_API_KEY_ENV = "VORTEX_OPENAI_API_KEY";

    private final AccountCapabilityMapper accountCapabilityMapper;
    private final UserDeviceBindMapper userDeviceBindMapper;
    private final DeviceInfoMapper deviceInfoMapper;
    private final DeviceConfigService deviceConfigService;
    private final AesCipherUtil aesCipherUtil;

    public AccountCapabilityService(AccountCapabilityMapper accountCapabilityMapper,
                                    UserDeviceBindMapper userDeviceBindMapper,
                                    DeviceInfoMapper deviceInfoMapper,
                                    DeviceConfigService deviceConfigService,
                                    AesCipherUtil aesCipherUtil) {
        this.accountCapabilityMapper = accountCapabilityMapper;
        this.userDeviceBindMapper = userDeviceBindMapper;
        this.deviceInfoMapper = deviceInfoMapper;
        this.deviceConfigService = deviceConfigService;
        this.aesCipherUtil = aesCipherUtil;
    }

    /**
     * 查询当前账号能力。
     *
     * @return 账号能力
     */
    public AccountCapabilityResponse getCurrentCapability() {
        return buildResponse(getCapabilityByUserId(AuthContext.getUserId()));
    }

    /**
     * 确保当前账号可聊天。
     */
    public void ensureCurrentUserChatEnabled() {
        AccountCapability capability = getCapabilityByUserId(AuthContext.getUserId());
        if (capability == null || !AccountCapabilityStatusEnum.KEY_ACTIVE.name().equals(capability.getCapabilityStatus())) {
            throw new BusinessException(403, ACCOUNT_KEY_REQUIRED_MESSAGE, ACCOUNT_KEY_REQUIRED_ERROR_CODE);
        }
    }

    /**
     * mock 开通当前账号。
     *
     * @param request 请求
     * @return 开通结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MockActivateKeyResponse activateMockCapability(MockActivateKeyRequest request) {
        Long userId = AuthContext.getUserId();
        String providerApiKey = StringUtils.hasText(request.getProviderApiKey()) ? request.getProviderApiKey() : request.getApiKey();
        String providerApiKeyEnv = StringUtils.hasText(request.getProviderApiKeyEnv())
                ? request.getProviderApiKeyEnv().trim()
                : PROVIDER_API_KEY_ENV;
        String providerBaseUrl = StringUtils.hasText(request.getProviderBaseUrl())
                ? request.getProviderBaseUrl().trim()
                : null;
        String rawChatModel = StringUtils.hasText(request.getChatModel()) ? request.getChatModel() : request.getLlmModel();
        String normalizedChatModel = ModelRefUtil.normalizeModelRef(rawChatModel);
        String normalizedImageModel = normalizeOptionalModelRef(request.getImageModel());
        String normalizedImageGenerationModel = normalizeOptionalModelRef(request.getImageGenerationModel());
        String normalizedVideoGenerationModel = normalizeOptionalModelRef(request.getVideoGenerationModel());
        String providerApiType = StringUtils.hasText(request.getProviderApiType())
                ? request.getProviderApiType().trim()
                : "openai-completions";
        AccountCapability capability = accountCapabilityMapper.selectOne(new LambdaQueryWrapper<AccountCapability>()
                .eq(AccountCapability::getUserId, userId)
                .last("limit 1"));
        if (capability == null) {
            capability = new AccountCapability();
            capability.setUserId(userId);
            capability.setConfigVersion(1L);
        } else {
            capability.setConfigVersion(capability.getConfigVersion() == null ? 1L : capability.getConfigVersion() + 1);
        }
        capability.setCapabilityStatus(AccountCapabilityStatusEnum.KEY_ACTIVE.name());
        capability.setApiKeyCiphertext(aesCipherUtil.encrypt(request.getApiKey()));
        capability.setApiKeyMasked(MaskUtil.maskApiKey(request.getApiKey()));
        capability.setGatewayTokenCiphertext(aesCipherUtil.encrypt(request.getGatewayToken()));
        capability.setGatewayTokenMasked(MaskUtil.maskApiKey(request.getGatewayToken()));
        capability.setLlmModel(normalizedChatModel);
        capability.setImageModel(normalizedImageModel);
        capability.setImageGenerationModel(normalizedImageGenerationModel);
        capability.setVideoGenerationModel(normalizedVideoGenerationModel);
        capability.setProviderApiKeyEnv(providerApiKeyEnv);
        capability.setProviderBaseUrl(providerBaseUrl);
        capability.setProviderApiType(providerApiType);
        capability.setProviderApiKeyCiphertext(aesCipherUtil.encrypt(providerApiKey));
        capability.setProviderApiKeyMasked(MaskUtil.maskApiKey(providerApiKey));
        capability.setLastActivatedTime(LocalDateTime.now());
        if (!normalizedChatModel.equals(rawChatModel)) {
            log.info("normalize model ref for mock capability, userId={}, from={}, to={}",
                    userId, rawChatModel, normalizedChatModel);
        }
        if (capability.getId() == null) {
            accountCapabilityMapper.insert(capability);
        } else {
            accountCapabilityMapper.updateById(capability);
        }

        SyncStats stats = syncCapabilityToBoundDevices(userId, capability);
        log.info("mock activate capability success, userId={}, syncedDevices={}, pushedDevices={}, version={}",
                userId, stats.syncedDeviceCount, stats.pushedDeviceCount, capability.getConfigVersion());
        return MockActivateKeyResponse.builder()
                .capability(buildResponse(capability))
                .syncedDeviceCount(stats.syncedDeviceCount)
                .pushedDeviceCount(stats.pushedDeviceCount)
                .build();
    }

    /**
     * 新绑定设备时同步账号能力。
     *
     * @param userId     用户 ID
     * @param deviceInfo 设备
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncCapabilityToDeviceIfActive(Long userId, DeviceInfo deviceInfo) {
        AccountCapability capability = getCapabilityByUserId(userId);
        if (capability == null || !AccountCapabilityStatusEnum.KEY_ACTIVE.name().equals(capability.getCapabilityStatus())) {
            return;
        }
        boolean pushed = deviceConfigService.projectCapabilityToDevice(deviceInfo, capability, true);
        log.info("sync capability to bound device, userId={}, deviceUuid={}, pushed={}, version={}",
                userId, deviceInfo.getDeviceUuid(), pushed, capability.getConfigVersion());
    }

    private SyncStats syncCapabilityToBoundDevices(Long userId, AccountCapability capability) {
        List<DeviceInfo> devices = listBoundDevices(userId);
        int pushed = 0;
        for (DeviceInfo deviceInfo : devices) {
            if (deviceConfigService.projectCapabilityToDevice(deviceInfo, capability, true)) {
                pushed++;
            }
        }
        return new SyncStats(devices.size(), pushed);
    }

    private List<DeviceInfo> listBoundDevices(Long userId) {
        List<UserDeviceBind> binds = userDeviceBindMapper.selectList(new LambdaQueryWrapper<UserDeviceBind>()
                .eq(UserDeviceBind::getUserId, userId)
                .eq(UserDeviceBind::getBindStatus, BindStatusEnum.BOUND.name()));
        List<DeviceInfo> devices = new ArrayList<>();
        for (UserDeviceBind bind : binds) {
            DeviceInfo deviceInfo = deviceInfoMapper.selectById(bind.getDeviceId());
            if (deviceInfo != null) {
                devices.add(deviceInfo);
            }
        }
        return devices;
    }

    private AccountCapability getCapabilityByUserId(Long userId) {
        if (userId == null) {
            return null;
        }
        return accountCapabilityMapper.selectOne(new LambdaQueryWrapper<AccountCapability>()
                .eq(AccountCapability::getUserId, userId)
                .last("limit 1"));
    }

    private AccountCapabilityResponse buildResponse(AccountCapability capability) {
        if (capability == null) {
            return AccountCapabilityResponse.builder()
                    .capabilityStatus(AccountCapabilityStatusEnum.NO_KEY.name())
                    .chatEnabled(false)
                    .build();
        }
        return AccountCapabilityResponse.builder()
                .capabilityStatus(capability.getCapabilityStatus())
                .chatEnabled(AccountCapabilityStatusEnum.KEY_ACTIVE.name().equals(capability.getCapabilityStatus()))
                .apiKeyMasked(capability.getApiKeyMasked())
                .gatewayTokenMasked(capability.getGatewayTokenMasked())
                .llmModel(capability.getLlmModel())
                .chatModel(capability.getLlmModel())
                .imageModel(capability.getImageModel())
                .imageGenerationModel(capability.getImageGenerationModel())
                .videoGenerationModel(capability.getVideoGenerationModel())
                .providerApiKeyEnv(capability.getProviderApiKeyEnv())
                .providerBaseUrl(capability.getProviderBaseUrl())
                .providerApiType(capability.getProviderApiType())
                .providerApiKeyMasked(capability.getProviderApiKeyMasked())
                .configVersion(capability.getConfigVersion())
                .lastActivatedTime(capability.getLastActivatedTime())
                .build();
    }

    private String normalizeOptionalModelRef(String rawModel) {
        if (!StringUtils.hasText(rawModel)) {
            return null;
        }
        return ModelRefUtil.normalizeModelRef(rawModel);
    }

    private static class SyncStats {
        private final int syncedDeviceCount;
        private final int pushedDeviceCount;

        private SyncStats(int syncedDeviceCount, int pushedDeviceCount) {
            this.syncedDeviceCount = syncedDeviceCount;
            this.pushedDeviceCount = pushedDeviceCount;
        }
    }
}
