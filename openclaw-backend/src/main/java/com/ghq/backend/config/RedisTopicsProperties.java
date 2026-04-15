package com.ghq.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Redis topic 配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "backend.redis.topics")
public class RedisTopicsProperties {

    private String downlink = "iot:downlink";
    private String uplink = "iot:uplink";
    private String statusEvent = "iot:status_event";
}
