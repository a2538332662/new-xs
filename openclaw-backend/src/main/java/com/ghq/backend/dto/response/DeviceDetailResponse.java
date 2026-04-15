package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备详情响应。
 */
@Data
@Builder
public class DeviceDetailResponse {

    private String deviceUuid;
    private String deviceName;
    private String status;
    private Integer activated;
    private String daemonVersion;
    private LocalDateTime lastOnlineTime;
    private LocalDateTime lastOfflineTime;
    private DeviceConfigResponse config;
}
