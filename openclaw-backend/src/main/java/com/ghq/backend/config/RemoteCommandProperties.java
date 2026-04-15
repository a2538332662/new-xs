package com.ghq.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 远程命令下发配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "backend.remote-command")
public class RemoteCommandProperties {

    /**
     * 下发模式：redis 或 gateway_http。
     */
    private String dispatchMode = "gateway_http";

    /**
     * edge-gateway HTTP 基址，例如 http://43.156.161.7:6324 。
     */
    private String gatewayHttpBaseUrl = "http://43.156.161.7:6324";
}
