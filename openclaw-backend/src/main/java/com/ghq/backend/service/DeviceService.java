package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.request.DeviceBindRequest;
import com.ghq.backend.dto.request.DeviceUnbindRequest;
import com.ghq.backend.dto.response.DeviceConfigResponse;
import com.ghq.backend.dto.response.DeviceDetailResponse;
import com.ghq.backend.dto.response.DeviceItemResponse;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 设备服务。
 */
@Slf4j
@Service
public class DeviceService {

    private final DeviceInfoMapper deviceInfoMapper;
    private final UserDeviceBindMapper userDeviceBindMapper;
    private final DeviceConfigMapper deviceConfigMapper;
    private final AccountCapabilityService accountCapabilityService;

    public DeviceService(DeviceInfoMapper deviceInfoMapper,
                         UserDeviceBindMapper userDeviceBindMapper,
                         DeviceConfigMapper deviceConfigMapper,
                         AccountCapabilityService accountCapabilityService) {
        this.deviceInfoMapper = deviceInfoMapper;
        this.userDeviceBindMapper = userDeviceBindMapper;
        this.deviceConfigMapper = deviceConfigMapper;
        this.accountCapabilityService = accountCapabilityService;
    }

    /**
     * 绑定设备。
     *
     * @param request 绑定请求
     */
    @Transactional(rollbackFor = Exception.class)
    public void bind(DeviceBindRequest request) {
        Long userId = AuthContext.getUserId();
        DeviceInfo deviceInfo = deviceInfoMapper.selectOne(new LambdaQueryWrapper<DeviceInfo>()
                .eq(DeviceInfo::getDeviceUuid, request.getDeviceUuid())
                .last("limit 1"));
        if (deviceInfo == null) {
            deviceInfo = new DeviceInfo();
            deviceInfo.setDeviceUuid(request.getDeviceUuid());
            deviceInfo.setDeviceName(request.getDeviceName());
            deviceInfo.setStatus(DeviceStatusEnum.UNACTIVATED.name());
            deviceInfo.setActivated(0);
            deviceInfoMapper.insert(deviceInfo);
        } else if (request.getDeviceName() != null && !request.getDeviceName().trim().isEmpty()) {
            deviceInfo.setDeviceName(request.getDeviceName());
            deviceInfoMapper.updateById(deviceInfo);
        }
        UserDeviceBind bind = userDeviceBindMapper.selectOne(new LambdaQueryWrapper<UserDeviceBind>()
                .eq(UserDeviceBind::getUserId, userId)
                .eq(UserDeviceBind::getDeviceId, deviceInfo.getId())
                .last("limit 1"));
        if (bind == null) {
            bind = new UserDeviceBind();
            bind.setUserId(userId);
            bind.setDeviceId(deviceInfo.getId());
            bind.setBindStatus(BindStatusEnum.BOUND.name());
            userDeviceBindMapper.insert(bind);
        } else {
            bind.setBindStatus(BindStatusEnum.BOUND.name());
            userDeviceBindMapper.updateById(bind);
        }
        log.info("bind device success, userId={}, deviceUuid={}", userId, request.getDeviceUuid());
        accountCapabilityService.syncCapabilityToDeviceIfActive(userId, deviceInfo);
    }

    /**
     * 解绑设备。
     *
     * @param request 解绑请求
     */
    @Transactional(rollbackFor = Exception.class)
    public void unbind(DeviceUnbindRequest request) {
        DeviceInfo deviceInfo = getBoundDevice(request.getDeviceUuid(), AuthContext.getUserId());
        userDeviceBindMapper.update(null, new LambdaUpdateWrapper<UserDeviceBind>()
                .set(UserDeviceBind::getBindStatus, BindStatusEnum.UNBOUND.name())
                .eq(UserDeviceBind::getUserId, AuthContext.getUserId())
                .eq(UserDeviceBind::getDeviceId, deviceInfo.getId()));
        log.info("unbind device success, userId={}, deviceUuid={}", AuthContext.getUserId(), request.getDeviceUuid());
    }

    /**
     * 获取设备列表。
     *
     * @return 设备列表
     */
    public List<DeviceItemResponse> listMyDevices() {
        List<UserDeviceBind> binds = userDeviceBindMapper.selectList(new LambdaQueryWrapper<UserDeviceBind>()
                .eq(UserDeviceBind::getUserId, AuthContext.getUserId())
                .eq(UserDeviceBind::getBindStatus, BindStatusEnum.BOUND.name()));
        List<DeviceItemResponse> result = new ArrayList<>();
        for (UserDeviceBind bind : binds) {
            DeviceInfo deviceInfo = deviceInfoMapper.selectById(bind.getDeviceId());
            if (deviceInfo == null) {
                continue;
            }
            result.add(DeviceItemResponse.builder()
                    .deviceUuid(deviceInfo.getDeviceUuid())
                    .deviceName(deviceInfo.getDeviceName())
                    .status(deviceInfo.getStatus())
                    .activated(deviceInfo.getActivated())
                    .lastOnlineTime(deviceInfo.getLastOnlineTime())
                    .lastOfflineTime(deviceInfo.getLastOfflineTime())
                    .daemonVersion(deviceInfo.getDaemonVersion())
                    .build());
        }
        return result;
    }

    /**
     * 获取设备详情。
     *
     * @param deviceUuid 设备 UUID
     * @return 设备详情
     */
    public DeviceDetailResponse detail(String deviceUuid) {
        DeviceInfo deviceInfo = getBoundDevice(deviceUuid, AuthContext.getUserId());
        DeviceConfig deviceConfig = deviceConfigMapper.selectOne(new LambdaQueryWrapper<DeviceConfig>()
                .eq(DeviceConfig::getDeviceId, deviceInfo.getId())
                .last("limit 1"));
        return DeviceDetailResponse.builder()
                .deviceUuid(deviceInfo.getDeviceUuid())
                .deviceName(deviceInfo.getDeviceName())
                .status(deviceInfo.getStatus())
                .activated(deviceInfo.getActivated())
                .daemonVersion(deviceInfo.getDaemonVersion())
                .lastOnlineTime(deviceInfo.getLastOnlineTime())
                .lastOfflineTime(deviceInfo.getLastOfflineTime())
                .config(deviceConfig == null ? null : DeviceConfigResponse.builder()
                        .deviceUuid(deviceInfo.getDeviceUuid())
                        .apiKeyMasked(deviceConfig.getApiKeyMasked())
                        .gatewayTokenMasked(deviceConfig.getGatewayTokenMasked())
                        .llmModel(deviceConfig.getLlmModel())
                        .providerApiKeyEnv(deviceConfig.getProviderApiKeyEnv())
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
                        .build())
                .build();
    }

    /**
     * 获取当前用户已绑定设备。
     *
     * @param deviceUuid 设备 UUID
     * @param userId     用户 ID
     * @return 设备信息
     */
    public DeviceInfo getBoundDevice(String deviceUuid, Long userId) {
        DeviceInfo deviceInfo = deviceInfoMapper.selectOne(new LambdaQueryWrapper<DeviceInfo>()
                .eq(DeviceInfo::getDeviceUuid, deviceUuid)
                .last("limit 1"));
        if (deviceInfo == null) {
            throw new BusinessException(404, "设备不存在");
        }
        Long count = userDeviceBindMapper.selectCount(new LambdaQueryWrapper<UserDeviceBind>()
                .eq(UserDeviceBind::getUserId, userId)
                .eq(UserDeviceBind::getDeviceId, deviceInfo.getId())
                .eq(UserDeviceBind::getBindStatus, BindStatusEnum.BOUND.name()));
        if (count == null || count == 0) {
            throw new BusinessException(403, "当前用户未绑定该设备");
        }
        return deviceInfo;
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return (value == null || value.trim().isEmpty()) ? defaultValue : value;
    }
}
