package com.ghq.backend.redis.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * 设备配置下发载荷。
 */
@Data
@Builder
public class SysConfigPayload {

    private String action;
    @JsonProperty("config_version")
    private Long configVersion;
    private Map<String, String> config;
}
