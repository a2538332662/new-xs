package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ghq.backend.entity.DeviceInfo;
import com.ghq.backend.enums.DeviceStatusEnum;
import com.ghq.backend.mapper.DeviceInfoMapper;
import com.ghq.backend.redis.model.DeviceStatusEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 设备状态服务。
 */
@Slf4j
@Service
public class DeviceStatusService {

    private final DeviceInfoMapper deviceInfoMapper;
    private final DeviceConfigService deviceConfigService;
    private final ChatService chatService;

    public DeviceStatusService(DeviceInfoMapper deviceInfoMapper,
                               DeviceConfigService deviceConfigService,
                               ChatService chatService) {
        this.deviceInfoMapper = deviceInfoMapper;
        this.deviceConfigService = deviceConfigService;
        this.chatService = chatService;
    }

    /**
     * 处理设备状态事件。
     *
     * @param event 事件
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleStatusEvent(DeviceStatusEvent event) {
        DeviceInfo deviceInfo = deviceInfoMapper.selectOne(new LambdaQueryWrapper<DeviceInfo>()
                .eq(DeviceInfo::getDeviceUuid, event.getDeviceId())
                .last("limit 1"));
        if (deviceInfo == null) {
            log.warn("ignore status event, device not found, deviceUuid={}", event.getDeviceId());
            return;
        }
        if ("online".equalsIgnoreCase(event.getEvent())) {
            deviceInfo.setStatus(DeviceStatusEnum.ONLINE.name());
            deviceInfo.setActivated(1);
            deviceInfo.setLastOnlineTime(toLocalDateTime(event.getTimestamp()));
            deviceInfo.setLastClientIp(event.getClientIp());
            deviceInfo.setDaemonVersion(event.getDaemonVersion());
            deviceConfigService.replayLatestConfig(deviceInfo.getDeviceUuid());
        } else if ("offline".equalsIgnoreCase(event.getEvent())) {
            deviceInfo.setStatus(DeviceStatusEnum.OFFLINE.name());
            deviceInfo.setLastOfflineTime(toLocalDateTime(event.getTimestamp()));
            chatService.notifyOffline(deviceInfo.getDeviceUuid());
        }
        deviceInfoMapper.updateById(deviceInfo);
        log.info("handle status event success, deviceUuid={}, event={}", event.getDeviceId(), event.getEvent());
    }

    private LocalDateTime toLocalDateTime(Long timestamp) {
        if (timestamp == null) {
            return null;
        }
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault());
    }
}
