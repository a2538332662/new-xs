package com.ghq.backend.redis.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 设备状态事件。
 */
@Data
public class DeviceStatusEvent {

    @JsonProperty("device_id")
    private String deviceId;
    private String event;
    private Long timestamp;
    @JsonProperty("client_ip")
    private String clientIp;
    @JsonProperty("daemon_version")
    private String daemonVersion;
}
