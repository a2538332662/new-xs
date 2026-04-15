package com.ghq.backend.redis.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * Redis 上行消息。
 */
@Data
public class RedisUplinkMessage {

    @JsonProperty("device_id")
    private String deviceId;
    private WsEnvelope<?> msg;
}
