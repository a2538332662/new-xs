package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备列表项响应。
 */
@Data
@Builder
public class DeviceItemResponse {

    private String deviceUuid;
    private String deviceName;
    private String status;
    private Integer activated;
    private LocalDateTime lastOnlineTime;
    private LocalDateTime lastOfflineTime;
    private String daemonVersion;
}
